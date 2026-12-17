package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterSounds;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.energy.Voltage;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The substation (docs/multiblocks/substation.md), run from its power transformer: HV breaker, disconnect, bus, transformer, bus,
 * disconnect, feeder breaker in a line, and the relay panel in front of the transformer. The transformer is energized only while
 * the lineup stands. The relay panel holds two relays. The feeder relay (50/51 on the feeder breaker's CTs, settings on the breaker,
 * as on the generator bus's feeders) opens the feeder breaker alone: the primary protection for the feeder. The transformer relay
 * reads the 138 kV line current at the HV breaker: a time-overcurrent element (51, IEEE moderately inverse, pickup 150 % of full load)
 * and an instantaneous one (50, 800 %) open both breakers, which stay open until the panel is reset; it backs the feeder relay up.
 */
public class PowerTransformerBlockEntity extends TransformerBlockEntity {
	private boolean formed;
	private String missing = "";
	private List<BlockPos> parts = List.of();
	/** 0 to 1: how far the time-overcurrent element has run toward a trip. */
	private final dev.wildcatter.circuit.BusProtection.TimeElement element = new dev.wildcatter.circuit.BusProtection.TimeElement(false);   // moderately inverse
	private boolean lockedOut;
	private String lastTrip = "";
	private double lineAmps;
	/** The feeder relay's 51 element, and its last trip (the feeder breaker opened alone, no lockout). */
	private final dev.wildcatter.circuit.RelaySettings.Element feederElement = new dev.wildcatter.circuit.RelaySettings.Element();
	private String feederTrip = "";
	private double feederAmps;

	public PowerTransformerBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.POWER_TRANSFORMER_ENTITY, pos, state);
	}

	/** The yard's facing: the line runs along its clockwise side, 138 kV west to 12.47 kV east for a yard facing north. */
	private Direction yardFacing() {
		return getBlockState().getValue(TransformerBlock.FACING);
	}

	public boolean formed() {
		return formed;
	}

	/** The game test shrinks the relay settings by this factor, so a genset's small fault current can reach them. Null in play. */
	public static volatile Double testRelayScale;

	/** Full-load line current on the 138 kV side (the relay settings are multiples of it). */
	private double fullLoadAmps() {
		return Tuning.SUBSTATION_VA / (3 * Voltage.HIGH.nominal()) * (testRelayScale != null ? testRelayScale : 1.0);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, PowerTransformerBlockEntity t) {
		TransformerBlockEntity.tick(level, pos, state, t);
		if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % Tuning.STRUCTURE_CHECK_TICKS == 0) {
			t.checkStructure(server);
		}
	}

	private void checkStructure(ServerLevel level) {
		PartLayout.Found found = SubstationLayout.layout().check(level, worldPosition, yardFacing());
		boolean was = formed;
		formed = found.parts() != null;
		missing = formed ? "" : found.missing();
		parts = formed ? found.parts() : List.of();
		if (formed) {
			dev.wildcatter.multiblock.Multiblock.formed(level, worldPosition);   // Phase 21: the quest book
		}
		if (formed != was) {
			if (formed) {
				level.playSound(null, worldPosition, WildcatterSounds.STRUCTURE_FORMED, SoundSource.BLOCKS, 1.5F, 0.7F);
			}
			CircuitManager.markDirty(level);
		}
		setChanged();
	}

	private BreakerBlockEntity breaker(Level level, net.minecraft.world.level.block.Block kind) {
		for (BlockPos at : parts) {
			if (level.getBlockState(at).is(kind) && level.getBlockEntity(at) instanceof BreakerBlockEntity b) {
				return b;
			}
		}
		return null;
	}

	private void tripBoth(String why) {
		if (level == null) {
			return;
		}
		for (net.minecraft.world.level.block.Block kind : new net.minecraft.world.level.block.Block[] {WildcatterBlocks.HV_BREAKER_3P, WildcatterBlocks.DIST_BREAKER_3P}) {
			BreakerBlockEntity b = breaker(level, kind);
			if (b != null) {
				b.tripByRelay(why);
			}
		}
		lockedOut = true;
		lastTrip = why;
		element.reset();
		setChanged();
	}

	/** The relay panel's reset: clear the lockout and the feeder relay's trip, and close both breakers again. */
	public void resetRelays() {
		if (level == null) {
			return;
		}
		lockedOut = false;
		element.reset();
		feederTrip = "";
		feederElement.reset();
		for (net.minecraft.world.level.block.Block kind : new net.minecraft.world.level.block.Block[] {WildcatterBlocks.HV_BREAKER_3P, WildcatterBlocks.DIST_BREAKER_3P}) {
			BreakerBlockEntity b = breaker(level, kind);
			if (b != null) {
				b.closeByRelay();
			}
		}
		setChanged();
	}

	@Override
	public void build(Circuit circuit) {
		if (formed) {
			super.build(circuit);   // not formed: the transformer is not energized and connects nothing
		}
	}

	private BreakerBlockEntity feeder() {
		return level == null ? null : breaker(level, WildcatterBlocks.DIST_BREAKER_3P);
	}

	/**
	 * The 138 kV line current the transformer relay's CTs read: the largest pole current of the HV breaker. (Until 2026-12-05 it was the
	 * largest delta winding current times sqrt(3), right for a balanced current but 2/sqrt(3) low on a phase-to-phase fault on the wye
	 * side, where one line carries twice the winding current.)
	 */
	private double highLineAmps(Circuit circuit) {
		BreakerBlockEntity hv = level == null ? null : breaker(level, WildcatterBlocks.HV_BREAKER_3P);
		return hv != null && hv.closed() ? hv.mostAmps(circuit) : 0;
	}

	/** The feeder relay's 50 picks up: the feeder breaker is closed and carrying more than its 50 setting. */
	private boolean feederFifty(BreakerBlockEntity b, Circuit circuit) {
		if (b == null || !b.closed()) {
			return false;
		}
		var relay = b.feederRelay();
		return relay.instantaneous() > 0 && b.mostAmps(circuit) > relay.instantaneous() * b.feederPickup();
	}

	/**
	 * The protection race: either relay's 50 clears in {@link Tuning#FAULT_CLEARING_CYCLES} (relay plus breaker), so a faster device
	 * further out (a fuse, a 480 V breaker) clears its own fault alone. Its 51s act after the solve, not here.
	 */
	@Override
	public double clearingSeconds(Circuit circuit) {
		if (!formed) {
			return Double.POSITIVE_INFINITY;
		}
		boolean transformer = !lockedOut && highLineAmps(circuit) > fullLoadAmps() * Tuning.RELAY_50_MULTIPLE;
		return feederFifty(feeder(), circuit) || transformer ? Tuning.FAULT_CLEARING_CYCLES / circuit.hertz() : Double.POSITIVE_INFINITY;
	}

	/**
	 * 50: an instantaneous trip on a heavy fault. The feeder relay's 50 first: a fault past the feeder breaker opens it alone, and the
	 * circuit is solved again without the fault, so the transformer relay's 50 (both breakers) never sees it.
	 */
	@Override
	public boolean protect(Circuit circuit, int ticks) {
		if (!formed) {
			return false;
		}
		BreakerBlockEntity b = feeder();
		if (feederFifty(b, circuit)) {
			double amps = b.mostAmps(circuit);
			b.seeFault(amps);
			b.tripByRelay(String.format("feeder relay 50 instantaneous, %,.0f A", amps));
			feederTrip = String.format("50 instantaneous, %,.0f A", amps);
			feederElement.reset();
			setChanged();
			return true;
		}
		if (lockedOut) {
			return false;
		}
		double now = highLineAmps(circuit);
		if (now > fullLoadAmps() * Tuning.RELAY_50_MULTIPLE) {
			tripBoth(String.format("instantaneous overcurrent (50): %.0f A, set at %.0f A", now, fullLoadAmps() * Tuning.RELAY_50_MULTIPLE));
			return true;
		}
		return false;
	}

	/** 51: the feeder relay's and the transformer relay's time-overcurrent elements, sooner the heavier the overload. */
	@Override
	public void apply(Circuit circuit, int ticks) {
		if (!formed) {
			return;
		}
		super.apply(circuit, ticks);
		double dt = ticks / 20.0;
		BreakerBlockEntity b = feeder();
		feederAmps = b != null && b.closed() ? b.mostAmps(circuit) : 0;
		if (b == null || !b.closed()) {
			feederElement.reset();
		} else {
			var relay = b.feederRelay();
			if (feederElement.step(feederAmps, b.feederPickup(), relay.curve(), relay.dial(), dt)) {
				b.tripByRelay(String.format("feeder relay 51 time overcurrent, %,.0f A on a %,d A pickup", feederAmps, b.feederPickup()));
				feederTrip = String.format("51 time overcurrent, %,.0f A on a %,d A pickup", feederAmps, b.feederPickup());
				feederElement.reset();
				setChanged();
				return;   // the feeder is open: the transformer relay's element starts over on the next solve
			}
		}
		lineAmps = highLineAmps(circuit);
		double pickup = fullLoadAmps() * Tuning.RELAY_51_PICKUP;
		if (lockedOut) {
			element.reset();
		} else if (element.step(lineAmps, pickup, Tuning.RELAY_TIME_DIAL, dt)) {
			tripBoth(String.format("time overcurrent (51): %.0f A, %.1fx the pickup", lineAmps, lineAmps / pickup));
		}
	}

	@Override
	public Component inspect() {
		if (!formed) {
			return Component.literal("Substation power transformer (" + Voltage.HIGH.label() + " delta / " + Voltage.DISTRIBUTION.label() + " wye, "
					+ Math.round(Tuning.SUBSTATION_VA / 1e6) + " MVA): NOT BUILT, needs a " + missing + "; it is not energized until the lineup is complete");
		}
		String relay = lockedOut ? "; RELAY TRIPPED (" + lastTrip + "): right-click the relay panel to reset"
				: String.format("; relays: 51 picks up at %.0f A, 50 at %.0f A (now %.0f A)", fullLoadAmps() * Tuning.RELAY_51_PICKUP, fullLoadAmps() * Tuning.RELAY_50_MULTIPLE, lineAmps);
		BreakerBlockEntity b = feeder();
		if (b != null) {
			relay += !feederTrip.isEmpty() && !b.closed() ? "; FEEDER TRIPPED (feeder relay " + feederTrip + "): right-click the relay panel to reset"
					: String.format("; feeder relay: %s (now %.0f A)", b.feederRelay().describe(b.rating(), false), feederAmps);
		}
		return Component.literal("Substation: ").append(super.inspect()).append(relay);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("lockedOut", lockedOut);
		output.putString("lastTrip", lastTrip);
		output.putString("feederTrip", feederTrip);
		output.putBoolean("formed", formed);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		lockedOut = input.getBooleanOr("lockedOut", false);
		lastTrip = input.getStringOr("lastTrip", "");
		feederTrip = input.getStringOr("feederTrip", "");
		formed = input.getBooleanOr("formed", false);
	}
}
