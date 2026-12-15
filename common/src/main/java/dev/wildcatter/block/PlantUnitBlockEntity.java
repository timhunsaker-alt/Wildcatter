package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.fluid.Product;
import dev.wildcatter.multiblock.BigPartEntity;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A process part of the gas plant (docs/multiblocks/gas-plant.md): it pulls from its inlet run, makes its products and holds a few
 * seconds of each at its outlet nozzles for whatever draws on them. Its nozzles are written in the part's own frame (drawn facing
 * north) and turned with it.
 */
public abstract class PlantUnitBlockEntity extends BlockEntity implements Inspectable, BigPartEntity, FluidNode, Mixed, dev.wildcatter.control.ControlDevice, dev.wildcatter.control.Measurable {
	/** Its HAND / OFF / AUTO: HAND runs as a unit always has, OFF holds it, and AUTO runs it while a PLC keeps enabling it (docs/multiblocks/plc.md). */
	protected final dev.wildcatter.control.Remote unitRemote = new dev.wildcatter.control.Remote(1);

	/** True while its selector and PLC hold it stopped; says so on its readout. It keeps what it holds. */
	protected boolean plcHold(net.minecraft.world.level.Level level) {
		if (unitRemote.hand() || unitRemote.on(0, level.getGameTime())) {
			return false;
		}
		status = unitRemote.auto() ? "HELD: its PLC is not enabling it" : "HELD: selector in OFF";
		return true;
	}

	@Override
	public String deviceName() {
		String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).getPath().replace('_', ' ');
		return id.isEmpty() ? "Unit" : Character.toUpperCase(id.charAt(0)) + id.substring(1);
	}

	@Override
	public List<Point> points() {
		return List.of(new Point("RUN ENABLE", true), new Point("AUTO", false), new Point("HELD", false), new Point("LEVEL 4-20 mA", false, Signal.MA));
	}

	@Override
	public boolean readPoint(int point) {
		return point == 1 ? unitRemote.auto() : point == 2 && status.startsWith("HELD");
	}

	@Override
	public void commandPoint(int point, boolean on, long gameTime) {
		if (point == 0) {
			unitRemote.command(0, on, gameTime);
		}
	}

	@Override
	public double readMa(int point) {
		return 4 + 16 * Math.min(1.03, measure(Quantity.LEVEL) / 100);
	}

	@Override
	public java.util.Map<BlockPos, String> hoaPositions() {
		return java.util.Map.of(worldPosition, unitRemote.hoa().name());
	}

	@Override
	public String cycleHoa(BlockPos cell) {
		setChanged();
		return unitRemote.cycle();
	}

	/** The fullest thing it holds, of what it can hold. */
	@Override
	public double measure(Quantity quantity) {
		if (quantity != Quantity.LEVEL) {
			return Double.NaN;
		}
		double most = 0;
		for (var entry : held.entrySet()) {
			double room = hold(entry.getKey());
			if (room > 0) {
				most = Math.max(most, entry.getValue() / room * 100);
			}
		}
		return most;
	}

	protected final Map<Product, Double> held = new EnumMap<>(Product.class);
	/**
	 * What a held cracked gas is made of, by weight (docs/multiblocks/cracker.md): ethylene, fuel gas, LPG, pyrolysis gasoline,
	 * residue. It travels with the gas from the furnace to the cold box, since what it is depends on what was cracked.
	 */
	protected final Map<Product, double[]> mix = new EnumMap<>(Product.class);
	protected String status = "starting";
	private boolean grown;

	protected PlantUnitBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** The product a nozzle gives, for a cell at {@code at} in the part's own frame and a side in that frame; null if none. */
	protected abstract @Nullable Product nozzle(int[] at, Direction localSide);

	/** How much of {@code product} it holds at most: a few seconds of its rated flow. */
	protected abstract double hold(Product product);

	/** Every inlet face this part draws on: with its outlets ({@link #nozzle}), all the places a pipe joins it (docs/ports.md). */
	protected List<Lines.Face> pipeInlets() {
		return List.of();
	}

	/**
	 * The inlet faces of {@link #pipeInlets} that take only gases: a 600 mm slurry pipe carries no gas (docs/questions/answers-grid.md 4),
	 * so it does not join them (Phase 25a).
	 */
	protected List<Lines.Face> gasInlets() {
		return List.of();
	}

	/** These lists of faces as one. */
	@SafeVarargs
	protected static List<Lines.Face> join(List<Lines.Face>... lists) {
		java.util.ArrayList<Lines.Face> out = new java.util.ArrayList<>();
		for (List<Lines.Face> list : lists) {
			out.addAll(list);
		}
		return out;
	}

	/**
	 * Whether a pipe joins {@code side} of {@code cell}: asked by the part blocks with real ports ({@link PipePorts#at}). Steel pipe
	 * joins every outlet and inlet; the 600 mm slurry pipe, which carries no gas, only an outlet of a liquid or slurry and an inlet
	 * that takes one (Phase 25a: it joined a gas nozzle before).
	 */
	public boolean pipePort(BlockPos cell, Direction side, PipeBlock.Kind kind) {
		if (kind != PipeBlock.Kind.GAS && kind != PipeBlock.Kind.SLURRY) {
			return false;
		}
		Product out = nozzle(LeasePartBlock.local(worldPosition, getBlockState(), cell), local(side));
		if (out != null && (kind == PipeBlock.Kind.GAS || !out.gas())) {
			return true;
		}
		return LeasePartBlock.on(pipeInlets(), cell, side) && (kind == PipeBlock.Kind.GAS || !LeasePartBlock.on(gasInlets(), cell, side));
	}

	/**
	 * Its pipe ports for the readout (docs/ports.md), as the machines of Phase 24a name theirs: each face of the part with an outlet
	 * (named by its product) or an inlet, "ports: north inlet; south sulfuric acid"; then pump water on any face, for a part that takes
	 * it (until Phase 25b).
	 */
	public String portNames() {
		Map<Direction, java.util.Set<String>> by = new EnumMap<>(Direction.class);
		List<BlockPos> cells = dev.wildcatter.multiblock.BigParts.cells(worldPosition, getBlockState());
		List<Lines.Face> inlets = pipeInlets();
		for (BlockPos cell : cells) {
			for (Direction side : Direction.values()) {
				if (cells.contains(cell.relative(side))) {
					continue;
				}
				Product out = offers(cell, side);
				if (out != null) {
					by.computeIfAbsent(side, d -> new java.util.LinkedHashSet<>()).add(out.label());
				} else if (LeasePartBlock.on(inlets, cell, side)) {
					by.computeIfAbsent(side, d -> new java.util.LinkedHashSet<>()).add("inlet");
				}
			}
		}
		StringBuilder text = new StringBuilder();
		for (Map.Entry<Direction, java.util.Set<String>> e : by.entrySet()) {
			text.append(text.isEmpty() ? "ports: " : "; ").append(PipeBlock.faceName(e.getKey())).append(' ').append(String.join(", ", e.getValue()));
		}
		if (this instanceof PipePorts.AnyFace) {
			text.append(text.isEmpty() ? "" : "; ").append("pipes: any face");
		} else if (this instanceof WaterUser) {
			text.append(text.isEmpty() ? "" : "; ").append("pump water: any face");
		}
		return text.toString();
	}

	/** The inlet faces: in the part's own frame, the cells {@code where} and their {@code side}. */
	protected List<Lines.Face> faces(java.util.function.Predicate<int[]> where, Direction side) {
		return LeasePartBlock.faces(worldPosition, getBlockState(), where, side);
	}

	protected double held(Product product) {
		return held.getOrDefault(product, 0.0);
	}

	protected double room(Product product) {
		return Math.max(0, hold(product) - held(product));
	}

	protected void add(Product product, double amount) {
		held.put(product, Math.min(hold(product), held(product) + amount));
		setChanged();
	}

	/** For the game test: {@code amount} of {@code product} in its hold, as if made, up to what it holds. */
	public void testAdd(Product product, double amount) {
		add(product, amount);
	}

	/** The make-up of a held cracked gas: ethylene, fuel gas, LPG, pyrolysis gasoline, residue. */
	@Override
	public double[] mixOf(Product product) {
		return mix.getOrDefault(product, new double[] {0, 0, 0, 0, 0});
	}

	/** Adds {@code amount} of a cracked gas made up as {@code in}, blending it with what is held. */
	protected void addMixed(Product product, double amount, double[] in) {
		double before = held(product);
		double[] old = mixOf(product);
		double[] out = new double[5];
		for (int i = 0; i < 5; i++) {
			out[i] = before + amount > 0 ? (old[i] * before + in[i] * amount) / (before + amount) : in[i];
		}
		mix.put(product, out);
		add(product, amount);
	}

	/** Pulls up to {@code max} of a cracked gas from the runs on {@code faces}, filling {@code into} with what it was made of. */
	protected double pullMixed(net.minecraft.world.level.Level level, List<Lines.Face> faces, Product product, double max, double[] into) {
		double got = 0;
		double[] sum = new double[5];
		for (Lines.Line line : Lines.lines(level, faces)) {
			for (Lines.Port port : Lines.sources(line, product, Pull.MACHINE, this)) {
				if (got >= max) {
					break;
				}
				double take = port.node().take(port.cell(), port.side(), product, max - got, Pull.MACHINE);
				double[] from = port.node() instanceof Mixed unit ? unit.mixOf(product) : new double[5];
				for (int i = 0; i < 5; i++) {
					sum[i] += from[i] * take;
				}
				got += take;
			}
		}
		for (int i = 0; i < 5; i++) {
			into[i] = got > 0 ? sum[i] / got : 0;
		}
		return got;
	}

	/** The side {@code side} (in the world) seen in the part's own frame. */
	private Direction local(Direction side) {
		Direction out = side;
		for (int i = 0; side.getAxis().isHorizontal() && i < dev.wildcatter.multiblock.BigParts.turns(getBlockState()); i++) {
			out = out.getCounterClockWise();
		}
		return out;
	}

	@Override
	public @Nullable Product offers(BlockPos cell, Direction side) {
		return nozzle(LeasePartBlock.local(worldPosition, getBlockState(), cell), local(side));
	}

	/** What a puller may have: a flare takes only a gas held above three quarters full (its back-pressure valve opens), never a liquid. */
	@Override
	public double available(BlockPos cell, Direction side, Product product, Pull pull) {
		if (offers(cell, side) != product) {
			return 0;
		}
		if (pull == Pull.FLARE) {
			return product.gas() ? Math.max(0, held(product) - hold(product) * Tuning.SEPARATOR_FLARE_ABOVE) : 0;
		}
		return held(product);
	}

	@Override
	public double take(BlockPos cell, Direction side, Product product, double max, Pull pull) {
		double got = Math.min(max, available(cell, side, product, pull));
		if (got > 0) {
			held.put(product, held(product) - got);
			setChanged();
		}
		return got;
	}

	/** Seconds per interval of a process part's work. */
	protected static double seconds() {
		return Tuning.WELL_INTERVAL / 20.0;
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
		unitRemote.save(output);
		for (Map.Entry<Product, Double> e : held.entrySet()) {
			output.putDouble("held_" + e.getKey().name(), e.getValue());
		}
		for (Map.Entry<Product, double[]> e : mix.entrySet()) {
			for (int i = 0; i < 5; i++) {
				output.putDouble("mix_" + e.getKey().name() + "_" + i, e.getValue()[i]);
			}
		}
		output.putBoolean("grown", grown);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		unitRemote.load(input);
		for (Product p : Product.values()) {
			double v = input.getDoubleOr("held_" + p.name(), 0);
			if (v > 0) {
				held.put(p, v);
			}
		}
		for (Product p : Product.values()) {
			if (held.containsKey(p) && input.getDoubleOr("mix_" + p.name() + "_0", -1) >= 0) {
				double[] m = new double[5];
				for (int i = 0; i < 5; i++) {
					m[i] = input.getDoubleOr("mix_" + p.name() + "_" + i, 0);
				}
				mix.put(p, m);
			}
		}
		grown = input.getBooleanOr("grown", grown);
	}
}
