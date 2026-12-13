package dev.wildcatter.block;

import dev.wildcatter.Tuning;
import dev.wildcatter.WildcatterBlocks;
import dev.wildcatter.WildcatterSounds;
import dev.wildcatter.circuit.Circuit;
import dev.wildcatter.circuit.CircuitPart;
import dev.wildcatter.circuit.Conductor;
import dev.wildcatter.circuit.Motor;
import dev.wildcatter.energy.ElectricalStandard;
import dev.wildcatter.energy.Voltage;
import dev.wildcatter.fluid.Product;
import dev.wildcatter.kinetic.Kinetic;
import dev.wildcatter.kinetic.RotorBlock;
import dev.wildcatter.kinetic.Spin;
import dev.wildcatter.multiblock.BigPart;
import dev.wildcatter.safety.Bondable;
import dev.wildcatter.safety.Grounding;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A powered part of a refining or petrochemical unit (docs/multiblocks/crude-units.md, cracker.md): the topping unit's pump and
 * air-cooler skid, the desalter's grid transformer, the crude charge pump, the overhead fin-fan condenser, the polyethylene reactor's
 * cycle gas compressor and the pelletizer's extruder. Its unit's controller asks for it each interval with {@link #drive}; it runs
 * while asked. Its terminal box is on the west face of its main cell.
 */
public class UnitMotorBlockEntity extends PlantUnitBlockEntity implements CircuitPart, Bondable, Kinetic, dev.wildcatter.kinetic.Sounding {
	private @Nullable Motor motor;
	private final dev.wildcatter.kinetic.RunningSound running = new dev.wildcatter.kinetic.RunningSound();
	private final Spin spin = new Spin();
	private boolean wanted;
	private double volts;
	private long called = -1000;

	public UnitMotorBlockEntity(BlockPos pos, BlockState state) {
		this(WildcatterBlocks.UNIT_MOTOR_ENTITY, pos, state);
	}

	protected UnitMotorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** The part's id: what it is. */
	public String kind() {
		return getBlockState().getBlock() instanceof BigPart part ? part.shapeName() : "";
	}

	public Motor motor() {
		if (motor == null) {
			motor = switch (kind()) {
				case "topping_skid" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.TOPPING_SKID_WATTS);
				case "desalter" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.DESALTER_WATTS);
				case "crude_charge_pump" -> new Motor(true, Voltage.MEDIUM, Tuning.CHARGE_PUMP_WATTS);
				case "overhead_condenser" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CONDENSER_FAN_WATTS);
				case "polyethylene_reactor" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PE_REACTOR_WATTS);
				case "pelletizer" -> new Motor(true, Voltage.MEDIUM, Tuning.PELLETIZER_WATTS);
				case "air_cooled_condenser" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ACC_FAN_WATTS);
				case "hrsg_feed_pump" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.HRSG_FEED_PUMP_WATTS);
				case "main_blower" -> new Motor(true, Voltage.MEDIUM, Tuning.ACID_BLOWER_WATTS);
				case "jaw_crusher" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.JAW_CRUSHER_WATTS);
				case "sag_mill" -> new Motor(true, Voltage.MEDIUM, Tuning.SAG_MILL_WATTS);
				case "leach_tank" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.LEACH_AGITATOR_WATTS);
				case "ccd_thickener" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.THICKENER_RAKE_WATTS);
				case "sx_circuit" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.SX_MIXER_WATTS);
				case "precipitation_tank" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PRECIP_AGITATOR_WATTS);
				case "drum_filler" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.DRUM_FILLER_WATTS);
				case "uranium_calciner" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CALCINER_WATTS);
				case "cathode_gas_scrubber" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CATHODE_SCRUBBER_WATTS);
				case "koh_scrubber" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.KOH_SCRUBBER_WATTS);
				case "cascade_cooling_skid" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CASCADE_SKID_WATTS);
				case "sampling_autoclave" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.SAMPLING_WATTS);
				case "co2_liquefier" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CO2_LIQUEFIER_WATTS);
				case "ro_unit" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.RO_WATTS);
				case "oxygen_generator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.O2_GENERATOR_WATTS);
				case "cold_traps" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.COLD_TRAP_WATTS);
				case "distillation_columns" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.REBOILER_WATTS);
				case "cold_traps_large" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.COLD_TRAP_WATTS * Tuning.CONVERSION_LARGE_SCALE);
				case "distillation_columns_large" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.REBOILER_WATTS * Tuning.CONVERSION_LARGE_SCALE);
				case "cylinder_filler" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CYLINDER_FILLER_WATTS);
				case "hf_kiln" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.HF_KILN_WATTS);
				case "feed_station" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.FEED_STATION_WATTS);
				case "product_takeoff" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PRODUCT_TAKEOFF_WATTS);
				case "tails_takeoff" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.TAILS_TAKEOFF_WATTS);
				case "mineral_separator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.MINERAL_SEPARATOR_WATTS);
				case "chlorinator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CHLORINATOR_WATTS);
				case "hafnium_column" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.HAFNIUM_COLUMN_WATTS);
				case "kroll_reactor" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.KROLL_WATTS);
				case "vacuum_distillation" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.VACUUM_DISTILLATION_WATTS);
				case "var_furnace" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.VAR_WATTS);
				case "extrusion_press" -> new Motor(true, Voltage.MEDIUM, Tuning.EXTRUSION_PRESS_WATTS);
				case "pilger_mill" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PILGER_WATTS);
				case "fumed_silica_burner" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.FUMED_SILICA_WATTS);
				case "pidgeon_furnace" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PIDGEON_PUMP_WATTS);
				case "chromate_kiln" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CHROMATE_KILN_WATTS);
				case "vacuum_anneal_furnace" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ANNEAL_FURNACE_WATTS);
				case "uf6_autoclave" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.AUTOCLAVE_WATTS);
				case "idr_kiln" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.IDR_KILN_WATTS);
				case "granulator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.GRANULATOR_WATTS);
				case "pellet_press" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PELLET_PRESS_WATTS);
				case "sintering_furnace" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.SINTERING_FURNACE_WATTS);
				case "pellet_grinder" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PELLET_GRINDER_WATTS);
				case "rod_loader" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ROD_LOADER_WATTS);
				case "rod_welder" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ROD_WELDER_WATTS);
				case "assembly_fixture" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ASSEMBLY_FIXTURE_WATTS);
				case "pellet_inspection" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PELLET_INSPECTION_WATTS);
				case "rod_inspection" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ROD_INSPECTION_WATTS);
				case "scrap_oxidizer" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.SCRAP_OXIDIZER_WATTS);
				case "hf_recovery_condenser" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.HF_CONDENSER_WATTS);
				case "ifba_coater" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.IFBA_COATER_WATTS);
				case "helium_recovery_unit" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.HELIUM_UNIT_WATTS);
				case "crdm_head" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CRDM_WATTS);
				case "pressurizer" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PZR_HEATER_WATTS);
				case "cvcs_skid" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CVCS_WATTS);
				case "aux_feed_pump" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.AFW_WATTS);
				case "reactor_coolant_pump" -> new Motor(true, Voltage.MEDIUM, Tuning.RCP_WATTS);
				case "borax_dissolver" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.DISSOLVER_WATTS);
				case "boric_acid_crystallizer" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CRYSTALLIZER_WATTS);
				case "b4c_furnace" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.B4C_FURNACE_WATTS);
				case "rcca_bench" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.RCCA_BENCH_WATTS);
				case "condensate_pump" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CONDENSATE_PUMP_WATTS);
				case "rhr_pump" -> new Motor(true, Voltage.MEDIUM, Tuning.RHR_WATTS);
				case "main_feed_pump" -> new Motor(true, Voltage.MEDIUM, Tuning.MAIN_FEED_PUMP_WATTS);
				case "circulating_water_pump" -> new Motor(true, Voltage.MEDIUM, Tuning.CW_PUMP_WATTS);
				case "ball_mill" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.BALL_MILL_WATTS);
				case "digester" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.DIGESTER_WATTS);
				case "flash_tanks" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.FLASH_PUMP_WATTS);
				case "settler", "mud_washer" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.SETTLER_RAKE_WATTS);
				case "residue_filter_press" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.FILTER_PRESS_WATTS);
				case "polishing_filter" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.POLISHING_FILTER_WATTS);
				case "precipitator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PRECIPITATOR_WATTS);
				case "hydrate_filter" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.HYDRATE_FILTER_WATTS);
				case "calciner" -> new Motor(true, Voltage.MEDIUM, Tuning.CALCINER_FAN_WATTS);
				case "evaporator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.EVAPORATOR_WATTS);
				case "causticizer" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CAUSTICIZER_WATTS);
				case "package_boiler" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PROCESS_BOILER_WATTS);
				case "lime_kiln" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.LIME_KILN_WATTS);
				case "alf3_reactor" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ALF3_WATTS);
				case "bagging_station" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.BAGGING_WATTS);
				case "chlorine_filler" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CL2_FILLER_WATTS);
				case "coker_fractionator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.COKER_FRACTIONATOR_WATTS);
				case "coker_heater" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.COKER_PUMP_WATTS);
				case "coke_drum" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.COKE_DRUM_WATTS);
				case "coke_pit" -> new Motor(true, Voltage.MEDIUM, Tuning.COKE_CUTTER_WATTS);
				case "coke_kiln" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.COKE_KILN_WATTS);
				case "coke_cooler" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.COKE_COOLER_WATTS);
				case "coal_tower" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.COAL_TOWER_WATTS);
				case "coke_oven_battery" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.LARRY_CAR_WATTS);
				case "pusher_machine" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PUSHER_WATTS);
				case "coke_quench_tower" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.QUENCH_PUMP_WATTS);
				case "byproduct_plant" -> new Motor(true, Voltage.MEDIUM, Tuning.EXHAUSTER_WATTS);
				case "tar_still" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.TAR_STILL_WATTS);
				case "paste_plant" -> new Motor(true, Voltage.MEDIUM, Tuning.PASTE_PLANT_WATTS);
				case "forming_press" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.FORMING_PRESS_WATTS);
				case "baking_furnace" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.BAKING_FAN_WATTS);
				case "rodding_shop" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.RODDING_WATTS);
				case "ftc_fan" -> new Motor(true, Voltage.MEDIUM, Tuning.FTC_FAN_WATTS);
				case "casting_machine" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CASTER_WATTS);
				case "nitrogen_generator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.N2_GENERATOR_WATTS);
				case "syngas_compressor" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.SYNGAS_COMPRESSOR_WATTS);
				case "ammonia_converter" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.AMMONIA_CONVERTER_WATTS);
				case "nitric_acid_unit" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.NITRIC_UNIT_WATTS);
				case "emulsion_blender" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.EMULSION_BLENDER_WATTS);
				case "moly_roaster" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ROASTER_WATTS);
				case "aluminothermic_vessel" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.VESSEL_FAN_WATTS);
				case "fluid_bed_roaster" -> new Motor(true, Voltage.MEDIUM, Tuning.NI_ROASTER_WATTS);
				case "peirce_smith_converter" -> new Motor(true, Voltage.MEDIUM, Tuning.PS_BLOWER_WATTS);
				case "chlorine_leach_reactor" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.LEACH_WATTS);
				case "ni_purification" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PURIFICATION_WATTS);
				case "aod_converter" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.AOD_WATTS);
				case "phosphate_mill" -> new Motor(true, Voltage.MEDIUM, Tuning.PHOSPHATE_MILL_WATTS);
				case "phosphoric_reactor" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PHOSPHORIC_REACTOR_WATTS);
				case "tilting_pan_filter" -> new Motor(true, Voltage.MEDIUM, Tuning.PAN_FILTER_WATTS);
				case "acid_evaporator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ACID_EVAPORATOR_WATTS);
				case "granulation_plant" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.GRANULATION_WATTS);
				case "potash_dissolver" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.POTASH_DISSOLVER_WATTS);
				case "vacuum_crystallizer" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.VACUUM_CRYSTALLIZER_WATTS);
				case "potash_dryer" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.POTASH_DRYER_WATTS);
				case "acid_pretreatment" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ACID_PRETREATMENT_WATTS);
				case "depa_topo_circuit" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.DEPA_TOPO_WATTS);
				case "meter_building" -> new Motor(false, Voltage.LOW, Tuning.METER_BUILDING_WATTS);   // residential, single-phase
				case "personnel_monitor" -> new Motor(false, Voltage.LOW, Tuning.PERSONNEL_MONITOR_WATTS);   // residential, single-phase (19b)
				case "cask_loading_station" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CASK_STATION_WATTS);
				case "new_fuel_inspection_stand" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.INSPECTION_STAND_WATTS);
				case "barite_mill" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.BARITE_MILL_WATTS);
				case "bentonite_dryer" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.BENTONITE_MILL_WATTS);
				case "mud_hopper" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.MUD_HOPPER_WATTS);
				case "calcium_chloride_unit" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CACL2_UNIT_WATTS);
				case "remote_choke_panel" -> new Motor(false, Voltage.LOW, Tuning.CHOKE_PANEL_WATTS);   // residential, single-phase
				case "storage_compressor" -> new Motor(true, Voltage.MEDIUM, Tuning.STORAGE_COMPRESSOR_WATTS);
				case "glycol_dehydrator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.DEHYDRATOR_WATTS);
				case "frasch_water_heater" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.FRASCH_CHARGE_PUMP_WATTS);
				case "lift_air_compressor" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.LIFT_AIR_WATTS);
				case "bop_accumulator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ACCUMULATOR_WATTS);
				case "brine_saturator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.BRINE_SATURATOR_WATTS);
				case "brine_treatment" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.BRINE_TREATMENT_WATTS);
				case "chlorine_train" -> new Motor(true, Voltage.MEDIUM, Tuning.CL2_COMPRESSOR_WATTS);
				case "ti_chlorinator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.TI_CHLORINATOR_WATTS);
				case "ticl4_purification" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.TICL4_PURIFICATION_WATTS);
				case "vpsa_oxygen" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.VPSA_WATTS);
				case "pigment_finishing" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.PIGMENT_FINISHING_WATTS);
				case "decrepitation_kiln" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.DECREPITATION_KILN_WATTS);
				case "acid_roast_kiln" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.ACID_ROAST_KILN_WATTS);
				case "lithium_leach" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.LITHIUM_LEACH_WATTS);
				case "lioh_crystallizer" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.LIOH_CRYSTALLIZER_WATTS);
				case "lithium_carbonator" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.LITHIUM_CARBONATOR_WATTS);
				case "graphite_line" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.GRAPHITE_LINE_WATTS);
				case "graphite_furnace" -> new Motor(true, Voltage.DISTRIBUTION, Tuning.GRAPHITE_FURNACE_WATTS);   // its furnace transformer on a distribution feeder
				case "lfp_kiln" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.LFP_KILN_WATTS);
				case "cell_line" -> new Motor(true, Voltage.INDUSTRIAL, Tuning.CELL_LINE_WATTS);
				default -> new Motor(true, Voltage.INDUSTRIAL, 1000.0);
			};
		}
		return motor;
	}

	public boolean isLive() {
		return Math.abs(volts) > Tuning.SHOCK_MIN_VOLTS;
	}

	/** The unit's controller asks it to run; returns how hard it is running now, 0 to 1. */
	public double drive(Level level) {
		if (plcHold(level)) {
			return 0;   // not called, so its motor stops
		}
		called = level.getGameTime();
		return motor().reversed() ? 0 : motor().output();
	}

	/** Runs its load with no unit to hold it: a supply that is always on (a meter building's heaters and analysers); 0 to 1. */
	protected double power(Level level) {
		called = level.getGameTime();
		return motor().reversed() ? 0 : motor().output();
	}

	/** For a readout: the part's name and its motor's state. */
	public String describe() {
		return name() + ": " + motor().describe();
	}

	protected String name() {
		return switch (kind()) {
			case "topping_skid" -> "pump and air-cooler skid";
			case "desalter" -> "desalter";
			case "crude_charge_pump" -> "charge pump";
			case "overhead_condenser" -> "overhead condenser";
			case "polyethylene_reactor" -> "reactor's cycle gas compressor";
			case "pelletizer" -> "pelletizer";
			case "air_cooled_condenser" -> "condenser fans";
			case "hrsg_feed_pump" -> "feed pump";
			case "main_blower" -> "main blower";
			case "jaw_crusher" -> "jaw crusher";
			case "sag_mill" -> "SAG mill";
			case "leach_tank" -> "leach agitator";
			case "ccd_thickener" -> "thickener rake";
			case "sx_circuit" -> "SX mixers";
			case "precipitation_tank" -> "precipitation agitator";
			case "drum_filler" -> "drum filler";
			case "oxygen_generator" -> "oxygen generator's air compressor";
			case "cold_traps", "cold_traps_large" -> "refrigeration";
			case "distillation_columns", "distillation_columns_large" -> "reboiler";
			case "cylinder_filler" -> "filler";
			case "hf_kiln" -> "kiln drive";
			case "feed_station" -> "heater";
			case "product_takeoff", "tails_takeoff" -> "refrigeration";
			case "mineral_separator" -> "separators";
			case "chlorinator" -> "fluidizing blower";
			case "hafnium_column", "kroll_reactor", "vacuum_distillation", "vacuum_anneal_furnace" -> "furnace";
			case "var_furnace" -> "arc supply";
			case "extrusion_press" -> "hydraulic pumps";
			case "fumed_silica_burner" -> "burner fans and baghouse";
			case "pidgeon_furnace" -> "vacuum pumps";
			case "chromate_kiln" -> "kiln drive and fans";
			case "pilger_mill" -> "mill drive";
			case "uf6_autoclave" -> "heaters";
			case "idr_kiln" -> "kiln heaters and drive";
			case "granulator" -> "granulator";
			case "pellet_press" -> "press";
			case "sintering_furnace" -> "furnace";
			case "pellet_grinder" -> "grinder";
			case "rod_loader" -> "loader";
			case "rod_welder" -> "welding sets";
			case "assembly_fixture" -> "fixture drives";
			case "pellet_inspection" -> "conveyor, gauges and cameras";
			case "rod_inspection" -> "X-ray set, vacuum pumps and scanner";
			case "scrap_oxidizer" -> "furnace heaters and fan";
			case "hf_recovery_condenser" -> "condensate pumps and chiller";
			case "ifba_coater" -> "sputter power supply and vacuum pumps";
			case "helium_recovery_unit" -> "cold box compressors";
			case "crdm_head" -> "rod drive power";
			case "pressurizer" -> "heaters";
			case "cvcs_skid" -> "charging pump";
			case "aux_feed_pump" -> "aux feed pump";
			case "reactor_coolant_pump" -> "pump motor";
			case "borax_dissolver" -> "agitator and heaters";
			case "boric_acid_crystallizer" -> "centrifuge and dryer";
			case "b4c_furnace" -> "furnace transformer";
			case "rcca_bench" -> "welders";
			case "condensate_pump" -> "condensate pump";
			case "rhr_pump" -> "RHR pump";
			case "main_feed_pump" -> "feed pump";
			case "circulating_water_pump" -> "circulating water pump";
			case "ball_mill" -> "mill motor";
			case "digester", "precipitator", "causticizer" -> "agitator";
			case "flash_tanks", "polishing_filter", "evaporator" -> "pumps";
			case "settler", "mud_washer" -> "rake drive";
			case "residue_filter_press" -> "hydraulics";
			case "hydrate_filter" -> "vacuum pump";
			case "calciner" -> "ID fan";
			case "package_boiler" -> "feed pump and fan";
			case "lime_kiln" -> "blower";
			case "alf3_reactor" -> "fluidizing fan";
			case "bagging_station" -> "filler";
			case "chlorine_filler" -> "refrigeration";
			case "coker_fractionator", "tar_still" -> "pumps";
			case "coker_heater" -> "charge pump";
			case "coke_drum" -> "unheading hydraulics";
			case "coke_pit" -> "jet pump";
			case "coke_kiln" -> "kiln drive";
			case "coke_cooler" -> "cooler drive";
			case "coal_tower" -> "conveyor";
			case "coke_oven_battery" -> "larry car";
			case "pusher_machine" -> "pusher";
			case "coke_quench_tower" -> "quench pump";
			case "byproduct_plant" -> "exhauster";
			case "paste_plant" -> "mixer";
			case "forming_press" -> "vibro-compactor";
			case "baking_furnace" -> "exhaust fan";
			case "rodding_shop" -> "induction furnace";
			case "ftc_fan" -> "main fan";
			case "casting_machine" -> "mould chain";
			case "nitrogen_generator" -> "air compressor";
			case "syngas_compressor" -> "compressor";
			case "ammonia_converter" -> "circulator and chiller";
			case "nitric_acid_unit" -> "air blower";
			case "uranium_calciner" -> "rabble drive and off-gas fan";
			case "cathode_gas_scrubber" -> "bed heaters and pump";
			case "koh_scrubber" -> "recirculation pumps";
			case "cascade_cooling_skid" -> "cooling water pumps";
			case "sampling_autoclave" -> "steam heater and sample pump";
			case "co2_liquefier" -> "compressor and refrigeration";
			case "ro_unit" -> "high-pressure pumps";
			case "emulsion_blender" -> "mixer";
			case "moly_roaster" -> "rabble drive and fans";
			case "aluminothermic_vessel" -> "baghouse fan";
			case "fluid_bed_roaster" -> "fluidizing blower";
			case "peirce_smith_converter" -> "air blower";
			case "chlorine_leach_reactor" -> "agitator";
			case "ni_purification" -> "mixer-settler drives and pumps";
			case "aod_converter" -> "tilt drive and fume fan";
			case "phosphate_mill" -> "mill motor";
			case "phosphoric_reactor" -> "agitators";
			case "tilting_pan_filter" -> "vacuum pump";
			case "acid_evaporator" -> "circulation pump";
			case "granulation_plant" -> "granulator drives";
			case "potash_dissolver" -> "agitators";
			case "vacuum_crystallizer" -> "pumps";
			case "potash_dryer" -> "fans and compactor";
			case "acid_pretreatment" -> "clarifier and blower";
			case "depa_topo_circuit" -> "mixers";
			case "meter_building" -> "heaters, chromatograph and RTU charger";
			case "personnel_monitor" -> "detectors and shower heater";
			case "cask_loading_station" -> "welder, vacuum pump and helium skid";
			case "new_fuel_inspection_stand" -> "lights and camera";
			case "barite_mill" -> "roller mill";
			case "bentonite_dryer" -> "mill and dryer fan";
			case "mud_hopper" -> "mixing pump";
			case "calcium_chloride_unit" -> "agitator and evaporator pumps";
			case "remote_choke_panel" -> "hydraulic pump";
			case "storage_compressor" -> "compressor motor";
			case "glycol_dehydrator" -> "glycol pumps and cooler";
			case "frasch_water_heater" -> "charge pump";
			case "lift_air_compressor" -> "screw compressor";
			case "bop_accumulator" -> "accumulator pump";
			case "brine_saturator" -> "agitator and brine pumps";
			case "brine_treatment" -> "clarifier, filter and IX pumps";
			case "chlorine_train" -> "chlorine compressor";
			case "ti_chlorinator" -> "fluidizing blower";
			case "ticl4_purification" -> "reboiler";
			case "vpsa_oxygen" -> "blower and vacuum pump";
			case "pigment_finishing" -> "mills, filters and dryer fans";
			case "decrepitation_kiln" -> "kiln drive and fans";
			case "acid_roast_kiln" -> "pug mill and kiln drive";
			case "lithium_leach" -> "agitators and belt filter";
			case "lioh_crystallizer" -> "pumps, chiller and centrifuges";
			case "lithium_carbonator" -> "agitator and pumps";
			case "graphite_line" -> "crusher, flotation cells and spheroidising mills";
			case "graphite_furnace" -> "furnace transformer";
			case "lfp_kiln" -> "kiln heaters and roller drive";
			case "cell_line" -> "coaters, dry room, assembly and formation chargers";
			default -> kind();
		};
	}

	// ---- nozzles ----------------------------------------------------------------------------------------------------------------
	/** The feed faces: the topping skid's pump suction and the desalter's inlet, on the north face of the front cells. */
	public List<Lines.Face> feed() {
		return faces(at -> at[2] == 0 && at[1] == 0, Direction.NORTH);
	}

	@Override
	protected java.util.List<Lines.Face> pipeInlets() {
		return kind().equals("desalter") || kind().equals("topping_skid") ? feed() : java.util.List.of();
	}

	@Override
	protected @Nullable Product nozzle(int[] at, Direction side) {
		if (side != Direction.SOUTH) {
			return null;
		}
		return switch (kind()) {
			case "topping_skid" -> at[2] == 3 && at[1] == 0 ? Product.GASOLINE : null;
			case "overhead_condenser" -> at[2] != 7 ? null : at[1] == 0 ? Product.GASOLINE : at[1] == 1 ? Product.LPG : null;
			default -> null;
		};
	}

	@Override
	protected double hold(Product product) {
		return kind().equals("overhead_condenser") ? 200 : 50;
	}

	/** Adds a product at its nozzle; returns what did not fit. */
	public double give(Product product, double amount) {
		double fits = Math.min(amount, room(product));
		add(product, fits);
		return amount - fits;
	}

	public double roomFor(Product product) {
		return room(product);
	}

	// ---- the motor ---------------------------------------------------------------------------------------------------------------
	/** The faces of its main cell its motor's box takes cable on: the one {@link #boxSide()} gives, unless a part's box stands elsewhere. */
	protected List<Direction> boxFaces() {
		return List.of(LeasePartBlock.world(getBlockState(), boxSide()));
	}

	/** The face of its main cell its terminal box is on, in its own frame: the west, unless a part against it covers that. */
	protected Direction boxSide() {
		return Direction.WEST;
	}

	@Override
	public boolean hasPort(Direction face, Conductor role, Voltage voltage) {
		return false;
	}

	@Override
	public boolean hasPortAt(BlockPos cell, Direction face, Conductor role, Voltage voltage) {
		return cell.equals(worldPosition) && boxFaces().contains(face) && voltage == motor().voltage() && role != Conductor.N;
	}

	@Override
	public void build(Circuit circuit) {
		motor().build(circuit, worldPosition, boxFaces());
	}

	@Override
	public void apply(Circuit circuit, int ticks) {
		motor().apply(circuit, ticks, wanted);
		volts = motor().volts();
	}

	/** The motor's speed at full load, read from the standard's frequency. */
	private double rpm() {
		int poles = switch (kind()) {
			case "crude_charge_pump", "polyethylene_reactor", "hrsg_feed_pump", "main_blower" -> 2;
			case "desalter" -> 0;
			default -> 4;
		};
		return poles == 0 ? 0 : 120.0 * ElectricalStandard.active().hertz() / poles * 0.985;
	}

	public static void tick(Level level, BlockPos pos, BlockState state, UnitMotorBlockEntity part) {
		Motor motor = part.motor();
		part.running.update(part, motor.output() > 0);
		boolean turning = motor.state() == Motor.State.RUNNING && !motor.stalled();
		part.spin.setRpm(turning ? (float) (part.rpm() * (motor.reversed() ? -1 : 1)) : 0);
		if (part.spin.needsSync()) {
			part.spin.markSynced();
			level.sendBlockUpdated(pos, state, state, 3);
		}
		if ((level.getGameTime() + pos.hashCode()) % Tuning.WELL_INTERVAL == 0) {
			part.wanted = level.getGameTime() - part.called < 40;
			part.work(level);
			part.setChanged();
		}
	}

	/** A subclass's own work each interval (the reactor, the pelletizer). */
	protected void work(Level level) {
	}

	@Override
	public Component inspect() {
		String label = switch (kind()) {
			case "topping_skid" -> "Topping unit skid (charge pump 10 hp and air cooler 5 hp, " + Voltage.INDUSTRIAL.label() + ")";
			case "desalter" -> "Electrostatic desalter (its grid transformer, " + Math.round(Tuning.DESALTER_WATTS / 1000) + " kW, " + Voltage.INDUSTRIAL.label() + ")";
			case "crude_charge_pump" -> "Crude charge pump (250 hp, " + Voltage.MEDIUM.label() + ")";
			case "overhead_condenser" -> "Overhead fin-fan condenser (four 25 hp fans, " + Voltage.INDUSTRIAL.label() + ")";
			case "air_cooled_condenser" -> "Air-cooled condenser (four 50 hp fans, " + Voltage.INDUSTRIAL.label() + ")";
			case "hrsg_feed_pump" -> "HRSG feed pump (60 hp, " + Voltage.INDUSTRIAL.label() + ")";
			case "main_blower" -> "Main blower (" + Math.round(Tuning.ACID_BLOWER_WATTS / 1000) + " kW, " + Voltage.MEDIUM.label() + ")";
			case "crdm_head" -> "CRDM head (5 magnetic-jack rod drives, " + Math.round(Tuning.CRDM_WATTS / 1000) + " kW, " + Voltage.INDUSTRIAL.label() + ")";
			case "rhr_pump" -> "RHR pump (" + Math.round(Tuning.RHR_WATTS / 1000) + " kW, " + Voltage.MEDIUM.label() + ")";
			case "condensate_pump" -> "Condensate pump (" + Math.round(Tuning.CONDENSATE_PUMP_WATTS / 1000) + " kW, " + Voltage.INDUSTRIAL.label() + ")";
			case "main_feed_pump" -> "Main feed pump (" + Math.round(Tuning.MAIN_FEED_PUMP_WATTS / 1000) + " kW, " + Voltage.MEDIUM.label() + ")";
			case "pressurizer" -> "Pressurizer (heaters " + Math.round(Tuning.PZR_HEATER_WATTS / 1000) + " kW, " + Voltage.INDUSTRIAL.label() + ")";
			case "ftc_fan" -> "Fume treatment centre main fan (" + Math.round(Tuning.FTC_FAN_WATTS / 1000) + " kW, " + Voltage.MEDIUM.label() + ")";
			case "pusher_machine" -> "Coke pusher machine (" + Math.round(Tuning.PUSHER_WATTS / 1000) + " kW, " + Voltage.INDUSTRIAL.label() + ")";
			default -> kind();
		};
		return Component.literal(label + ": " + (wanted ? motor().describe() : "idle: its unit is not running it") + heldReadout() + "; "
				+ (level != null && Grounding.isGrounded(level, worldPosition) ? "grounded" : "UNGROUNDED, touching it can shock you"));
	}

	/** What it holds at its nozzles, for a readout. */
	protected String heldReadout() {
		StringBuilder out = new StringBuilder();
		for (var e : held.entrySet()) {
			if (e.getValue() >= 0.5) {
				out.append(", ").append(String.format("%s %.0f %s", e.getKey().label(), e.getValue(), e.getKey().unit()));
			}
		}
		return out.toString();
	}

	// ---- moving parts -------------------------------------------------------------------------------------------------------------
	@Override
	public List<Rotor> rotors() {
		RotorBlock rotor = (RotorBlock) WildcatterBlocks.ROTOR;
		return switch (kind()) {
			case "topping_skid" -> List.of(new Rotor(rotor.part(RotorBlock.Part.INJECTION_PUMP_COUPLING), new Vector3f(0.9F, 0.55F, 1.1F), Direction.Axis.Z, 1.0F),
					new Rotor(rotor.part(RotorBlock.Part.SKID_FAN), new Vector3f(1.5F, 2.75F, 2.6F), Direction.Axis.Y, 0.3F));
			case "crude_charge_pump" -> List.of(new Rotor(rotor.part(RotorBlock.Part.INJECTION_PUMP_COUPLING), new Vector3f(1.0F, 0.7F, 2.1F), Direction.Axis.Z, 1.0F));
			case "overhead_condenser" -> List.of(
					new Rotor(rotor.part(RotorBlock.Part.FIN_FAN), new Vector3f(1.0F, 3.6F, 2.0F), Direction.Axis.Y, 0.14F),
					new Rotor(rotor.part(RotorBlock.Part.FIN_FAN), new Vector3f(3.0F, 3.6F, 2.0F), Direction.Axis.Y, 0.14F),
					new Rotor(rotor.part(RotorBlock.Part.FIN_FAN), new Vector3f(1.0F, 3.6F, 6.0F), Direction.Axis.Y, 0.14F),
					new Rotor(rotor.part(RotorBlock.Part.FIN_FAN), new Vector3f(3.0F, 3.6F, 6.0F), Direction.Axis.Y, 0.14F));
			case "polyethylene_reactor" -> List.of(new Rotor(rotor.part(RotorBlock.Part.INJECTION_PUMP_COUPLING), new Vector3f(2.55F, 0.55F, 1.5F), Direction.Axis.Z, 1.0F));
			case "pelletizer" -> List.of(new Rotor(rotor.part(RotorBlock.Part.GAS_COMPRESSOR_COUPLING), new Vector3f(1.5F, 0.9F, 1.6F), Direction.Axis.Z, 1.0F));
			case "air_cooled_condenser" -> List.of(
					new Rotor(rotor.part(RotorBlock.Part.FIN_FAN), new Vector3f(1.5F, 5.4F, 1.5F), Direction.Axis.Y, 0.14F),
					new Rotor(rotor.part(RotorBlock.Part.FIN_FAN), new Vector3f(4.5F, 5.4F, 1.5F), Direction.Axis.Y, 0.14F),
					new Rotor(rotor.part(RotorBlock.Part.FIN_FAN), new Vector3f(1.5F, 5.4F, 4.5F), Direction.Axis.Y, 0.14F),
					new Rotor(rotor.part(RotorBlock.Part.FIN_FAN), new Vector3f(4.5F, 5.4F, 4.5F), Direction.Axis.Y, 0.14F));
			case "hrsg_feed_pump" -> List.of(new Rotor(rotor.part(RotorBlock.Part.INJECTION_PUMP_COUPLING), new Vector3f(1.0F, 0.7F, 1.7F), Direction.Axis.Z, 1.0F));
			default -> List.of();
		};
	}

	@Override
	public Direction facing() {
		return getBlockState().getValue(BigPartBlock.FACING);
	}

	@Override
	public Spin spin() {
		return spin;
	}

	@Override
	public float displayDivisor() {
		return kind().equals("overhead_condenser") || kind().equals("air_cooled_condenser") ? 2 : 20;   // the fin fans turn slowly enough to show at their own speed
	}

	@Override
	public net.minecraft.sounds.SoundEvent loop() {
		if (!running.on()) {
			return null;
		}
		return kind().endsWith("condenser") ? WildcatterSounds.FAN : kind().equals("storage_compressor") ? WildcatterSounds.STORAGE_COMPRESSOR : WildcatterSounds.MOTOR_HUM;
	}

	@Override
	public float soundPitch() {
		return kind().equals("desalter") ? 0.5F : 0.9F;
	}

	@Override
	public float soundVolume() {
		return running.on() ? 0.7F : 0;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("leadsSwapped", motor().leadsSwapped());
		output.putFloat("rpm", spin.rpm());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		running.load(input);
		motor().setLeadsSwapped(input.getBooleanOr("leadsSwapped", false));
		spin.setRpm(input.getFloatOr("rpm", 0));
	}

	@Override
	public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
		return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
		net.minecraft.nbt.CompoundTag tag = running.tag();
		tag.putFloat("rpm", spin.rpm());
		return tag;
	}
}
