package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.energy.Inspectable;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.multiblock.BigPartEntity;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A cable termination (Phase 24b, docs/phase24b-build-plan.md, docs/multiblocks/terminations.md): the joint between an insulated cable
 * and the bare line, one phase. The cable's conductor of its phase comes in on the bottom face of its lowest cell; the line leaves from
 * the top terminal, by a lead from a line insulator (a {@link LeadEnd}, DECIDED 13 (a)) or a bare wire of the same phase touching its
 * top face. It adds no impedance worth solving (a contact's resistance between its two ends, so its current can be read). Its voltage
 * is its block's tier from the world's standard. Its top terminal is not shock-checked, as an insulator's cap is not (unchanged rule).
 * <ul>
 * <li>{@code termination_hv}: an outdoor composite termination, 123-145 kV class (IEC 60840; NKT TD 123-145, 1.955 m), a 1 x 2 x 1
 * column ({@link TerminationColumnBlock}); this entity is in its base cell.</li>
 * <li>{@code termination_dist}: a cold-shrink outdoor termination, IEEE 48 Class 1, 15 kV (3M QT-II, about 0.25 m), one block hung
 * on a wood pole ({@link TerminationBlock}).</li>
 * </ul>
 */
public class TerminationBlockEntity extends BlockEntity implements CircuitPart, Inspectable, LeadEnd, BigPartEntity {
	private int base = -1;
	private int top = -1;
	private int link = -1;
	private double volts;
	private double amps;
	private boolean grown;
	/** Latched once it has hung on a pole (the distribution one): it then falls when its pole goes. */
	private boolean hung;

	public TerminationBlockEntity(BlockPos pos, BlockState state) {
		super(WildcatterBlocks.TERMINATION_ENTITY, pos, state);
	}

	/** True for the 138 kV column, false for the 12.47 kV cold-shrink one. */
	public boolean column() {
		return getBlockState().getBlock() instanceof TerminationColumnBlock;
	}

	public Voltage voltage() {
		return column() ? Voltage.HIGH : Voltage.DISTRIBUTION;
	}

	public Conductor phase() {
		return getBlockState().getValue(TerminationBlock.CONDUCTOR);
	}

	/** The cell whose top face carries the line terminal: the column's upper cell, or the one block. */
	public BlockPos topCell() {
		return column() ? worldPosition.above() : worldPosition;
	}

	public boolean hung() {
		return hung;
	}

	public double volts() {
		return volts;
	}

	public double amps() {
		return amps;
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return hasPortAt(worldPosition, face, role, voltage);
	}

	/**
	 * The cable only on the bottom face of the lowest cell; the line (a bare wire of its phase) only on the top face of the top cell. No
	 * other face joins, and insulated cable against its top does not either: cable ends in a termination, it does not leave one.
	 */
	@Override
	public boolean hasPortAt(BlockPos cell, Direction face, Conductor role, Voltage voltage) {
		return voltage == voltage() && role == phase()
				&& ((face == Direction.DOWN && cell.equals(worldPosition)) || (face == Direction.UP && cell.equals(topCell()) && !cableOnTop()));
	}

	/** Insulated cable stands on its top terminal: it does not join there. */
	private boolean cableOnTop() {
		return level != null && level.getBlockState(topCell().above()).getBlock() instanceof MultiCableBlock;
	}

	@Override
	public void build(Circuit circuit) {
		if (!hung && level != null && !column() && WoodPoleBlock.poleBeside(level, worldPosition)) {
			hung = true;
			setChanged();
		}
		base = circuit.node();
		top = circuit.node();
		link = circuit.resistor(base, top, Tuning.CONTACT_OHMS);
		circuit.port(worldPosition, Direction.DOWN, phase(), voltage(), base, Tuning.CONTACT_OHMS / 2, false);
		if (!cableOnTop()) {
			circuit.port(topCell(), Direction.UP, phase(), voltage(), top, Tuning.CONTACT_OHMS / 2, false);
		}
		pruneLeads();
		circuit.publish(worldPosition, top);   // a lead from a line insulator lands on the top terminal
	}

	@Override
	public void apply(Circuit circuit, int ticks) {
		volts = top >= 0 ? circuit.voltage(top) : 0;
		amps = link >= 0 ? Math.abs(circuit.current(link)) : 0;
		syncColours();
	}

	/** Its phase tape in the world's standard's colours: one set by a command has NEC's until its first solve, as a wire's band has. */
	private void syncColours() {
		if (level == null || level.isClientSide()) {
			return;
		}
		for (BlockPos cell : column() ? java.util.List.of(worldPosition, topCell()) : java.util.List.of(worldPosition)) {
			BlockState there = level.getBlockState(cell);
			BlockState coloured = there.getBlock() == getBlockState().getBlock() ? WireShape.colours(there) : there;
			if (coloured != there) {
				level.setBlock(cell, coloured, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
			}
		}
	}

	@Override
	public Component inspect() {
		String kv = Math.abs(volts) >= 1000 ? String.format("%.1f kV", Math.abs(volts) / 1000) : String.format("%.0f V", Math.abs(volts));
		String line = !leadsIn.isEmpty() ? "; lead to the " + (column() ? "string" : "pin") + " above" : "; no lead: string one down from the line insulator with a spool";
		String a = amps < 10 ? String.format("%.2f A", amps) : String.format("%.0f A", amps);
		return Component.literal(String.format("Cable termination %s, phase %s: %s to earth, %s", voltage().label(), phase().name(), kv, a) + line);
	}

	// ---- leads from a line insulator (LeadEnd) ----------------------------------------------------------------------------------------
	private final Set<BlockPos> leadsIn = new HashSet<>();

	@Override
	public Set<BlockPos> leadsIn() {
		return leadsIn;
	}

	@Override
	public Collection<BlockPos> links() {
		return leadsIn;
	}

	@Override
	public Voltage leadVoltage() {
		return voltage();
	}

	@Override
	public Conductor leadConductor() {
		return phase();
	}

	/** The lug on the top: 0.95 of the column's upper cell (docs/multiblocks/terminations.md), 0.85 of the cold-shrink one's block. */
	@Override
	public double leadY() {
		return column() ? 1.95 : 0.85;
	}

	@Override
	public BlockPos leadCell() {
		return topCell();
	}

	/** Forgets a lead whose insulator is gone or no longer holds it. */
	private void pruneLeads() {
		if (level != null && leadsIn.removeIf(at -> level.isLoaded(at) && !(level.getBlockEntity(at) instanceof InsulatorBlockEntity i && i.hasLeadTo(worldPosition)))) {
			setChanged();
		}
	}

	// ---- saving -------------------------------------------------------------------------------------------------------------------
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
		output.putBoolean("grown", grown);
		output.putBoolean("hung", hung);
		output.putInt("leadsIn", leadsIn.size());
		int k = 0;
		for (BlockPos at : leadsIn) {
			output.putLong("leadIn" + k++, at.asLong());
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		grown = input.getBooleanOr("grown", false);
		hung = input.getBooleanOr("hung", false);
		leadsIn.clear();
		for (int k = 0; k < input.getIntOr("leadsIn", 0); k++) {
			leadsIn.add(BlockPos.of(input.getLongOr("leadIn" + k, 0)));
		}
	}
}
