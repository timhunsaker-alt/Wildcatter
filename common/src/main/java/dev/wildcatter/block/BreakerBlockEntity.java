package dev.wildcatter.block;

import dev.wildcatter.WildcatterSounds;
import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.energy.Voltage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A thermal-magnetic breaker, like the one in a house panel. A big sudden current (a short circuit) trips it
 * at once. A current only a little over the rating heats it slowly: it trips sooner the further over it is, and
 * never if the current stays at or under the rating.
 */
public class BreakerBlockEntity extends BlockEntity implements CircuitPart, Protective, Inspectable, dev.wildcatter.multiblock.BigPartEntity, dev.wildcatter.control.ControlDevice, dev.wildcatter.control.Measurable {
	private final dev.wildcatter.control.Remote remote = new dev.wildcatter.control.Remote(2);

	/** True while its selector gives it to the PLC: then a hand can only clear a trip. */
	public boolean remote() {
		return remote.auto();
	}

	@Override
	public String deviceName() {
		return "Breaker";
	}

	@Override
	public java.util.List<Point> points() {
		return java.util.List.of(new Point("CLOSE", true), new Point("OPEN", true), new Point("CLOSED", false), new Point("TRIPPED", false), new Point("REMOTE", false), new Point("AMPS 4-20 mA, 150 %", false, Signal.MA));
	}

	@Override
	public boolean readPoint(int point) {
		return switch (point) {
			case 2 -> closed();
			case 3 -> getBlockState().getValue(BreakerBlock.POSITION) == BreakerBlock.Position.TRIPPED;
			case 4 -> remote.auto();
			default -> false;
		};
	}

	/** Each coil pulses on its command's rise. A tripped breaker takes no close: its reset is by hand, as the protection demands. */
	@Override
	public void commandPoint(int point, boolean on, long gameTime) {
		if (point > 1 || !remote.command(point, on, gameTime)) {
			return;
		}
		BreakerBlock.Position now = getBlockState().getValue(BreakerBlock.POSITION);
		if (point == 0 && now == BreakerBlock.Position.OFF) {
			setSwitch(true);
		} else if (point == 1 && now == BreakerBlock.Position.ON) {
			setSwitch(false);
		}
		if (level != null) {
			CircuitManager.markDirty(level);
		}
	}

	@Override
	public double readMa(int point) {
		return 4 + 16 * Math.min(1.25, amps / (rating() * 1.5));
	}

	@Override
	public java.util.Map<BlockPos, String> hoaPositions() {
		return java.util.Map.of(worldPosition, remote.hoa().name().replace("HAND", "LOCAL").replace("AUTO", "REMOTE"));
	}

	@Override
	public String cycleHoa(BlockPos cell) {
		setChanged();
		return remote.cycle().replace("HAND", "LOCAL").replace("AUTO", "REMOTE");
	}

	@Override
	public double measure(Quantity quantity) {
		return quantity == Quantity.AMPS ? amps : Double.NaN;
	}

	/** A true-size part has grown into its cells (see BigParts). */
	private boolean grown;

	@Override
	public boolean grown() {
		return grown;
	}

	@Override
	public void markGrown() {
		grown = true;
		setChanged();
	}

	private int ratingIndex;
	/** 0 to 1: how close the heat has brought it to tripping. */
	private double heat;
	private final int[] back = new int[3];
	private final int[] front = new int[3];
	/** The closed contacts, one per pole; empty when it is open. */
	private int[] links = new int[0];
	/** The circuit {@link #links} index into. Another block's relay can ask about a circuit this one was not built into: a pass keeps its groups while the world changes. */
	private Circuit builtIn;
	/** The largest of the pole currents. */
	private double amps;

	public BreakerBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.BREAKER_ENTITY, pos, state);
	}

	private Voltage voltage() {
		return ((BreakerBlock) getBlockState().getBlock()).voltage();
	}

	private int[] ratings() {
		return switch (voltage()) {
			case LOW -> Tuning.BREAKER_AMPS;
			case MEDIUM -> Tuning.BREAKER_AMPS_MEDIUM;
			case DISTRIBUTION -> Tuning.BREAKER_AMPS_DISTRIBUTION;
			case HIGH -> Tuning.BREAKER_AMPS_HIGH;
			case INDUSTRIAL -> Tuning.BREAKER_AMPS_INDUSTRIAL;
			case GENERATOR -> Tuning.BREAKER_AMPS_GENERATOR;
		};
	}

	private boolean plainSwitch() {
		BreakerBlock block = (BreakerBlock) getBlockState().getBlock();
		return block.isSwitch() || block.isRelay() || block.isRelayOperated();   // none of these trips on its own current
	}

	private boolean relay() {
		return ((BreakerBlock) getBlockState().getBlock()).isRelay();
	}

	private double hertz = dev.wildcatter.energy.ElectricalStandard.active().hertz();

	public int rating() {
		return ratings()[Math.min(ratingIndex, ratings().length - 1)];
	}

	/**
	 * The relay settings of a feeder breaker's relay, read on this breaker's CTs: a 15 kV feeder's in the bus relay panel (10d1), the
	 * substation yard's 12.47 kV feeder's in the yard's relay panel (2026-12-05). Null until a player sets one, and until then the
	 * pickup follows the breaker's rating, MI, time dial 1, 50 at 8 x.
	 */
	private dev.wildcatter.circuit.RelaySettings feederRelay;
	/** 50BF: the mechanism is stuck (a test hook), or the last relay trip failed to open it. */
	private boolean stuck;
	private boolean failedToOpen;

	public dev.wildcatter.circuit.RelaySettings feederRelay() {
		if (feederRelay != null) {
			return feederRelay;
		}
		dev.wildcatter.circuit.RelaySettings fresh = new dev.wildcatter.circuit.RelaySettings();
		fresh.setPickup(rating());
		return fresh;
	}

	/** The pickup of the feeder relay, capped at the rating. */
	public int feederPickup() {
		return feederRelay().pickup(rating());
	}

	/** Sneak and right-click with the Power Meter on the relay compartment: steps the feeder relay's selected setting. */
	public void stepFeederRelay() {
		feederRelay = feederRelay();
		feederRelay.step(rating());
		setChanged();
	}

	/** Right-click with the Power Meter on the relay compartment: the cursor moves to the next setting. */
	public void nextFeederSetting() {
		feederRelay = feederRelay();
		feederRelay.nextField();
		setChanged();
	}

	/** A test hook: the mechanism sticks, so the next relay trip fails to open it (breaker failure). */
	public void stickMechanism(boolean on) {
		stuck = on;
		setChanged();
	}

	/** True after a relay trip that failed to open it: 50BF is timing. */
	public boolean failedToOpen() {
		return failedToOpen && closed();
	}

	/** The relay panel opens it: a protective trip. A stuck mechanism, or a generator-bus feeder breaker asked to break more than its interrupting rating, fails to open. */
	public void tripByRelay(String reason) {
		if (closed()) {
			boolean beyond = voltage() == Voltage.GENERATOR && amps > Tuning.GEN_FEEDER_INTERRUPTING_AMPS;
			if (stuck || beyond) {
				failedToOpen = true;
				lastTrip = reason + (stuck ? "; FAILED TO OPEN (the mechanism stuck)" : String.format("; FAILED TO OPEN (beyond its %,.0f A interrupting rating)", Tuning.GEN_FEEDER_INTERRUPTING_AMPS));
				setChanged();
				return;
			}
			trip(amps, reason);
		}
	}

	/** The amps it would be asked to interrupt, set before a relay trip on the solve the fault appears in. */
	public void seeFault(double amps) {
		this.amps = amps;
	}

	/** The relay panel closes it after a reset. */
	public void closeByRelay() {
		setSwitch(true);
		if (level != null) {
			CircuitManager.markDirty(level);
		}
	}

	public double amps() {
		return amps;
	}

	public boolean closed() {
		return getBlockState().getValue(BreakerBlock.POSITION) == BreakerBlock.Position.ON;
	}

	/** The way the line runs through it: in at the back, out at the front. */
	private Direction facing() {
		return ((BreakerBlock) getBlockState().getBlock()).lineFacing(getBlockState());
	}

	/** The cell that carries the terminal on {@code face}: this one, or for a true-size breaker the end of the yard's centre line. */
	private BlockPos at(Direction face) {
		return getBlockState().getBlock() instanceof dev.wildcatter.multiblock.BigPart part ? part.terminalCell(worldPosition, getBlockState(), face) : worldPosition;
	}

	@Override
	public boolean hasPortAt(BlockPos cell, Direction face, Conductor role, Voltage voltage) {
		return hasPort(face, role, voltage) && cell.equals(at(face));
	}

	public void nextRating() {
		ratingIndex = (ratingIndex + 1) % ratings().length;
		setChanged();
	}

	/** Flips the switch by hand. Closing it onto a fault will just trip it again. */
	public void setSwitch(boolean on) {
		heat = 0;
		if (!on) {
			failedToOpen = false;   // opened by hand: the manual trip on a stuck mechanism
			stuck = false;
		}
		setPosition(on ? BreakerBlock.Position.ON : BreakerBlock.Position.OFF);
	}

	private void setPosition(BreakerBlock.Position position) {
		if (level != null && getBlockState().getValue(BreakerBlock.POSITION) != position) {
			BlockState main = getBlockState();
			if (main.getBlock() instanceof BigBreakerBlock) {
				// every cell carries the position, so the cell with the mechanism's open/closed flag draws it (Wave A)
				for (BlockPos cell : dev.wildcatter.multiblock.BigParts.cells(worldPosition, main)) {
					BlockState there = level.getBlockState(cell);
					if (!cell.equals(worldPosition) && there.is(main.getBlock()) && there.getValue(BreakerBlock.POSITION) != position) {
						level.setBlock(cell, there.setValue(BreakerBlock.POSITION, position), 2);
					}
				}
			}
			level.setBlock(worldPosition, getBlockState().setValue(BreakerBlock.POSITION, position), 3);
			setChanged();
		}
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return voltage == voltage() && (face == facing() || face == facing().getOpposite());
	}

	private int poles() {
		return ((BreakerBlock) getBlockState().getBlock()).poles();
	}

	/** The biggest current through any pole. */
	/** The largest pole current in this solve: what a relay's CTs on it read. */
	public double mostAmps(Circuit circuit) {
		if (builtIn != circuit) {
			return 0;
		}
		double most = 0;
		for (int link : links) {
			most = Math.max(most, circuit.current(link));
		}
		return most;
	}

	@Override
	public void build(Circuit circuit) {
		int poles = poles();
		links = closed() ? new int[poles] : new int[0];
		builtIn = circuit;
		Conductor[] phases = {Conductor.A, Conductor.B, Conductor.C};
		for (int k = 0; k < poles; k++) {
			back[k] = circuit.node();
			front[k] = circuit.node();
			if (closed()) {
				links[k] = circuit.resistor(back[k], front[k], Tuning.BREAKER_CLOSED_OHMS);
			}
			if (poles == 1) {
				// one pole: it switches whichever phase runs through it
				circuit.hotPort(at(facing().getOpposite()), facing().getOpposite(), voltage(), back[k], Tuning.CONTACT_OHMS / 2, false);
				circuit.hotPort(at(facing()), facing(), voltage(), front[k], Tuning.CONTACT_OHMS / 2, false);
			} else {
				circuit.port(at(facing().getOpposite()), facing().getOpposite(), phases[k], voltage(), back[k], Tuning.CONTACT_OHMS / 2, false);
				circuit.port(at(facing()), facing(), phases[k], voltage(), front[k], Tuning.CONTACT_OHMS / 2, false);
			}
		}
		{
			// the neutral and ground run straight through, unswitched: a cable's neutral and ground pass a breaker in its run (a one-pole
			// breaker switches only the hot, as in a panel, where the neutral goes to its bar)
			int neutral = circuit.node();
			int ground = circuit.node();
			circuit.port(at(facing().getOpposite()), facing().getOpposite(), Conductor.N, voltage(), neutral, Tuning.CONTACT_OHMS / 2, false);
			circuit.port(at(facing()), facing(), Conductor.N, voltage(), neutral, Tuning.CONTACT_OHMS / 2, false);
			circuit.port(at(facing().getOpposite()), facing().getOpposite(), Conductor.G, voltage(), ground, Tuning.CONTACT_OHMS / 2, false);
			circuit.port(at(facing()), facing(), Conductor.G, voltage(), ground, Tuning.CONTACT_OHMS / 2, false);
		}
	}

	/** The magnetic trip: a current far over the rating opens it at once, before anything else sees the fault. */
	@Override
	public boolean protect(Circuit circuit, int ticks) {
		if (links.length == 0 || plainSwitch()) {
			return false;
		}
		double now = mostAmps(circuit);
		if (now > rating() * Tuning.BREAKER_MAGNETIC_MULTIPLE) {
			trip(now, "short circuit");
			return true;
		}
		return false;
	}

	// ---- the protection race and the coordination study (protection gap wave) ----------------------------------------------------
	/** Only the low-voltage and 480 V breakers that trip on their own current are timed; relay-operated and plain switches are not. */
	private boolean timed() {
		return !plainSwitch() && (voltage() == Voltage.LOW || voltage() == Voltage.INDUSTRIAL);
	}

	@Override
	public double clearingSeconds(Circuit circuit) {
		if (!timed()) {
			return Double.NaN;
		}
		return links.length > 0 && mostAmps(circuit) > rating() * Tuning.BREAKER_MAGNETIC_MULTIPLE
				? Tuning.MAGNETIC_CLEAR_CYCLES / circuit.hertz() : Double.POSITIVE_INFINITY;
	}

	@Override
	public double instantPickupAmps() {
		return timed() ? rating() * Tuning.BREAKER_MAGNETIC_MULTIPLE : Double.POSITIVE_INFINITY;
	}

	@Override
	public String curveName() {
		return String.format("%d A %sbreaker", rating(), poles() == 3 ? "three-pole " : "");
	}

	@Override
	public double clearingSeconds(double amps) {
		return plainSwitch() ? Double.POSITIVE_INFINITY : dev.wildcatter.circuit.TimeCurrent.thermalMagnetic(curveName(), rating(), Tuning.BREAKER_TRIP_SECONDS_AT_2X,
				Tuning.BREAKER_MAGNETIC_MULTIPLE, dev.wildcatter.energy.ElectricalStandard.active().hertz()).clearingSeconds(amps);
	}

	@Override
	public double ratingAmps() {
		return rating();
	}

	@Override
	public double interruptingAmps() {
		return voltage() == Voltage.INDUSTRIAL ? Tuning.INTERRUPT_PANELBOARD : Tuning.INTERRUPT_MCCB;
	}

	@Override
	public java.util.List<Terminal> lineSide() {
		return timed() ? java.util.List.of(new Terminal(at(facing().getOpposite()), facing().getOpposite())) : java.util.List.of();
	}

	/** The thermal trip: a moderate overload heats it up until it opens. */
	@Override
	public void apply(Circuit circuit, int ticks) {
		amps = mostAmps(circuit);
		hertz = circuit.hertz();
		if (relay()) {
			double shed = dev.wildcatter.energy.ElectricalStandard.active().loadShedHertz();
			if (closed() && hertz < shed) {
				trip(amps, "under-frequency");
				lastTrip = String.format("under-frequency: the island fell to %.1f Hz, below %.1f Hz", hertz, shed);
			}
			return;
		}
		double ratio = amps / rating();
		if (ratio > 1.0) {
			heat += (ratio * ratio - 1.0) / 3.0 * ticks / (20.0 * Tuning.BREAKER_TRIP_SECONDS_AT_2X);
		} else {
			heat = Math.max(0, heat - ticks / (20.0 * Tuning.BREAKER_COOL_SECONDS));
		}
		if (plainSwitch()) {
			return;
		}
		if (heat >= 1.0 && closed()) {
			trip(amps, "overload");
		}
	}

	private void trip(double tripAmps, String reason) {
		heat = 0;
		amps = 0;
		setPosition(BreakerBlock.Position.TRIPPED);
		if (level instanceof ServerLevel server) {
			boolean big = voltage() == Voltage.HIGH || voltage() == Voltage.DISTRIBUTION || voltage() == Voltage.MEDIUM || voltage() == Voltage.GENERATOR;   // power breakers bang, panel breakers snap
			server.playSound(null, worldPosition, big ? WildcatterSounds.HV_BREAKER : WildcatterSounds.BREAKER_TRIP, SoundSource.BLOCKS, big ? 1.5F : 1.0F, 1.0F);
			CircuitManager.markDirty(server);
		}
		lastTrip = ((BreakerBlock) getBlockState().getBlock()).isRelayOperated() ? reason   // the relay panel says why
				: String.format("%s: %.0f A on a %d A breaker", reason, tripAmps, rating());
	}

	private String lastTrip = "";

	@Override
	public Component inspect() {
		BreakerBlock.Position position = getBlockState().getValue(BreakerBlock.POSITION);
		String status = switch (position) {
			case ON -> String.format("ON, carrying %.1f A", amps);
			case OFF -> "OFF";
			case TRIPPED -> "TRIPPED (" + lastTrip + "); right-click to reset after you fix the fault";
		};
		if (relay()) {
			double shed = dev.wildcatter.energy.ElectricalStandard.active().loadShedHertz();
			String state = switch (position) {
				case ON -> String.format("CLOSED, carrying %.1f A", amps);
				case OFF -> "OPEN";
				case TRIPPED -> "TRIPPED (" + lastTrip + "); right-click to close it again once the frequency has recovered";
			};
			return Component.literal("Under-frequency relay (" + voltage().label() + "): " + state + String.format(", island at %.1f Hz, opens below %.1f Hz", hertz, shed)
					+ "; it sheds this feeder to save the generators and protects nothing else");
		}
		if (((BreakerBlock) getBlockState().getBlock()).isRelayOperated()) {
			String state = switch (position) {
				case ON -> String.format("CLOSED, carrying %.0f A", amps);
				case OFF -> "OPEN";
				case TRIPPED -> "TRIPPED by the relay panel (" + lastTrip + "); reset it at the relay panel";
			};
			if (voltage() == Voltage.GENERATOR) {   // 10d1: a feeder off the generator bus (docs/multiblocks/gen-bus-protection.md)
				if (failedToOpen()) {
					state = "FAILED TO OPEN (" + lastTrip + "); right-click to open it by hand";
				}
				return Component.literal(String.format("Feeder breaker (%s metal-clad, vacuum, %,d A, opened by the bus relay panel): %s; relay %s; sneak and right-click changes the rating",
						voltage().label(), rating(), state, feederRelay().describe(rating(), feederRelay != null)));
			}
			if (voltage() == Voltage.DISTRIBUTION) {   // the yard's feeder breaker: its feeder relay is in the yard's relay panel (2026-12-05)
				return Component.literal("Substation breaker (" + voltage().label() + ", three-pole, relay operated, " + String.format("%,d A", rating()) + "): " + state
						+ "; feeder relay " + feederRelay().describe(rating(), feederRelay != null) + "; the Power Meter on its upper cells sets it");
			}
			return Component.literal("Substation breaker (" + voltage().label() + ", three-pole, relay operated): " + state);
		}
		if (plainSwitch()) {
			return Component.literal("Switch (" + voltage().label() + "): " + (closed() ? String.format("CLOSED, carrying %.1f A", amps) : "OPEN")
					+ "; right-click to flip it. A switch has NO protection: it never trips, so put a breaker or fuse before it");
		}
		return Component.literal((poles() == 3 ? "Three-pole breaker " : "Breaker ") + rating() + " A (" + voltage().label() + "): " + status + "; sneak and right-click changes the rating"
				+ (heat > 0.05 && closed() ? ", getting warm " + Math.round(heat * 100) + "%" : "") + Coordination.readout(level, this));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		remote.save(output);
		output.putBoolean("grown", grown);
		output.putInt("rating", ratingIndex);
		output.putDouble("heat", heat);
		output.putString("lastTrip", lastTrip);
		if (feederRelay != null) {
			int[] relay = feederRelay.save();
			for (int k = 0; k < relay.length; k++) {
				output.putInt("relay" + k, relay[k]);
			}
		}
		output.putBoolean("failedToOpen", failedToOpen);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		remote.load(input);
		grown = input.getBooleanOr("grown", false);
		ratingIndex = Math.max(0, input.getIntOr("rating", 0));
		heat = input.getDoubleOr("heat", 0);
		lastTrip = input.getStringOr("lastTrip", "");
		feederRelay = null;
		if (input.getIntOr("relay0", -1) >= 0) {
			int[] relay = new int[6];
			int[] defaults = new dev.wildcatter.circuit.RelaySettings().save();
			for (int k = 0; k < relay.length; k++) {
				relay[k] = input.getIntOr("relay" + k, defaults[k]);
			}
			feederRelay = new dev.wildcatter.circuit.RelaySettings();
			feederRelay.load(relay);
		}
		failedToOpen = input.getBooleanOr("failedToOpen", false);
	}
}
