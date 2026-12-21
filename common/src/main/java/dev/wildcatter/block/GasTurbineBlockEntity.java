package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterSounds;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitManager;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.circuit.Motor;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.fluid.Product;
import dev.wildcatter.mc.McBlockEntity;
import dev.wildcatter.multiblock.BigPartEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * The 16.5 MW industrial gas turbine package and its controller (docs/multiblocks/gas-turbine.md): the inlet house, the generator and
 * an exhaust stack or HRSG touch it. Right-click starts it: its 300 hp 4.16 kV starter purges it at a quarter speed for a minute, it
 * lights off, and it runs up to full speed; at speed its generator synchronizes. It burns pipeline gas, diesel or kerosene off its
 * fuel nozzle at its heat rate, and hands its exhaust heat to an HRSG.
 */
public class GasTurbineBlockEntity extends McBlockEntity implements CircuitPart, Inspectable, BigPartEntity, dev.wildcatter.kinetic.Sounding, dev.wildcatter.control.ControlDevice, dev.wildcatter.control.Measurable, PipePorts {
	private final dev.wildcatter.control.Remote remote = new dev.wildcatter.control.Remote(1);

	@Override
	public String deviceName() {
		return "Gas turbine";
	}

	@Override
	public java.util.List<Point> points() {
		return java.util.List.of(new Point("RUN", true), new Point("RUNNING", false), new Point("TRIPPED", false), new Point("AUTO", false));
	}

	@Override
	public boolean readPoint(int point) {
		return switch (point) {
			case 1 -> phase == Phase.RUNNING;
			case 2 -> !trip.isEmpty();
			case 3 -> remote.auto();
			default -> false;
		};
	}

	@Override
	public void commandPoint(int point, boolean on, long gameTime) {
		if (point == 0) {
			remote.command(point, on, gameTime);
		}
	}

	@Override
	public java.util.Map<BlockPos, String> hoaPositions() {
		return java.util.Map.of(worldPosition, remote.hoa().name());
	}

	@Override
	public String cycleHoa(BlockPos cell) {
		setChanged();
		return remote.cycle();
	}

	@Override
	public double measure(Quantity quantity) {
		return quantity == Quantity.SPEED ? speed * 100 : Double.NaN;
	}

	public enum Phase {
		STOPPED, PURGE, RUNUP, RUNNING
	}


	private final Motor starter = new Motor(true, Voltage.MEDIUM, Tuning.GT_STARTER_WATTS);
	private final dev.wildcatter.kinetic.RunningSound running = new dev.wildcatter.kinetic.RunningSound();
	private boolean grown;
	private Phase phase = Phase.STOPPED;
	private boolean wantRun;

	/** True while it is asked to run, by its button or its PLC. */
	public boolean wantRun() {
		return wantRun;
	}
	private boolean starterWanted;
	private double speed;
	private double timer;
	private double fuelJoules;
	private double fuelWatts;
	private String fuel = "";
	private String missing = "";
	private String trip = "";
	private double volts;
	/** Share of its rating it may carry, rising at its ramp rate once its breaker is closed. */
	private double ramp;

	public GasTurbineBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.GAS_TURBINE_ENTITY, pos, state);
	}

	// ---- its size: the 16.5 MW industrial turbine or the 45 MW aeroderivative (docs/multiblocks/aeroderivative.md) --------------
	public boolean aero() {
		return getBlockState().getBlock() instanceof TurbinePartBlock t && t.part() == TurbinePartBlock.Part.AERO_TURBINE;
	}

	private double ratedWatts() {
		return aero() ? Tuning.AERO_WATTS : Tuning.GT_WATTS;
	}

	private double fullFuelWatts() {
		return ratedWatts() * (aero() ? Tuning.AERO_HEAT_RATE : Tuning.GT_HEAT_RATE) / 3600.0;   // 46.9 MW or 110 MW
	}

	private double noLoadFuel() {
		return aero() ? Tuning.AERO_NO_LOAD_FUEL : Tuning.GT_NO_LOAD_FUEL;
	}

	private double purgeSeconds() {
		return aero() ? Tuning.AERO_PURGE_SECONDS : Tuning.GT_PURGE_SECONDS;
	}

	private double runupSeconds() {
		return aero() ? Tuning.AERO_RUNUP_SECONDS : Tuning.GT_RUNUP_SECONDS;
	}

	private double rampPerMinute() {
		return aero() ? Tuning.AERO_RAMP_PER_MINUTE : Tuning.GT_RAMP_PER_MINUTE;
	}

	/** Start, stop, or reset after a trip. */
	public Component pushButton() {
		GeneratorPartBlockEntity gen = level == null ? null : generator(level);
		if (!trip.isEmpty() || gen != null && gen.tripped()) {
			trip = "";
			if (gen != null) {
				gen.reset();
			}
			return Component.literal("Gas turbine reset");
		}
		wantRun = !wantRun;
		setChanged();
		return Component.literal(wantRun ? "Gas turbine starting: purge, light-off, run-up" : "Gas turbine stopping");
	}

	public void setWantRun(boolean value) {
		wantRun = value;
		setChanged();
	}

	/** Game test hook: once purging, skip the rest of the start to full speed, and its load ramp too if {@code finishRamp}. */
	public void skipStartForTest(boolean finishRamp) {
		if (phase == Phase.PURGE || phase == Phase.RUNUP) {
			speed = 1.0;
			phase = Phase.RUNNING;
		}
		if (finishRamp) {
			ramp = 1.0;
		}
		setChanged();
	}

	public void skipStartForTest() {
		skipStartForTest(true);
	}

	/** Game test hook: finish the load ramp. */
	public void skipRampForTest() {
		ramp = 1.0;
		setChanged();
	}

	public Phase phase() {
		return phase;
	}

	public double speed() {
		return speed;
	}

	/** The heat in its exhaust above the stack's temperature, in watts: what it burns less what it makes. */
	public double exhaustWatts() {
		GeneratorPartBlockEntity gen = level == null ? null : generator(level);
		double electric = gen == null ? 0 : Math.max(0, gen.deliveredWatts());
		return Math.max(0, fuelWatts - electric);
	}

	public double fuelWatts() {
		return fuelWatts;
	}

	/** The fuel on its nozzle as its readout names it, or why it refuses it ("WRONG GAS: ..."). */
	public String fuelName() {
		return fuel;
	}

	/** Its generator, if one touches it (the films read its synchronizer). */
	public @Nullable GeneratorPartBlockEntity generatorPart() {
		return level == null ? null : generator(level);
	}

	// ---- its parts, by touching --------------------------------------------------------------------------------------------------
	private @Nullable GeneratorPartBlockEntity generator(Level level) {
		net.minecraft.world.level.block.Block mine = aero() ? WildcatterBlocks.AERO_GENERATOR : WildcatterBlocks.GT_GENERATOR;
		return Touching.find(level, worldPosition, GeneratorPartBlockEntity.class, g -> g.getBlockState().is(mine));
	}

	private boolean has(Level level, TurbinePartBlock.Part part) {
		return Touching.find(level, worldPosition, BlockEntity.class, e -> e.getBlockState().getBlock() instanceof TurbinePartBlock t && t.part() == part) != null;
	}

	private @Nullable HrsgBlockEntity hrsg(Level level) {
		return Touching.find(level, worldPosition, HrsgBlockEntity.class, h -> true);
	}

	private List<String> missing(Level level) {
		List<String> out = new ArrayList<>();
		if (!has(level, aero() ? TurbinePartBlock.Part.AERO_INLET_HOUSE : TurbinePartBlock.Part.GT_INLET_HOUSE)) {
			out.add("an INLET HOUSE");
		}
		if (generator(level) == null) {
			out.add("a GENERATOR");
		}
		if (aero() ? !has(level, TurbinePartBlock.Part.AERO_EXHAUST_STACK) : !has(level, TurbinePartBlock.Part.GT_EXHAUST_STACK) && hrsg(level) == null) {
			out.add(aero() ? "an EXHAUST STACK" : "an EXHAUST STACK or HRSG");
		}
		return out;
	}

	// ---- fuel off its nozzle: the west face of the cell at x 0, z 6 -------------------------------------------------------------
	/** Its one fuel nozzle (docs/ports.md). */
	@Override
	public boolean pipePort(BlockPos cell, net.minecraft.core.Direction side, PipeBlock.Kind kind) {
		return kind == PipeBlock.Kind.GAS && LeasePartBlock.on(fuelFaces(), cell, side);
	}

	private List<Lines.Face> fuelFaces() {
		return LeasePartBlock.faces(worldPosition, getBlockState(), at -> at[0] == 0 && at[1] == 0 && at[2] == 6, Direction.WEST);
	}

	private static double joules(Product p) {
		return switch (p) {
			case PIPELINE_GAS -> Tuning.GAS_JOULES_PER_M3;
			case COKE_OVEN_GAS -> Tuning.COKE_OVEN_GAS_JOULES_PER_M3;   // steel-mill gases, as heavy-duty frames burn them
			case COKER_GAS -> Tuning.COKER_GAS_JOULES_PER_M3;
			case DIESEL, KEROSENE -> Tuning.LIQUID_FUEL_JOULES_PER_L;
			default -> 0;
		};
	}

	private void refuel(Level level) {
		double room = fullFuelWatts() * 5 - fuelJoules;   // five seconds at full load
		if (room <= 0) {
			return;
		}
		for (Lines.Line line : Lines.lines(level, fuelFaces())) {
			Product p = line.run().product();
			double per = p == null ? 0 : joules(p);
			if (per > 0 && aero() && p.gas() && !dev.wildcatter.fluid.LeanGas.aeroTakes(p)) {
				// its dry low-emission fuel system is tuned to pipeline gas's Wobbe index (docs/questions/misc-gaps.md, 5)
				fuel = String.format("WRONG GAS: %s's Wobbe index is %.0f MJ/m3, %.0f %% off the pipeline gas its fuel nozzles are tuned to "
						+ "(%.0f): burn it in the 16.5 MW turbine or a gas engine", p.label(), dev.wildcatter.fluid.LeanGas.wobbe(p) / 1e6,
						Math.abs(dev.wildcatter.fluid.LeanGas.wobbeShift(p)) * 100, dev.wildcatter.fluid.LeanGas.wobbe(Product.PIPELINE_GAS) / 1e6);
				continue;
			}
			if (per > 0) {
				fuelJoules += Lines.pull(line, p, room / per, FluidNode.Pull.MACHINE, this) * per;
				fuel = p.label();
				return;
			}
			if (p != null && p.gas()) {
				fuel = "WRONG GAS: " + p.label() + " - it needs pipeline gas (process it in a gas plant)" + (aero() ? " or coker gas" : ", coke oven gas or coker gas");
			}
		}
	}

	// ---- every tick ------------------------------------------------------------------------------------------------------------
	public static void tick(Level level, BlockPos pos, BlockState state, GasTurbineBlockEntity gt) {
		if (!gt.remote.hand()) {
			gt.setWantRun(gt.remote.on(0, level.getGameTime()));   // a trip's reset stays a hand's: the panel's button
		}
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		double dt = 1.0 / 20.0;
		if ((level.getGameTime() + pos.hashCode()) % 20 == 0) {
			gt.missing = String.join(", ", gt.missing(level));
		}
		if ((level.getGameTime() + pos.hashCode()) % Tuning.WELL_INTERVAL == 0) {
			gt.refuel(level);
		}
		GeneratorPartBlockEntity gen = gt.generator(level);
		boolean formed = gt.missing.isEmpty() && gen != null;
		boolean go = gt.wantRun && formed && gt.trip.isEmpty() && (gen == null || !gen.tripped());
		double burn = 0;
		switch (gt.phase) {
			case STOPPED -> {
				gt.starterWanted = false;
				gt.speed = Math.max(0, gt.speed - dt / 60.0);
				if (go) {
					gt.phase = Phase.PURGE;
					gt.timer = 0;
				}
			}
			case PURGE -> {
				gt.starterWanted = true;
				gt.timer += dt;
				if (gt.starter.output() > 0) {
					gt.speed = Math.min(0.25, gt.speed + dt / 20.0);
				} else if (gt.timer > 4) {
					gt.stop(server, "STARTER: no 4.16 kV at its terminal box (" + gt.starter.describe() + ")");
				}
				if (!go) {
					gt.phase = Phase.STOPPED;
				} else if (gt.timer >= gt.purgeSeconds()) {
					if (gt.fuelJoules < gt.fullFuelWatts() * gt.noLoadFuel()) {
						gt.stop(server, "NO FUEL at light-off: pipe pipeline gas, diesel or kerosene to its fuel nozzle (west side)");
					} else {
						gt.phase = Phase.RUNUP;
						gt.lightOff = 60;
						server.playSound(null, pos, WildcatterSounds.BURNER_ROAR, SoundSource.BLOCKS, 1.5F, 1.4F);
					}
				}
			}
			case RUNUP -> {
				gt.starterWanted = gt.speed < Tuning.GT_STARTER_DROPOUT;
				if (gt.starterWanted && gt.starter.output() <= 0) {
					gt.stop(server, "STARTER: lost its 4.16 kV during the run-up");
				}
				gt.speed = Math.min(1.0, gt.speed + 0.75 * dt / gt.runupSeconds());
				burn = gt.fullFuelWatts() * gt.noLoadFuel() * gt.speed;
				if (!go) {
					gt.phase = Phase.STOPPED;
				} else if (gt.speed >= 1.0) {
					gt.phase = Phase.RUNNING;
				}
			}
			case RUNNING -> {
				gt.starterWanted = false;
				double load = gen == null ? 0 : Math.max(0, Math.min(1, gen.deliveredWatts() / gt.ratedWatts()));
				burn = gt.fullFuelWatts() * (gt.noLoadFuel() + (1 - gt.noLoadFuel()) * load);
				if (gen != null && gen.breakerClosed()) {
					gt.ramp = Math.min(1.0, gt.ramp + gt.rampPerMinute() * dt / 60.0);   // it takes load at its ramp rate
				}
				if (!go) {
					gt.phase = Phase.STOPPED;
				}
			}
		}
		if (burn > 0) {
			if (gt.fuelJoules < burn * dt) {
				gt.stop(server, "FLAMEOUT: out of fuel");
				burn = 0;
			} else {
				gt.fuelJoules -= burn * dt;
			}
		}
		gt.fuelWatts = burn;
		gt.exhaust(server, burn);
		if (gen != null) {
			if (gt.phase != Phase.RUNNING) {
				gt.ramp = 0.05;   // it synchronizes carrying a little, then ramps
			}
			gen.drive(level, gt.phase == Phase.RUNNING, gt.ratedWatts() * Math.max(0.05, gt.ramp));
		}
		gt.running.update(gt, gt.phase != Phase.STOPPED || gt.speed > 0.05);
		gt.setChanged();
	}

	/** Ticks of the light-off puff left: a liquid-fuel light-off throws a few seconds of smoke out of the stack. */
	private int lightOff;

	/**
	 * Its exhaust out of the stack top while it burns: a puff of smoke at light-off, then a thin haze that grows with the fuel it burns
	 * (vanilla smoke, standing in for the shimmer of hot exhaust).
	 */
	private void exhaust(ServerLevel level, double burn) {
		if (burn <= 0) {
			if (phase == Phase.STOPPED) {
				lightOff = 0;
			}
			return;   // the light-off tick itself burns nothing yet: the puff starts with the run-up
		}
		boolean puff = lightOff > 0;
		if (puff) {
			lightOff--;
		}
		if (!puff && (level.getGameTime() + worldPosition.hashCode()) % 4 != 0) {
			return;
		}
		boolean aero = aero();
		net.minecraft.world.level.block.Block kind = aero ? WildcatterBlocks.AERO_EXHAUST_STACK : WildcatterBlocks.GT_EXHAUST_STACK;
		TurbinePassiveBlockEntity stack = Touching.find(level, worldPosition, TurbinePassiveBlockEntity.class, e -> e.getBlockState().is(kind));
		if (stack == null) {
			return;   // an HRSG takes the exhaust
		}
		int w = aero ? 4 : 3, h = aero ? 14 : 12;
		BlockPos a = LeasePartBlock.at(stack.getBlockPos(), stack.getBlockState(), 0, h, 0);
		BlockPos b = LeasePartBlock.at(stack.getBlockPos(), stack.getBlockState(), w - 1, h, w - 1);
		double x = (a.getX() + b.getX()) / 2.0 + 0.5, y = a.getY() + 0.2, z = (a.getZ() + b.getZ()) / 2.0 + 0.5;
		double r = w * 0.25;
		double share = Math.min(1, burn / fullFuelWatts());
		if (puff) {
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, false, true, x, y, z, 10, r, 0.3, r, 0.08);
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, false, true, x, y, z, 3, r, 0.2, r, 0.02);
		} else {
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.WHITE_SMOKE, false, true, x, y, z, 2 + (int) Math.round(6 * share), r, 0.2, r, 0.04);
			if (level.getRandom().nextDouble() < 0.25 + 0.5 * share) {
				level.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, false, true, x, y, z, 1, r * 0.5, 0.1, r * 0.5, 0.01);
			}
		}
	}

	private void stop(ServerLevel level, String why) {
		trip = why;
		phase = Phase.STOPPED;
		wantRun = false;
		starterWanted = false;
		level.playSound(null, worldPosition, WildcatterSounds.BREAKER_TRIP, SoundSource.BLOCKS, 1.0F, 0.8F);
		CircuitManager.markDirty(level);
	}

	// ---- the starter: a 4.16 kV motor, its terminal box on the west face of the cell at x 0, z 2 -----------------------------------
	private BlockPos starterBox() {
		return LeasePartBlock.at(worldPosition, getBlockState(), 0, 0, 2);
	}

	private Direction starterFace() {
		return LeasePartBlock.world(getBlockState(), Direction.WEST);
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return false;
	}

	@Override
	public boolean hasPortAt(BlockPos cell, Direction face, Conductor role, Voltage voltage) {
		return cell.equals(starterBox()) && face == starterFace() && voltage == Voltage.MEDIUM && role != Conductor.N;
	}

	@Override
	public void build(Circuit circuit) {
		starter.build(circuit, starterBox(), List.of(starterFace()));
	}

	@Override
	public void apply(Circuit circuit, int ticks) {
		starter.apply(circuit, ticks, starterWanted);
		volts = starter.volts();
	}

	/** The plant's efficiency, with the steam turbine if an HRSG feeds one. */
	private double plantWatts(Level level) {
		GeneratorPartBlockEntity gen = generator(level);
		double out = gen == null ? 0 : Math.max(0, gen.deliveredWatts());
		HrsgBlockEntity h = hrsg(level);
		if (h != null) {
			GeneratorPartBlockEntity st = h.steamGenerator(level);
			out += st == null ? 0 : Math.max(0, st.deliveredWatts());
		}
		return out;
	}

	@Override
	public Component inspect() {
		String name = (aero() ? "Aeroderivative gas turbine (" : "Gas turbine (") + Math.round(ratedWatts() / 1e5) / 10.0 + " MW, " + Voltage.GENERATOR.label() + ")";
		if (level == null) {
			return Component.literal(name);
		}
		if (!missing.isEmpty()) {
			return Component.literal(name + ": NOT BUILT, needs " + missing + " against it");
		}
		GeneratorPartBlockEntity gen = generator(level);
		String state = !trip.isEmpty() ? "STOPPED: " + trip + " (right-click to reset)"
				: switch (phase) {
					case STOPPED -> speed > 0.01 ? String.format("coasting down, %.0f%% speed", speed * 100) : "STOPPED: right-click to start";
					case PURGE -> String.format("PURGE: the starter turns it at %.0f%% speed (%.0f s), %s", speed * 100, timer, starter.describe());
					case RUNUP -> String.format("RUN-UP: lit, %.0f%% speed%s", speed * 100, starterWanted ? ", starter on" : ", starter off");
					case RUNNING -> ramp < 0.999 ? String.format("RUNNING at full speed, ramping: may carry %.1f MW", ratedWatts() * Math.max(0.05, ramp) / 1e6) : "RUNNING at full speed";
				};
		String fuelLine = fuelWatts > 0 ? String.format("; burning %.1f MW of %s", fuelWatts / 1e6, fuel) : fuel.startsWith("WRONG") ? "; " + fuel : "";
		double plant = plantWatts(level);
		String eff = fuelWatts > 0 && plant > 1e5 ? String.format("; plant %.1f MW, %.0f%% efficient", plant / 1e6, plant / fuelWatts * 100) : "";
		return Component.literal(name + ": " + state + "; " + (gen == null ? "" : gen.status()) + fuelLine + eff);
	}

	// ---- sound -----------------------------------------------------------------------------------------------------------------
	@Override
	public net.minecraft.sounds.SoundEvent loop() {
		return running.on() ? WildcatterSounds.TURBINE_WHINE : null;
	}

	@Override
	public float soundPitch() {
		return 1.3F;
	}

	@Override
	public float soundVolume() {
		return running.on() ? 1.0F : 0;
	}

	@Override
	public boolean grown() {
		return grown;
	}

	@Override
	public void markGrown() {
		grown = true;
		setChanged();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		remote.save(output);
		output.putBoolean("grown", grown);
		output.putString("phase", phase.name());
		output.putBoolean("wantRun", wantRun);
		output.putDouble("speed", speed);
		output.putDouble("fuel", fuelJoules);
		output.putDouble("ramp", ramp);
		output.putString("trip", trip);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		remote.load(input);
		running.load(input);
		grown = input.getBooleanOr("grown", grown);
		try {
			phase = Phase.valueOf(input.getStringOr("phase", "STOPPED"));
		} catch (IllegalArgumentException e) {
			phase = Phase.STOPPED;
		}
		wantRun = input.getBooleanOr("wantRun", false);
		speed = input.getDoubleOr("speed", 0);
		fuelJoules = input.getDoubleOr("fuel", 0);
		ramp = input.getDoubleOr("ramp", 0);
		trip = input.getStringOr("trip", "");
	}

	@Override
	public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
		return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected net.minecraft.nbt.CompoundTag updateTag(net.minecraft.core.HolderLookup.Provider registries) {
		return running.tag();
	}
}
