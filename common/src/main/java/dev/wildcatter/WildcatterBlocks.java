package dev.wildcatter;

import static dev.wildcatter.BlockFactory.entity;

import dev.wildcatter.block.BoilerBlockEntity;
import dev.wildcatter.block.PlugAdapterBlockEntity;
import dev.wildcatter.block.ReceptacleBlockEntity;
import dev.wildcatter.energy.PlugType;
import dev.wildcatter.block.InsulatorBlockEntity;
import dev.wildcatter.block.FuseBlockEntity;
import dev.wildcatter.block.BreakerBlockEntity;
import dev.wildcatter.block.CableBlock;
import dev.wildcatter.block.CoolingTowerBlockEntity;
import dev.wildcatter.block.DrillingRigBlockEntity;
import dev.wildcatter.block.GasWellheadBlockEntity;
import dev.wildcatter.block.PumpjackBlockEntity;
import dev.wildcatter.block.LoadBlockEntity;
import dev.wildcatter.block.WireBlockEntity;
import dev.wildcatter.block.FireboxBlockEntity;
import dev.wildcatter.block.PumpBlockEntity;
import dev.wildcatter.block.TransformerBlockEntity;
import dev.wildcatter.block.MultiCableBlock;
import dev.wildcatter.block.MultiCableBlockEntity;
import dev.wildcatter.block.MotorStarterBlockEntity;
import dev.wildcatter.block.MccIncomingBlockEntity;
import dev.wildcatter.block.ThreePhaseHeaterBlockEntity;
import dev.wildcatter.block.SteamTurbineBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import dev.wildcatter.energy.ConductorSize;
import dev.wildcatter.item.ConductorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Every block, its item, and its block entity. The blocks themselves live in one list per system. */
public final class WildcatterBlocks implements FuelCycleBlocks, GridBlocks, NuclearBlocks, OilGasBlocks, PowerPlantBlocks {
	public static final BlockEntityType<BoilerBlockEntity> BOILER_ENTITY = entity(BoilerBlockEntity::new, BOILER);
	public static final BlockEntityType<SteamTurbineBlockEntity> STEAM_TURBINE_ENTITY = entity(SteamTurbineBlockEntity::new, STEAM_TURBINE);
	public static final BlockEntityType<WireBlockEntity> WIRE_ENTITY = entity(WireBlockEntity::new, DIST_WIRE_HOT, DIST_WIRE_NEUTRAL, DIST_PLASTIC_WIRE_HOT, DIST_PLASTIC_WIRE_NEUTRAL, WIRE_HOT, WIRE_NEUTRAL, WOOL_WIRE_HOT,
			WOOL_WIRE_NEUTRAL, MV_WIRE_HOT, MV_WIRE_NEUTRAL, HV_WIRE_HOT, HV_WIRE_NEUTRAL,
			PLASTIC_WIRE_HOT, PLASTIC_WIRE_NEUTRAL, MV_PLASTIC_WIRE_HOT, MV_PLASTIC_WIRE_NEUTRAL, HV_PLASTIC_WIRE_HOT, HV_PLASTIC_WIRE_NEUTRAL,
			INDUSTRIAL_WIRE_HOT, INDUSTRIAL_WIRE_NEUTRAL, INDUSTRIAL_PLASTIC_WIRE_HOT, INDUSTRIAL_PLASTIC_WIRE_NEUTRAL);
	public static final BlockEntityType<MultiCableBlockEntity> MULTI_CABLE_ENTITY = entity(MultiCableBlockEntity::new, CABLE_LV, SINGLE_PHASE_CABLE, CABLE_INDUSTRIAL, CABLE_MV, CABLE_DIST, CABLE_HV, BUSWAY_LV, BUSWAY_INDUSTRIAL, BUS_DUCT_GEN, BRANCH_CABLE, BRANCH_CABLE_INDUSTRIAL);
	public static final BlockEntityType<MotorStarterBlockEntity> MOTOR_STARTER_ENTITY = entity(MotorStarterBlockEntity::new, MOTOR_STARTER, MCC_BUCKET);
	public static final BlockEntityType<MccIncomingBlockEntity> MCC_INCOMING_ENTITY = entity(MccIncomingBlockEntity::new, MCC_INCOMING);
	public static final BlockEntityType<dev.wildcatter.block.MccSectionBlockEntity> MCC_SECTION_ENTITY = entity(dev.wildcatter.block.MccSectionBlockEntity::new, MCC_SECTION);
	public static final BlockEntityType<dev.wildcatter.control.ControlSupplyBlockEntity> CONTROL_SUPPLY_ENTITY = entity(dev.wildcatter.control.ControlSupplyBlockEntity::new, CONTROL_SUPPLY);
	public static final BlockEntityType<dev.wildcatter.control.RemoteIoDropBlockEntity> REMOTE_IO_DROP_ENTITY = entity(dev.wildcatter.control.RemoteIoDropBlockEntity::new, REMOTE_IO_DROP);
	public static final BlockEntityType<dev.wildcatter.control.PlcCabinetBlockEntity> PLC_CABINET_ENTITY = entity(dev.wildcatter.control.PlcCabinetBlockEntity::new, PLC_CABINET);
	public static final BlockEntityType<dev.wildcatter.control.OperatorDeviceBlockEntity> OPERATOR_DEVICE_ENTITY = entity(dev.wildcatter.control.OperatorDeviceBlockEntity::new, PUSHBUTTON, SELECTOR_SWITCH, ESTOP, PULL_CORD, PILOT_LIGHT, STACK_LIGHT, HORN);
	public static final BlockEntityType<dev.wildcatter.block.StarterCabinetBlockEntity> STARTER_CABINET_ENTITY = entity(dev.wildcatter.block.StarterCabinetBlockEntity::new,
			SOFT_STARTER, DRIVE_CABINET, SOFT_STARTER_MV, DRIVE_MV_CONTROL);
	public static final BlockEntityType<dev.wildcatter.block.DcBusBarBlockEntity> DC_BUS_ENTITY = entity(dev.wildcatter.block.DcBusBarBlockEntity::new, DC_BUS_4K, DC_BUS_16K, DC_BUS_180K, DC_BUS_180K_COPPER);
	public static final BlockEntityType<dev.wildcatter.block.DriveSectionBlock.Entity> DRIVE_SECTION_ENTITY = entity(dev.wildcatter.block.DriveSectionBlock.Entity::new,
			DRIVE_MV_TRANSFORMER, DRIVE_MV_CELLS);
	public static final BlockEntityType<dev.wildcatter.block.GensetPartBlockEntity> GENSET_PART_ENTITY = entity(dev.wildcatter.block.GensetPartBlockEntity::new,
			DIESEL_ENGINE_PART, GAS_ENGINE_PART, ALTERNATOR, RADIATOR, FUEL_TANK, EXHAUST_STACK, BASE_FRAME, EXHAUST_SILENCER_LARGE);
	public static final BlockEntityType<dev.wildcatter.block.SteamPlantPartBlockEntity> STEAM_PLANT_PART_ENTITY = entity(dev.wildcatter.block.SteamPlantPartBlockEntity::new,
			BOILER_BURNER, BOILER_DRUM, SUPERHEATER, TURBINE_CASING, CONDENSER, FEED_PUMP);
	public static final BlockEntityType<dev.wildcatter.block.RigSubstructureBlockEntity> RIG_SUBSTRUCTURE_ENTITY = entity(dev.wildcatter.block.RigSubstructureBlockEntity::new, RIG_SUBSTRUCTURE);
	public static final BlockEntityType<dev.wildcatter.block.RigDriveHouseBlockEntity> RIG_DRIVE_HOUSE_ENTITY = entity(dev.wildcatter.block.RigDriveHouseBlockEntity::new, RIG_DRIVE_HOUSE);
	public static final BlockEntityType<dev.wildcatter.block.RigPartBlockEntity> RIG_PART_ENTITY = entity(dev.wildcatter.block.RigPartBlockEntity::new,
			RIG_MAST, RIG_DRAWWORKS, MUD_PUMP, MUD_TANKS);
	public static final BlockEntityType<dev.wildcatter.block.SeparatorBlockEntity> SEPARATOR_ENTITY = entity(dev.wildcatter.block.SeparatorBlockEntity::new, SEPARATOR);
	public static final BlockEntityType<dev.wildcatter.block.StorageTankBlockEntity> STORAGE_TANK_ENTITY = entity(dev.wildcatter.block.StorageTankBlockEntity::new, STOCK_TANK, WATER_TANK, LPG_BULLET);
	public static final BlockEntityType<dev.wildcatter.block.GasCompressorBlockEntity> GAS_COMPRESSOR_ENTITY = entity(dev.wildcatter.block.GasCompressorBlockEntity::new, GAS_COMPRESSOR, REFRIGERATION_COMPRESSOR, CRACKED_GAS_COMPRESSOR);
	public static final BlockEntityType<dev.wildcatter.block.UnitMotorBlockEntity> UNIT_MOTOR_ENTITY = entity(dev.wildcatter.block.UnitMotorBlockEntity::new, TOPPING_SKID, DESALTER, CRUDE_CHARGE_PUMP, OVERHEAD_CONDENSER, AIR_COOLED_CONDENSER, HRSG_FEED_PUMP, MAIN_BLOWER, CRDM_HEAD, PRESSURIZER, CONDENSATE_PUMP, MAIN_FEED_PUMP, RHR_PUMP, PUSHER_MACHINE, FTC_FAN);
	public static final BlockEntityType<dev.wildcatter.block.GasTurbineBlockEntity> GAS_TURBINE_ENTITY = entity(dev.wildcatter.block.GasTurbineBlockEntity::new, GAS_TURBINE, AERO_TURBINE);
	public static final BlockEntityType<dev.wildcatter.block.GeneratorPartBlockEntity> GENERATOR_PART_ENTITY = entity(dev.wildcatter.block.GeneratorPartBlockEntity::new, GT_GENERATOR, ST_GENERATOR, AERO_GENERATOR, TG_GENERATOR_60);
	public static final BlockEntityType<dev.wildcatter.block.GenBreakerBlockEntity> GEN_BREAKER_ENTITY = entity(dev.wildcatter.block.GenBreakerBlockEntity::new, GEN_BREAKER, GEN_BREAKER_3000);
	public static final BlockEntityType<dev.wildcatter.block.HrsgBlockEntity> HRSG_ENTITY = entity(dev.wildcatter.block.HrsgBlockEntity::new, HRSG);
	public static final BlockEntityType<dev.wildcatter.block.SteamCycleBlockEntity> STEAM_CYCLE_ENTITY = entity(dev.wildcatter.block.SteamCycleBlockEntity::new, STEAM_TURBINE_5);
	public static final BlockEntityType<dev.wildcatter.block.LoadBankBlockEntity> LOAD_BANK_ENTITY = entity(dev.wildcatter.block.LoadBankBlockEntity::new, LOAD_BANK);
	public static final BlockEntityType<dev.wildcatter.block.TurbinePassiveBlockEntity> TURBINE_PASSIVE_ENTITY = entity(dev.wildcatter.block.TurbinePassiveBlockEntity::new, GT_INLET_HOUSE, GT_EXHAUST_STACK, AERO_INLET_HOUSE, AERO_EXHAUST_STACK);
	public static final BlockEntityType<dev.wildcatter.block.FiredHeaterBlockEntity> FIRED_HEATER_ENTITY = entity(dev.wildcatter.block.FiredHeaterBlockEntity::new, TOPPING_HEATER, CRUDE_HEATER);
	public static final BlockEntityType<dev.wildcatter.block.StripperBlockEntity> STRIPPER_ENTITY = entity(dev.wildcatter.block.StripperBlockEntity::new, SIDE_STRIPPERS);
	public static final BlockEntityType<dev.wildcatter.block.ToppingColumnBlockEntity> TOPPING_COLUMN_ENTITY = entity(dev.wildcatter.block.ToppingColumnBlockEntity::new, TOPPING_COLUMN);
	public static final BlockEntityType<dev.wildcatter.block.CrudeColumnBlockEntity> CRUDE_COLUMN_ENTITY = entity(dev.wildcatter.block.CrudeColumnBlockEntity::new, ATMOSPHERIC_COLUMN);
	public static final BlockEntityType<dev.wildcatter.block.CrackingFurnaceBlockEntity> CRACKING_FURNACE_ENTITY = entity(dev.wildcatter.block.CrackingFurnaceBlockEntity::new, CRACKING_FURNACE);
	public static final BlockEntityType<dev.wildcatter.block.QuenchTowerBlockEntity> QUENCH_TOWER_ENTITY = entity(dev.wildcatter.block.QuenchTowerBlockEntity::new, QUENCH_TOWER);
	public static final BlockEntityType<dev.wildcatter.block.ColdBoxBlockEntity> COLD_BOX_ENTITY = entity(dev.wildcatter.block.ColdBoxBlockEntity::new, COLD_BOX);
	public static final BlockEntityType<dev.wildcatter.block.PolyethyleneReactorBlockEntity> PE_REACTOR_ENTITY = entity(dev.wildcatter.block.PolyethyleneReactorBlockEntity::new, POLYETHYLENE_REACTOR);
	public static final BlockEntityType<dev.wildcatter.block.PelletizerBlockEntity> PELLETIZER_ENTITY = entity(dev.wildcatter.block.PelletizerBlockEntity::new, PELLETIZER);
	public static final BlockEntityType<dev.wildcatter.block.SulfurMelterBlockEntity> SULFUR_MELTER_ENTITY = entity(dev.wildcatter.block.SulfurMelterBlockEntity::new, SULFUR_MELTER);
	public static final BlockEntityType<dev.wildcatter.block.PassivePartBlockEntity> ACID_PASSIVE_ENTITY = entity(dev.wildcatter.block.PassivePartBlockEntity::new, DRYING_TOWER, INTERPASS_ABSORBER);
	public static final BlockEntityType<dev.wildcatter.block.SulfurFurnaceBlockEntity> SULFUR_FURNACE_ENTITY = entity(dev.wildcatter.block.SulfurFurnaceBlockEntity::new, SULFUR_FURNACE);
	public static final BlockEntityType<dev.wildcatter.block.WasteHeatBoilerBlockEntity> WASTE_HEAT_BOILER_ENTITY = entity(dev.wildcatter.block.WasteHeatBoilerBlockEntity::new, WASTE_HEAT_BOILER);
	public static final BlockEntityType<dev.wildcatter.block.ConverterBlockEntity> CONVERTER_ENTITY = entity(dev.wildcatter.block.ConverterBlockEntity::new, CONVERTER);
	public static final BlockEntityType<dev.wildcatter.block.FinalAbsorberBlockEntity> FINAL_ABSORBER_ENTITY = entity(dev.wildcatter.block.FinalAbsorberBlockEntity::new, FINAL_ABSORBER);
	public static final BlockEntityType<dev.wildcatter.block.MudMillBlockEntity> MUD_MILL_ENTITY = entity(dev.wildcatter.block.MudMillBlockEntity::new, BARITE_MILL, BENTONITE_DRYER);
	public static final BlockEntityType<dev.wildcatter.block.MudHopperBlockEntity> MUD_HOPPER_ENTITY = entity(dev.wildcatter.block.MudHopperBlockEntity::new, MUD_HOPPER);
	public static final BlockEntityType<dev.wildcatter.block.BopStackBlockEntity> BOP_STACK_ENTITY = entity(dev.wildcatter.block.BopStackBlockEntity::new, BOP_STACK);
	public static final BlockEntityType<dev.wildcatter.block.BopAccumulatorBlockEntity> BOP_ACCUMULATOR_ENTITY = entity(dev.wildcatter.block.BopAccumulatorBlockEntity::new, BOP_ACCUMULATOR);
	// Phase 23 (docs/multiblocks/oilfield-follow-ons.md)
	public static final BlockEntityType<dev.wildcatter.block.CalciumChlorideUnitBlockEntity> CALCIUM_CHLORIDE_UNIT_ENTITY = entity(dev.wildcatter.block.CalciumChlorideUnitBlockEntity::new, CALCIUM_CHLORIDE_UNIT);
	public static final BlockEntityType<dev.wildcatter.block.ChokeManifoldBlockEntity> CHOKE_MANIFOLD_ENTITY = entity(dev.wildcatter.block.ChokeManifoldBlockEntity::new, CHOKE_MANIFOLD);
	public static final BlockEntityType<dev.wildcatter.block.ChokePanelBlockEntity> REMOTE_CHOKE_PANEL_ENTITY = entity(dev.wildcatter.block.ChokePanelBlockEntity::new, REMOTE_CHOKE_PANEL);
	public static final BlockEntityType<dev.wildcatter.block.MudGasSeparatorBlockEntity> MUD_GAS_SEPARATOR_ENTITY = entity(dev.wildcatter.block.MudGasSeparatorBlockEntity::new, MUD_GAS_SEPARATOR);
	public static final BlockEntityType<dev.wildcatter.block.StorageCompressorBlockEntity> STORAGE_COMPRESSOR_ENTITY = entity(dev.wildcatter.block.StorageCompressorBlockEntity::new, STORAGE_COMPRESSOR);
	public static final BlockEntityType<dev.wildcatter.block.GlycolDehydratorBlockEntity> GLYCOL_DEHYDRATOR_ENTITY = entity(dev.wildcatter.block.GlycolDehydratorBlockEntity::new, GLYCOL_DEHYDRATOR);
	public static final BlockEntityType<dev.wildcatter.block.StorageWellheadBlockEntity> STORAGE_WELLHEAD_ENTITY = entity(dev.wildcatter.block.StorageWellheadBlockEntity::new, STORAGE_WELLHEAD);
	public static final BlockEntityType<dev.wildcatter.block.FraschWaterHeaterBlockEntity> FRASCH_WATER_HEATER_ENTITY = entity(dev.wildcatter.block.FraschWaterHeaterBlockEntity::new, FRASCH_WATER_HEATER);
	public static final BlockEntityType<dev.wildcatter.block.LiftAirCompressorBlockEntity> LIFT_AIR_COMPRESSOR_ENTITY = entity(dev.wildcatter.block.LiftAirCompressorBlockEntity::new, LIFT_AIR_COMPRESSOR);
	public static final BlockEntityType<dev.wildcatter.block.SulfurVatBlockEntity> SULFUR_VAT_ENTITY = entity(dev.wildcatter.block.SulfurVatBlockEntity::new, SULFUR_VAT);
	public static final BlockEntityType<dev.wildcatter.block.FraschWellheadBlockEntity> FRASCH_WELLHEAD_ENTITY = entity(dev.wildcatter.block.FraschWellheadBlockEntity::new, FRASCH_WELLHEAD);
	public static final BlockEntityType<dev.wildcatter.block.MeterBuildingBlockEntity> METER_BUILDING_ENTITY = entity(dev.wildcatter.block.MeterBuildingBlockEntity::new, METER_BUILDING);
	public static final BlockEntityType<dev.wildcatter.block.SalesGasUnitBlockEntity> SALES_GAS_UNIT_ENTITY = entity(dev.wildcatter.block.SalesGasUnitBlockEntity::new, FILTER_SEPARATOR, ULTRASONIC_METER_RUN, REGULATOR_SKID, PIPELINE_TAP);
	public static final BlockEntityType<dev.wildcatter.block.AcidSuperheaterBlockEntity> ACID_SUPERHEATER_ENTITY = entity(dev.wildcatter.block.AcidSuperheaterBlockEntity::new, ACID_SUPERHEATER);
	public static final BlockEntityType<dev.wildcatter.block.JawCrusherBlockEntity> JAW_CRUSHER_ENTITY = entity(dev.wildcatter.block.JawCrusherBlockEntity::new, JAW_CRUSHER);
	public static final BlockEntityType<dev.wildcatter.block.SagMillBlockEntity> SAG_MILL_ENTITY = entity(dev.wildcatter.block.SagMillBlockEntity::new, SAG_MILL);
	public static final BlockEntityType<dev.wildcatter.block.LeachTankBlockEntity> LEACH_TANK_ENTITY = entity(dev.wildcatter.block.LeachTankBlockEntity::new, LEACH_TANK);
	public static final BlockEntityType<dev.wildcatter.block.CcdThickenerBlockEntity> CCD_THICKENER_ENTITY = entity(dev.wildcatter.block.CcdThickenerBlockEntity::new, CCD_THICKENER);
	public static final BlockEntityType<dev.wildcatter.block.SxCircuitBlockEntity> SX_CIRCUIT_ENTITY = entity(dev.wildcatter.block.SxCircuitBlockEntity::new, SX_CIRCUIT);
	public static final BlockEntityType<dev.wildcatter.block.PrecipitationTankBlockEntity> PRECIPITATION_TANK_ENTITY = entity(dev.wildcatter.block.PrecipitationTankBlockEntity::new, PRECIPITATION_TANK);
	public static final BlockEntityType<dev.wildcatter.block.YellowcakeDryerBlockEntity> YELLOWCAKE_DRYER_ENTITY = entity(dev.wildcatter.block.YellowcakeDryerBlockEntity::new, YELLOWCAKE_DRYER);
	public static final BlockEntityType<dev.wildcatter.block.DrumFillerBlockEntity> DRUM_FILLER_ENTITY = entity(dev.wildcatter.block.DrumFillerBlockEntity::new, DRUM_FILLER);
	public static final BlockEntityType<dev.wildcatter.block.UraniumCalcinerBlockEntity> URANIUM_CALCINER_ENTITY = entity(dev.wildcatter.block.UraniumCalcinerBlockEntity::new, URANIUM_CALCINER);
	public static final BlockEntityType<dev.wildcatter.block.HeaderHouseBlockEntity> HEADER_HOUSE_ENTITY = entity(dev.wildcatter.block.HeaderHouseBlockEntity::new, HEADER_HOUSE);
	public static final BlockEntityType<dev.wildcatter.block.OxygenGeneratorBlockEntity> OXYGEN_GENERATOR_ENTITY = entity(dev.wildcatter.block.OxygenGeneratorBlockEntity::new, OXYGEN_GENERATOR);
	public static final BlockEntityType<dev.wildcatter.block.IxColumnsBlockEntity> IX_COLUMNS_ENTITY = entity(dev.wildcatter.block.IxColumnsBlockEntity::new, IX_COLUMNS);
	public static final BlockEntityType<dev.wildcatter.block.Co2LiquefierBlockEntity> CO2_LIQUEFIER_ENTITY = entity(dev.wildcatter.block.Co2LiquefierBlockEntity::new, CO2_LIQUEFIER);
	public static final BlockEntityType<dev.wildcatter.block.Co2StorageTankBlockEntity> CO2_STORAGE_TANK_ENTITY = entity(dev.wildcatter.block.Co2StorageTankBlockEntity::new, CO2_STORAGE_TANK);
	public static final BlockEntityType<dev.wildcatter.block.RoUnitBlockEntity> RO_UNIT_ENTITY = entity(dev.wildcatter.block.RoUnitBlockEntity::new, RO_UNIT);
	public static final BlockEntityType<dev.wildcatter.block.MonitorWellheadBlockEntity> MONITOR_WELLHEAD_ENTITY = entity(dev.wildcatter.block.MonitorWellheadBlockEntity::new, MONITOR_WELLHEAD);
	public static final BlockEntityType<dev.wildcatter.block.ResinTrailerBlockEntity> RESIN_TRAILER_ENTITY = entity(dev.wildcatter.block.ResinTrailerBlockEntity::new, RESIN_TRAILER);
	public static final BlockEntityType<dev.wildcatter.block.IsrWellheadBlockEntity> ISR_WELLHEAD_ENTITY = entity(dev.wildcatter.block.IsrWellheadBlockEntity::new, ISR_WELLHEAD);
	public static final BlockEntityType<dev.wildcatter.block.ReductionReactorBlockEntity> REDUCTION_REACTOR_ENTITY = entity(dev.wildcatter.block.ReductionReactorBlockEntity::new, REDUCTION_REACTOR, REDUCTION_REACTOR_LARGE);
	public static final BlockEntityType<dev.wildcatter.block.ConversionStageBlockEntity> CONVERSION_STAGE_ENTITY = entity((pos, state) -> new dev.wildcatter.block.ConversionStageBlockEntity(WildcatterBlocks.CONVERSION_STAGE_ENTITY, pos, state), HYDROFLUORINATOR, FLUORINATOR, HYDROFLUORINATOR_LARGE, FLUORINATOR_LARGE);
	public static final BlockEntityType<dev.wildcatter.block.Uf6StageBlockEntity> UF6_STAGE_ENTITY = entity((pos, state) -> new dev.wildcatter.block.Uf6StageBlockEntity(WildcatterBlocks.UF6_STAGE_ENTITY, pos, state), COLD_TRAPS, DISTILLATION_COLUMNS, COLD_TRAPS_LARGE, DISTILLATION_COLUMNS_LARGE);
	public static final BlockEntityType<dev.wildcatter.block.CylinderFillerBlockEntity> CYLINDER_FILLER_ENTITY = entity(dev.wildcatter.block.CylinderFillerBlockEntity::new, CYLINDER_FILLER);
	public static final BlockEntityType<dev.wildcatter.block.SteamReformerBlockEntity> STEAM_REFORMER_ENTITY = entity(dev.wildcatter.block.SteamReformerBlockEntity::new, STEAM_REFORMER);
	public static final BlockEntityType<dev.wildcatter.block.HfKilnBlockEntity> HF_KILN_ENTITY = entity(dev.wildcatter.block.HfKilnBlockEntity::new, HF_KILN);
	public static final BlockEntityType<dev.wildcatter.block.HfColumnBlockEntity> HF_COLUMN_ENTITY = entity(dev.wildcatter.block.HfColumnBlockEntity::new, HF_COLUMN);
	public static final BlockEntityType<dev.wildcatter.block.RectifierBlockEntity> RECTIFIER_ENTITY = entity(dev.wildcatter.block.RectifierBlockEntity::new, RECTIFIER);
	public static final BlockEntityType<dev.wildcatter.block.FluorineCellHouseBlockEntity> FLUORINE_CELL_HOUSE_ENTITY = entity(dev.wildcatter.block.FluorineCellHouseBlockEntity::new, FLUORINE_CELL_HOUSE);
	public static final BlockEntityType<dev.wildcatter.block.CathodeGasScrubberBlockEntity> CATHODE_GAS_SCRUBBER_ENTITY = entity(dev.wildcatter.block.CathodeGasScrubberBlockEntity::new, CATHODE_GAS_SCRUBBER);
	public static final BlockEntityType<dev.wildcatter.block.KohScrubberBlockEntity> KOH_SCRUBBER_ENTITY = entity(dev.wildcatter.block.KohScrubberBlockEntity::new, KOH_SCRUBBER);
	public static final BlockEntityType<dev.wildcatter.block.CentrifugeBlockEntity> CENTRIFUGE_ENTITY = entity(dev.wildcatter.block.CentrifugeBlockEntity::new, CENTRIFUGE);
	public static final BlockEntityType<dev.wildcatter.block.FrequencyConverterBlockEntity> FREQUENCY_CONVERTER_ENTITY = entity(dev.wildcatter.block.FrequencyConverterBlockEntity::new, FREQUENCY_CONVERTER);
	public static final BlockEntityType<dev.wildcatter.block.FeedStationBlockEntity> FEED_STATION_ENTITY = entity(dev.wildcatter.block.FeedStationBlockEntity::new, FEED_STATION);
	public static final BlockEntityType<dev.wildcatter.block.TakeoffBlockEntity> TAKEOFF_ENTITY = entity(dev.wildcatter.block.TakeoffBlockEntity::new, PRODUCT_TAKEOFF, TAILS_TAKEOFF);
	public static final BlockEntityType<dev.wildcatter.block.CascadeCoolingSkidBlockEntity> CASCADE_COOLING_SKID_ENTITY = entity(dev.wildcatter.block.CascadeCoolingSkidBlockEntity::new, CASCADE_COOLING_SKID);
	public static final BlockEntityType<dev.wildcatter.block.CrashedCentrifugeBlockEntity> CRASHED_CENTRIFUGE_ENTITY = entity(dev.wildcatter.block.CrashedCentrifugeBlockEntity::new, CRASHED_CENTRIFUGE);
	public static final BlockEntityType<dev.wildcatter.block.SamplingAutoclaveBlockEntity> SAMPLING_AUTOCLAVE_ENTITY = entity(dev.wildcatter.block.SamplingAutoclaveBlockEntity::new, SAMPLING_AUTOCLAVE);
	public static final BlockEntityType<dev.wildcatter.block.ZrLineBlockEntity> ZR_LINE_ENTITY = entity(dev.wildcatter.block.ZrLineBlockEntity::new, MINERAL_SEPARATOR, HAFNIUM_COLUMN, VACUUM_DISTILLATION, VAR_FURNACE, EXTRUSION_PRESS, VACUUM_ANNEAL_FURNACE);
	public static final BlockEntityType<dev.wildcatter.block.ChlorinatorBlockEntity> CHLORINATOR_ENTITY = entity(dev.wildcatter.block.ChlorinatorBlockEntity::new, CHLORINATOR);
	public static final BlockEntityType<dev.wildcatter.block.KrollReactorBlockEntity> KROLL_REACTOR_ENTITY = entity(dev.wildcatter.block.KrollReactorBlockEntity::new, KROLL_REACTOR);
	public static final BlockEntityType<dev.wildcatter.block.PilgerMillBlockEntity> PILGER_MILL_ENTITY = entity(dev.wildcatter.block.PilgerMillBlockEntity::new, PILGER_MILL);
	public static final BlockEntityType<dev.wildcatter.block.MagnesiumCellBlockEntity> MAGNESIUM_CELL_ENTITY = entity(dev.wildcatter.block.MagnesiumCellBlockEntity::new, MAGNESIUM_CELL);
	public static final BlockEntityType<dev.wildcatter.block.MagnesiaChlorinatorBlockEntity> MAGNESIA_CHLORINATOR_ENTITY = entity(dev.wildcatter.block.MagnesiaChlorinatorBlockEntity::new, MAGNESIA_CHLORINATOR);
	public static final BlockEntityType<dev.wildcatter.block.ChlorAlkaliCellBlockEntity> CHLOR_ALKALI_CELL_ENTITY = entity(dev.wildcatter.block.ChlorAlkaliCellBlockEntity::new, CHLOR_ALKALI_CELL);
	public static final BlockEntityType<dev.wildcatter.block.FumedSilicaBurnerBlockEntity> FUMED_SILICA_BURNER_ENTITY = entity(dev.wildcatter.block.FumedSilicaBurnerBlockEntity::new, FUMED_SILICA_BURNER);
	public static final BlockEntityType<dev.wildcatter.block.PidgeonFurnaceBlockEntity> PIDGEON_FURNACE_ENTITY = entity(dev.wildcatter.block.PidgeonFurnaceBlockEntity::new, PIDGEON_FURNACE);
	public static final BlockEntityType<dev.wildcatter.block.ChromateKilnBlockEntity> CHROMATE_KILN_ENTITY = entity(dev.wildcatter.block.ChromateKilnBlockEntity::new, CHROMATE_KILN);
	public static final BlockEntityType<dev.wildcatter.block.BayerStageBlockEntity> BAYER_STAGE_ENTITY = entity(dev.wildcatter.block.BayerStageBlockEntity::new, BALL_MILL, DIGESTER, FLASH_TANKS, SETTLER, MUD_WASHER, POLISHING_FILTER, PRECIPITATOR, EVAPORATOR, PACKAGE_BOILER);
	public static final BlockEntityType<dev.wildcatter.block.ResidueFilterPressBlockEntity> RESIDUE_FILTER_PRESS_ENTITY = entity(dev.wildcatter.block.ResidueFilterPressBlockEntity::new, RESIDUE_FILTER_PRESS);
	public static final BlockEntityType<dev.wildcatter.block.HydrateFilterBlockEntity> HYDRATE_FILTER_ENTITY = entity(dev.wildcatter.block.HydrateFilterBlockEntity::new, HYDRATE_FILTER);
	public static final BlockEntityType<dev.wildcatter.block.CalcinerBlockEntity> CALCINER_ENTITY = entity(dev.wildcatter.block.CalcinerBlockEntity::new, CALCINER);
	public static final BlockEntityType<dev.wildcatter.block.CausticizerBlockEntity> CAUSTICIZER_ENTITY = entity(dev.wildcatter.block.CausticizerBlockEntity::new, CAUSTICIZER);
	public static final BlockEntityType<dev.wildcatter.block.LimeKilnBlockEntity> LIME_KILN_ENTITY = entity(dev.wildcatter.block.LimeKilnBlockEntity::new, LIME_KILN);
	public static final BlockEntityType<dev.wildcatter.block.Alf3ReactorBlockEntity> ALF3_REACTOR_ENTITY = entity(dev.wildcatter.block.Alf3ReactorBlockEntity::new, ALF3_REACTOR);
	public static final BlockEntityType<dev.wildcatter.block.BaggingStationBlockEntity> BAGGING_STATION_ENTITY = entity(dev.wildcatter.block.BaggingStationBlockEntity::new, BAGGING_STATION);
	public static final BlockEntityType<dev.wildcatter.block.ChlorineFillerBlockEntity> CHLORINE_FILLER_ENTITY = entity(dev.wildcatter.block.ChlorineFillerBlockEntity::new, CHLORINE_FILLER);
	public static final BlockEntityType<dev.wildcatter.block.CokerFractionatorBlockEntity> COKER_FRACTIONATOR_ENTITY = entity(dev.wildcatter.block.CokerFractionatorBlockEntity::new, COKER_FRACTIONATOR);
	public static final BlockEntityType<dev.wildcatter.block.CokerHeaterBlockEntity> COKER_HEATER_ENTITY = entity(dev.wildcatter.block.CokerHeaterBlockEntity::new, COKER_HEATER);
	public static final BlockEntityType<dev.wildcatter.block.CokeDrumBlockEntity> COKE_DRUM_ENTITY = entity(dev.wildcatter.block.CokeDrumBlockEntity::new, COKE_DRUM);
	public static final BlockEntityType<dev.wildcatter.block.CokePitBlockEntity> COKE_PIT_ENTITY = entity(dev.wildcatter.block.CokePitBlockEntity::new, COKE_PIT);
	public static final BlockEntityType<dev.wildcatter.block.CokeKilnBlockEntity> COKE_KILN_ENTITY = entity(dev.wildcatter.block.CokeKilnBlockEntity::new, COKE_KILN);
	public static final BlockEntityType<dev.wildcatter.block.CokeCoolerBlockEntity> COKE_COOLER_ENTITY = entity(dev.wildcatter.block.CokeCoolerBlockEntity::new, COKE_COOLER);
	public static final BlockEntityType<dev.wildcatter.block.CoalTowerBlockEntity> COAL_TOWER_ENTITY = entity(dev.wildcatter.block.CoalTowerBlockEntity::new, COAL_TOWER);
	public static final BlockEntityType<dev.wildcatter.block.CokeOvenBatteryBlockEntity> COKE_OVEN_BATTERY_ENTITY = entity(dev.wildcatter.block.CokeOvenBatteryBlockEntity::new, COKE_OVEN_BATTERY);
	public static final BlockEntityType<dev.wildcatter.block.CokeQuenchTowerBlockEntity> COKE_QUENCH_TOWER_ENTITY = entity(dev.wildcatter.block.CokeQuenchTowerBlockEntity::new, COKE_QUENCH_TOWER);
	public static final BlockEntityType<dev.wildcatter.block.ByproductPlantBlockEntity> BYPRODUCT_PLANT_ENTITY = entity(dev.wildcatter.block.ByproductPlantBlockEntity::new, BYPRODUCT_PLANT);
	public static final BlockEntityType<dev.wildcatter.block.NitrogenGeneratorBlockEntity> NITROGEN_GENERATOR_ENTITY = entity(dev.wildcatter.block.NitrogenGeneratorBlockEntity::new, NITROGEN_GENERATOR);
	public static final BlockEntityType<dev.wildcatter.block.SyngasCompressorBlockEntity> SYNGAS_COMPRESSOR_ENTITY = entity(dev.wildcatter.block.SyngasCompressorBlockEntity::new, SYNGAS_COMPRESSOR);
	public static final BlockEntityType<dev.wildcatter.block.AmmoniaConverterBlockEntity> AMMONIA_CONVERTER_ENTITY = entity(dev.wildcatter.block.AmmoniaConverterBlockEntity::new, AMMONIA_CONVERTER);
	public static final BlockEntityType<dev.wildcatter.block.NitricAcidUnitBlockEntity> NITRIC_ACID_UNIT_ENTITY = entity(dev.wildcatter.block.NitricAcidUnitBlockEntity::new, NITRIC_ACID_UNIT);
	public static final BlockEntityType<dev.wildcatter.block.AnNeutraliserBlockEntity> AN_NEUTRALISER_ENTITY = entity(dev.wildcatter.block.AnNeutraliserBlockEntity::new, AN_NEUTRALISER);
	public static final BlockEntityType<dev.wildcatter.block.EmulsionBlenderBlockEntity> EMULSION_BLENDER_ENTITY = entity(dev.wildcatter.block.EmulsionBlenderBlockEntity::new, EMULSION_BLENDER);
	public static final BlockEntityType<dev.wildcatter.block.FurnaceTransformerBlockEntity> FURNACE_TRANSFORMER_ENTITY = entity(dev.wildcatter.block.FurnaceTransformerBlockEntity::new, FURNACE_TRANSFORMER);
	public static final BlockEntityType<dev.wildcatter.block.SubmergedArcFurnaceBlockEntity> SUBMERGED_ARC_FURNACE_ENTITY = entity(dev.wildcatter.block.SubmergedArcFurnaceBlockEntity::new, SUBMERGED_ARC_FURNACE);
	public static final BlockEntityType<dev.wildcatter.block.CapacitorBankBlockEntity> CAPACITOR_BANK_ENTITY = entity(dev.wildcatter.block.CapacitorBankBlockEntity::new, CAPACITOR_BANK);
	public static final BlockEntityType<dev.wildcatter.block.MolyRoasterBlockEntity> MOLY_ROASTER_ENTITY = entity(dev.wildcatter.block.MolyRoasterBlockEntity::new, MOLY_ROASTER);
	public static final BlockEntityType<dev.wildcatter.block.AluminothermicVesselBlockEntity> ALUMINOTHERMIC_VESSEL_ENTITY = entity(dev.wildcatter.block.AluminothermicVesselBlockEntity::new, ALUMINOTHERMIC_VESSEL);
	public static final BlockEntityType<dev.wildcatter.block.PhosphateMillBlockEntity> PHOSPHATE_MILL_ENTITY = entity(dev.wildcatter.block.PhosphateMillBlockEntity::new, PHOSPHATE_MILL);
	public static final BlockEntityType<dev.wildcatter.block.PhosphoricReactorBlockEntity> PHOSPHORIC_REACTOR_ENTITY = entity(dev.wildcatter.block.PhosphoricReactorBlockEntity::new, PHOSPHORIC_REACTOR);
	public static final BlockEntityType<dev.wildcatter.block.PanFilterBlockEntity> TILTING_PAN_FILTER_ENTITY = entity(dev.wildcatter.block.PanFilterBlockEntity::new, TILTING_PAN_FILTER);
	public static final BlockEntityType<dev.wildcatter.block.AcidEvaporatorBlockEntity> ACID_EVAPORATOR_ENTITY = entity(dev.wildcatter.block.AcidEvaporatorBlockEntity::new, ACID_EVAPORATOR);
	public static final BlockEntityType<dev.wildcatter.block.GranulationPlantBlockEntity> GRANULATION_PLANT_ENTITY = entity(dev.wildcatter.block.GranulationPlantBlockEntity::new, GRANULATION_PLANT);
	public static final BlockEntityType<dev.wildcatter.block.PotashDissolverBlockEntity> POTASH_DISSOLVER_ENTITY = entity(dev.wildcatter.block.PotashDissolverBlockEntity::new, POTASH_DISSOLVER);
	public static final BlockEntityType<dev.wildcatter.block.VacuumCrystallizerBlockEntity> VACUUM_CRYSTALLIZER_ENTITY = entity(dev.wildcatter.block.VacuumCrystallizerBlockEntity::new, VACUUM_CRYSTALLIZER);
	public static final BlockEntityType<dev.wildcatter.block.BrineSaturatorBlockEntity> BRINE_SATURATOR_ENTITY = entity(dev.wildcatter.block.BrineSaturatorBlockEntity::new, BRINE_SATURATOR);
	public static final BlockEntityType<dev.wildcatter.block.BrineTreatmentBlockEntity> BRINE_TREATMENT_ENTITY = entity(dev.wildcatter.block.BrineTreatmentBlockEntity::new, BRINE_TREATMENT);
	public static final BlockEntityType<dev.wildcatter.block.MembraneCellRoomBlockEntity> MEMBRANE_CELL_ROOM_ENTITY = entity(dev.wildcatter.block.MembraneCellRoomBlockEntity::new, MEMBRANE_CELL_ROOM);
	public static final BlockEntityType<dev.wildcatter.block.ChlorineTrainBlockEntity> CHLORINE_TRAIN_ENTITY = entity(dev.wildcatter.block.ChlorineTrainBlockEntity::new, CHLORINE_TRAIN);
	public static final BlockEntityType<dev.wildcatter.block.CausticEvaporatorBlockEntity> CAUSTIC_EVAPORATOR_ENTITY = entity(dev.wildcatter.block.CausticEvaporatorBlockEntity::new, CAUSTIC_EVAPORATOR);
	public static final BlockEntityType<dev.wildcatter.block.HclSynthesisBlockEntity> HCL_SYNTHESIS_UNIT_ENTITY = entity(dev.wildcatter.block.HclSynthesisBlockEntity::new, HCL_SYNTHESIS_UNIT);
	public static final BlockEntityType<dev.wildcatter.block.RectifierMvBlockEntity> RECTIFIER_MV_ENTITY = entity(dev.wildcatter.block.RectifierMvBlockEntity::new, RECTIFIER_MV);
	public static final BlockEntityType<dev.wildcatter.block.BrineWellheadBlockEntity> BRINE_WELLHEAD_ENTITY = entity(dev.wildcatter.block.BrineWellheadBlockEntity::new, BRINE_WELLHEAD);
	public static final BlockEntityType<dev.wildcatter.block.TiChlorinatorBlockEntity> TI_CHLORINATOR_ENTITY = entity(dev.wildcatter.block.TiChlorinatorBlockEntity::new, TI_CHLORINATOR);
	public static final BlockEntityType<dev.wildcatter.block.TiCl4PurificationBlockEntity> TICL4_PURIFICATION_ENTITY = entity(dev.wildcatter.block.TiCl4PurificationBlockEntity::new, TICL4_PURIFICATION);
	public static final BlockEntityType<dev.wildcatter.block.TiCl4OxidiserBlockEntity> TICL4_OXIDISER_ENTITY = entity(dev.wildcatter.block.TiCl4OxidiserBlockEntity::new, TICL4_OXIDISER);
	public static final BlockEntityType<dev.wildcatter.block.VpsaOxygenBlockEntity> VPSA_OXYGEN_ENTITY = entity(dev.wildcatter.block.VpsaOxygenBlockEntity::new, VPSA_OXYGEN);
	public static final BlockEntityType<dev.wildcatter.block.PigmentFinishingBlockEntity> PIGMENT_FINISHING_ENTITY = entity(dev.wildcatter.block.PigmentFinishingBlockEntity::new, PIGMENT_FINISHING);
	public static final BlockEntityType<dev.wildcatter.block.DecrepitationKilnBlockEntity> DECREPITATION_KILN_ENTITY = entity(dev.wildcatter.block.DecrepitationKilnBlockEntity::new, DECREPITATION_KILN);
	public static final BlockEntityType<dev.wildcatter.block.AcidRoastKilnBlockEntity> ACID_ROAST_KILN_ENTITY = entity(dev.wildcatter.block.AcidRoastKilnBlockEntity::new, ACID_ROAST_KILN);
	public static final BlockEntityType<dev.wildcatter.block.LithiumLeachBlockEntity> LITHIUM_LEACH_ENTITY = entity(dev.wildcatter.block.LithiumLeachBlockEntity::new, LITHIUM_LEACH);
	public static final BlockEntityType<dev.wildcatter.block.LiohCrystallizerBlockEntity> LIOH_CRYSTALLIZER_ENTITY = entity(dev.wildcatter.block.LiohCrystallizerBlockEntity::new, LIOH_CRYSTALLIZER);
	public static final BlockEntityType<dev.wildcatter.block.LithiumCarbonatorBlockEntity> LITHIUM_CARBONATOR_ENTITY = entity(dev.wildcatter.block.LithiumCarbonatorBlockEntity::new, LITHIUM_CARBONATOR);
	public static final BlockEntityType<dev.wildcatter.block.GraphiteLineBlockEntity> GRAPHITE_LINE_ENTITY = entity(dev.wildcatter.block.GraphiteLineBlockEntity::new, GRAPHITE_LINE);
	public static final BlockEntityType<dev.wildcatter.block.GraphiteFurnaceBlockEntity> GRAPHITE_FURNACE_ENTITY = entity(dev.wildcatter.block.GraphiteFurnaceBlockEntity::new, GRAPHITE_FURNACE);
	public static final BlockEntityType<dev.wildcatter.block.LfpKilnBlockEntity> LFP_KILN_ENTITY = entity(dev.wildcatter.block.LfpKilnBlockEntity::new, LFP_KILN);
	public static final BlockEntityType<dev.wildcatter.block.CellLineBlockEntity> CELL_LINE_ENTITY = entity(dev.wildcatter.block.CellLineBlockEntity::new, CELL_LINE);
	public static final BlockEntityType<dev.wildcatter.block.BessContainerBlockEntity> BESS_CONTAINER_ENTITY = entity(dev.wildcatter.block.BessContainerBlockEntity::new, BESS_CONTAINER);
	public static final BlockEntityType<dev.wildcatter.block.BessPcsBlockEntity> BESS_PCS_ENTITY = entity(dev.wildcatter.block.BessPcsBlockEntity::new, BESS_PCS);
	public static final BlockEntityType<dev.wildcatter.block.BessPlantControllerBlockEntity> BESS_PLANT_CONTROLLER_ENTITY = entity(dev.wildcatter.block.BessPlantControllerBlockEntity::new, BESS_PLANT_CONTROLLER);
	public static final BlockEntityType<dev.wildcatter.block.BessCabinetBlockEntity> BESS_CABINET_ENTITY = entity(dev.wildcatter.block.BessCabinetBlockEntity::new, BESS_CABINET);
	public static final BlockEntityType<dev.wildcatter.block.PotashDryerBlockEntity> POTASH_DRYER_ENTITY = entity(dev.wildcatter.block.PotashDryerBlockEntity::new, POTASH_DRYER);
	public static final BlockEntityType<dev.wildcatter.block.AcidPretreatmentBlockEntity> ACID_PRETREATMENT_ENTITY = entity(dev.wildcatter.block.AcidPretreatmentBlockEntity::new, ACID_PRETREATMENT);
	public static final BlockEntityType<dev.wildcatter.block.DepaTopoCircuitBlockEntity> DEPA_TOPO_CIRCUIT_ENTITY = entity(dev.wildcatter.block.DepaTopoCircuitBlockEntity::new, DEPA_TOPO_CIRCUIT);
	public static final BlockEntityType<dev.wildcatter.block.FluidBedRoasterBlockEntity> FLUID_BED_ROASTER_ENTITY = entity(dev.wildcatter.block.FluidBedRoasterBlockEntity::new, FLUID_BED_ROASTER);
	public static final BlockEntityType<dev.wildcatter.block.NickelFurnaceBlockEntity> NICKEL_ELECTRIC_FURNACE_ENTITY = entity(dev.wildcatter.block.NickelFurnaceBlockEntity::new, NICKEL_ELECTRIC_FURNACE);
	public static final BlockEntityType<dev.wildcatter.block.PeirceSmithConverterBlockEntity> PEIRCE_SMITH_CONVERTER_ENTITY = entity(dev.wildcatter.block.PeirceSmithConverterBlockEntity::new, PEIRCE_SMITH_CONVERTER);
	public static final BlockEntityType<dev.wildcatter.block.ChlorineLeachReactorBlockEntity> CHLORINE_LEACH_REACTOR_ENTITY = entity(dev.wildcatter.block.ChlorineLeachReactorBlockEntity::new, CHLORINE_LEACH_REACTOR);
	public static final BlockEntityType<dev.wildcatter.block.NiPurificationBlockEntity> NI_PURIFICATION_ENTITY = entity(dev.wildcatter.block.NiPurificationBlockEntity::new, NI_PURIFICATION);
	public static final BlockEntityType<dev.wildcatter.block.NickelTankhouseBlockEntity> NICKEL_TANKHOUSE_ENTITY = entity(dev.wildcatter.block.NickelTankhouseBlockEntity::new, NICKEL_TANKHOUSE);
	public static final BlockEntityType<dev.wildcatter.block.InductionFurnaceBlockEntity> INDUCTION_FURNACE_ENTITY = entity(dev.wildcatter.block.InductionFurnaceBlockEntity::new, INDUCTION_FURNACE);
	public static final BlockEntityType<dev.wildcatter.block.AodConverterBlockEntity> AOD_CONVERTER_ENTITY = entity(dev.wildcatter.block.AodConverterBlockEntity::new, AOD_CONVERTER);
	public static final BlockEntityType<dev.wildcatter.block.IngotCasterBlockEntity> INGOT_CASTER_ENTITY = entity(dev.wildcatter.block.IngotCasterBlockEntity::new, INGOT_CASTER);
	public static final BlockEntityType<dev.wildcatter.block.TarStillBlockEntity> TAR_STILL_ENTITY = entity(dev.wildcatter.block.TarStillBlockEntity::new, TAR_STILL);
	public static final BlockEntityType<dev.wildcatter.block.PastePlantBlockEntity> PASTE_PLANT_ENTITY = entity(dev.wildcatter.block.PastePlantBlockEntity::new, PASTE_PLANT);
	public static final BlockEntityType<dev.wildcatter.block.FormingPressBlockEntity> FORMING_PRESS_ENTITY = entity(dev.wildcatter.block.FormingPressBlockEntity::new, FORMING_PRESS);
	public static final BlockEntityType<dev.wildcatter.block.BakingFurnaceBlockEntity> BAKING_FURNACE_ENTITY = entity(dev.wildcatter.block.BakingFurnaceBlockEntity::new, BAKING_FURNACE);
	public static final BlockEntityType<dev.wildcatter.block.RectiformerBlockEntity> RECTIFORMER_ENTITY = entity(dev.wildcatter.block.RectiformerBlockEntity::new, RECTIFORMER);
	public static final BlockEntityType<dev.wildcatter.block.PotBlockEntity> POT_ENTITY = entity(dev.wildcatter.block.PotBlockEntity::new, POT);
	public static final BlockEntityType<dev.wildcatter.block.FumeTreatmentCentreBlockEntity> FUME_TREATMENT_CENTRE_ENTITY = entity(dev.wildcatter.block.FumeTreatmentCentreBlockEntity::new, FUME_TREATMENT_CENTRE);
	public static final BlockEntityType<dev.wildcatter.block.CastingMachineBlockEntity> CASTING_MACHINE_ENTITY = entity(dev.wildcatter.block.CastingMachineBlockEntity::new, CASTING_MACHINE);
	public static final BlockEntityType<dev.wildcatter.block.CraneBlockEntity> CRANE_ENTITY = entity(dev.wildcatter.block.CraneBlockEntity::new, TOWER_CRANE, CRAWLER_CRANE, RING_CRANE);
	public static final BlockEntityType<dev.wildcatter.block.BusRelayPanelBlockEntity> BUS_RELAY_PANEL_ENTITY = entity(dev.wildcatter.block.BusRelayPanelBlockEntity::new, BUS_RELAY_PANEL);
	public static final BlockEntityType<dev.wildcatter.block.SwitchgearSectionBlockEntity> SWITCHGEAR_ENTITY = entity(dev.wildcatter.block.SwitchgearSectionBlockEntity::new, MV_SWITCHGEAR_MAIN, MV_SWITCHGEAR_FEEDER);
	public static final BlockEntityType<dev.wildcatter.block.BreakerRelayCabinetBlockEntity> BREAKER_RELAY_CABINET_ENTITY = entity(dev.wildcatter.block.BreakerRelayCabinetBlockEntity::new, BREAKER_RELAY_CABINET);
	public static final BlockEntityType<dev.wildcatter.block.PanelBlockEntity> PANEL_ENTITY = entity(dev.wildcatter.block.PanelBlockEntity::new, LOAD_CENTRE, PANELBOARD_480);
	public static final BlockEntityType<dev.wildcatter.block.PanelGutterBlockEntity> PANEL_GUTTER_ENTITY = entity(dev.wildcatter.block.PanelGutterBlockEntity::new, PANEL_GUTTER);
	public static final BlockEntityType<dev.wildcatter.block.SafetySwitchBlockEntity> SAFETY_SWITCH_ENTITY = entity(dev.wildcatter.block.SafetySwitchBlockEntity::new, SAFETY_SWITCH_100, SAFETY_SWITCH_200);
	public static final BlockEntityType<dev.wildcatter.block.LoadInterrupterBlockEntity> LOAD_INTERRUPTER_ENTITY = entity(dev.wildcatter.block.LoadInterrupterBlockEntity::new, LIS_5KV, LIS_5KV_FUSED);
	public static final BlockEntityType<dev.wildcatter.block.TransferSwitchBlockEntity> TRANSFER_SWITCH_ENTITY = entity(dev.wildcatter.block.TransferSwitchBlockEntity::new, ATS_480);
	public static final BlockEntityType<dev.wildcatter.block.SiteMarkerBlockEntity> SITE_MARKER_ENTITY = entity(dev.wildcatter.block.SiteMarkerBlockEntity::new, SITE_MARKER);
	public static final BlockEntityType<dev.wildcatter.block.RoddingShopBlockEntity> RODDING_SHOP_ENTITY = entity(dev.wildcatter.block.RoddingShopBlockEntity::new, RODDING_SHOP);
	public static final BlockEntityType<dev.wildcatter.block.FuelLineBlockEntity> FUEL_LINE_ENTITY = entity(dev.wildcatter.block.FuelLineBlockEntity::new, UF6_AUTOCLAVE, IDR_KILN, GRANULATOR, PELLET_PRESS, SINTERING_FURNACE, PELLET_GRINDER, ROD_LOADER);
	public static final BlockEntityType<dev.wildcatter.block.RodWelderBlockEntity> ROD_WELDER_ENTITY = entity(dev.wildcatter.block.RodWelderBlockEntity::new, ROD_WELDER);
	public static final BlockEntityType<dev.wildcatter.block.AssemblyFixtureBlockEntity> ASSEMBLY_FIXTURE_ENTITY = entity(dev.wildcatter.block.AssemblyFixtureBlockEntity::new, ASSEMBLY_FIXTURE);
	public static final BlockEntityType<dev.wildcatter.block.PelletInspectionBlockEntity> PELLET_INSPECTION_ENTITY = entity(dev.wildcatter.block.PelletInspectionBlockEntity::new, PELLET_INSPECTION);
	public static final BlockEntityType<dev.wildcatter.block.RodInspectionBlockEntity> ROD_INSPECTION_ENTITY = entity(dev.wildcatter.block.RodInspectionBlockEntity::new, ROD_INSPECTION);
	public static final BlockEntityType<dev.wildcatter.block.ScrapOxidizerBlockEntity> SCRAP_OXIDIZER_ENTITY = entity(dev.wildcatter.block.ScrapOxidizerBlockEntity::new, SCRAP_OXIDIZER);
	public static final BlockEntityType<dev.wildcatter.block.HfRecoveryCondenserBlockEntity> HF_RECOVERY_CONDENSER_ENTITY = entity(dev.wildcatter.block.HfRecoveryCondenserBlockEntity::new, HF_RECOVERY_CONDENSER);
	public static final BlockEntityType<dev.wildcatter.block.IfbaCoaterBlockEntity> IFBA_COATER_ENTITY = entity(dev.wildcatter.block.IfbaCoaterBlockEntity::new, IFBA_COATER);
	public static final BlockEntityType<dev.wildcatter.block.HeliumRecoveryBlockEntity> HELIUM_RECOVERY_ENTITY = entity(dev.wildcatter.block.HeliumRecoveryBlockEntity::new, HELIUM_RECOVERY_UNIT);
	public static final BlockEntityType<dev.wildcatter.block.ReactorVesselBlockEntity> REACTOR_VESSEL_ENTITY = entity(dev.wildcatter.block.ReactorVesselBlockEntity::new, REACTOR_VESSEL);
	public static final BlockEntityType<dev.wildcatter.block.ReactorConsoleBlockEntity> REACTOR_CONSOLE_ENTITY = entity(dev.wildcatter.block.ReactorConsoleBlockEntity::new, REACTOR_CONSOLE);
	public static final BlockEntityType<dev.wildcatter.block.SteamGeneratorBlockEntity> STEAM_GENERATOR_ENTITY = entity(dev.wildcatter.block.SteamGeneratorBlockEntity::new, STEAM_GENERATOR);
	public static final BlockEntityType<dev.wildcatter.block.ReactorCoolantPumpBlockEntity> REACTOR_COOLANT_PUMP_ENTITY = entity(dev.wildcatter.block.ReactorCoolantPumpBlockEntity::new, REACTOR_COOLANT_PUMP);
	public static final BlockEntityType<dev.wildcatter.block.CvcsBlockEntity> CVCS_ENTITY = entity(dev.wildcatter.block.CvcsBlockEntity::new, CVCS_SKID);
	public static final BlockEntityType<dev.wildcatter.block.AuxFeedPumpBlockEntity> AUX_FEED_PUMP_ENTITY = entity(dev.wildcatter.block.AuxFeedPumpBlockEntity::new, AUX_FEED_PUMP);
	public static final BlockEntityType<dev.wildcatter.block.BoronLineBlockEntity> BORON_LINE_ENTITY = entity(dev.wildcatter.block.BoronLineBlockEntity::new, BORAX_DISSOLVER, BORIC_ACID_CRYSTALLIZER, B4C_FURNACE, RCCA_BENCH);
	public static final BlockEntityType<dev.wildcatter.block.NaturalDraftTowerBlockEntity> NATURAL_DRAFT_TOWER_ENTITY = entity(dev.wildcatter.block.NaturalDraftTowerBlockEntity::new, NATURAL_DRAFT_TOWER);
	public static final BlockEntityType<dev.wildcatter.block.RefuellingMachineBlockEntity> REFUELLING_MACHINE_ENTITY = entity(dev.wildcatter.block.RefuellingMachineBlockEntity::new, REFUELLING_MACHINE);
	public static final BlockEntityType<dev.wildcatter.block.SpentFuelPoolBlockEntity> SPENT_FUEL_POOL_ENTITY = entity(dev.wildcatter.block.SpentFuelPoolBlockEntity::new, SPENT_FUEL_POOL);
	public static final BlockEntityType<dev.wildcatter.block.ContainmentDoorBlockEntity> CONTAINMENT_DOOR_ENTITY = entity(dev.wildcatter.block.ContainmentDoorBlockEntity::new, EQUIPMENT_HATCH, PERSONNEL_AIRLOCK, HYDROGEN_RECOMBINER);
	public static final BlockEntityType<dev.wildcatter.block.ContainmentMonitorBlockEntity> CONTAINMENT_MONITOR_ENTITY = entity(dev.wildcatter.block.ContainmentMonitorBlockEntity::new, CONTAINMENT_MONITOR);
	public static final BlockEntityType<dev.wildcatter.block.ReliefTankBlockEntity> RELIEF_TANK_ENTITY = entity(dev.wildcatter.block.ReliefTankBlockEntity::new, PRESSURIZER_RELIEF_TANK);
	public static final BlockEntityType<dev.wildcatter.block.CaskLoadingStationBlockEntity> CASK_STATION_ENTITY = entity(dev.wildcatter.block.CaskLoadingStationBlockEntity::new, CASK_LOADING_STATION);
	public static final BlockEntityType<dev.wildcatter.block.StorageModuleBlockEntity> STORAGE_MODULE_ENTITY = entity(dev.wildcatter.block.StorageModuleBlockEntity::new, STORAGE_MODULE);
	public static final BlockEntityType<dev.wildcatter.block.InspectionStandBlockEntity> INSPECTION_STAND_ENTITY = entity(dev.wildcatter.block.InspectionStandBlockEntity::new, NEW_FUEL_INSPECTION_STAND);
	public static final BlockEntityType<dev.wildcatter.block.PersonnelMonitorBlockEntity> PERSONNEL_MONITOR_ENTITY = entity(dev.wildcatter.block.PersonnelMonitorBlockEntity::new, PERSONNEL_MONITOR);
	public static final BlockEntityType<dev.wildcatter.block.RhrHeatExchangerBlockEntity> RHR_HX_ENTITY = entity(dev.wildcatter.block.RhrHeatExchangerBlockEntity::new, RHR_HEAT_EXCHANGER);
	public static final BlockEntityType<dev.wildcatter.block.HpTurbineBlockEntity> HP_TURBINE_ENTITY = entity(dev.wildcatter.block.HpTurbineBlockEntity::new, HP_TURBINE);
	public static final BlockEntityType<dev.wildcatter.block.CondenserBlockEntity> CONDENSER_ENTITY = entity(dev.wildcatter.block.CondenserBlockEntity::new, MAIN_CONDENSER);
	public static final BlockEntityType<dev.wildcatter.block.DeaeratorBlockEntity> DEAERATOR_ENTITY = entity(dev.wildcatter.block.DeaeratorBlockEntity::new, DEAERATOR);
	public static final BlockEntityType<dev.wildcatter.block.HpHeaterBlockEntity> HP_HEATER_ENTITY = entity(dev.wildcatter.block.HpHeaterBlockEntity::new, HP_FEEDWATER_HEATER);
	public static final BlockEntityType<dev.wildcatter.block.CirculatingWaterPumpBlockEntity> CW_PUMP_ENTITY = entity(dev.wildcatter.block.CirculatingWaterPumpBlockEntity::new, CIRCULATING_WATER_PUMP);
	public static final BlockEntityType<dev.wildcatter.block.DehydratorBlockEntity> DEHYDRATOR_ENTITY = entity(dev.wildcatter.block.DehydratorBlockEntity::new, TEG_DEHYDRATOR);
	public static final BlockEntityType<dev.wildcatter.block.ChillerBlockEntity> CHILLER_ENTITY = entity(dev.wildcatter.block.ChillerBlockEntity::new, NGL_CHILLER);
	public static final BlockEntityType<dev.wildcatter.block.StabilizerBlockEntity> STABILIZER_ENTITY = entity(dev.wildcatter.block.StabilizerBlockEntity::new, STABILIZER);
	public static final BlockEntityType<dev.wildcatter.block.FlareStackBlockEntity> FLARE_STACK_ENTITY = entity(dev.wildcatter.block.FlareStackBlockEntity::new, FLARE_STACK);
	public static final BlockEntityType<dev.wildcatter.block.InjectionPumpBlockEntity> INJECTION_PUMP_ENTITY = entity(dev.wildcatter.block.InjectionPumpBlockEntity::new, INJECTION_PUMP);
	public static final BlockEntityType<dev.wildcatter.block.TurbineGeneratorBlockEntity> TURBINE_GENERATOR_ENTITY = entity(dev.wildcatter.block.TurbineGeneratorBlockEntity::new, TURBINE_GENERATOR);
	public static final BlockEntityType<dev.wildcatter.block.GensetControlPanelBlockEntity> GENSET_CONTROL_PANEL_ENTITY = entity(dev.wildcatter.block.GensetControlPanelBlockEntity::new, GENSET_CONTROL_PANEL);
	public static final BlockEntityType<ThreePhaseHeaterBlockEntity> THREE_PHASE_HEATER_ENTITY = entity(ThreePhaseHeaterBlockEntity::new, THREE_PHASE_HEATER);
	public static final BlockEntityType<LoadBlockEntity> LOAD_ENTITY = entity(LoadBlockEntity::new, ELECTRIC_LAMP, ELECTRIC_HEATER, HYDROGEN_IGNITER);
	public static final BlockEntityType<BreakerBlockEntity> BREAKER_ENTITY = entity(BreakerBlockEntity::new, BREAKER, SWITCH, UFLS_RELAY,
			BREAKER_3P_LV, BREAKER_3P_INDUSTRIAL, HV_BREAKER_3P, DIST_BREAKER_3P, GEN_FEEDER_BREAKER);
	public static final BlockEntityType<FuseBlockEntity> FUSE_ENTITY = entity(FuseBlockEntity::new, FUSE, FUSED_CUTOUT);
	public static final BlockEntityType<dev.wildcatter.block.StreetLightBlockEntity> STREET_LIGHT_ENTITY = entity(dev.wildcatter.block.StreetLightBlockEntity::new, STREET_LIGHT);
	public static final BlockEntityType<dev.wildcatter.block.FloodlightBlockEntity> FLOODLIGHT_ENTITY = entity(dev.wildcatter.block.FloodlightBlockEntity::new, FLOODLIGHT);
	public static final BlockEntityType<dev.wildcatter.block.TerminationBlockEntity> TERMINATION_ENTITY = entity(dev.wildcatter.block.TerminationBlockEntity::new, TERMINATION_HV, TERMINATION_DIST);
	public static final BlockEntityType<ReceptacleBlockEntity> RECEPTACLE_ENTITY = entity(ReceptacleBlockEntity::new, RECEPTACLE_NEMA_5_15, RECEPTACLE_NEMA_5_20, RECEPTACLE_NEMA_14_50, RECEPTACLE_CEE_7, RECEPTACLE_IEC_60309_BLUE,
			RECEPTACLE_NEMA_L21_30, RECEPTACLE_NEMA_L22_30, RECEPTACLE_IEC_60309_RED_32, RECEPTACLE_IEC_60309_RED_63);
	public static final BlockEntityType<PlugAdapterBlockEntity> PLUG_ADAPTER_ENTITY = entity(PlugAdapterBlockEntity::new, PLUG_NEMA_5_15, PLUG_NEMA_5_20, PLUG_NEMA_14_50, PLUG_CEE_7, PLUG_IEC_60309_BLUE,
			PLUG_NEMA_L21_30, PLUG_NEMA_L22_30, PLUG_IEC_60309_RED_32, PLUG_IEC_60309_RED_63);
	public static final BlockEntityType<dev.wildcatter.block.GuyAnchorBlockEntity> GUY_ANCHOR_ENTITY = entity(dev.wildcatter.block.GuyAnchorBlockEntity::new, GUY_ANCHOR);
	public static final BlockEntityType<InsulatorBlockEntity> INSULATOR_ENTITY = entity(InsulatorBlockEntity::new, INSULATOR_LV, INSULATOR_DIST, INSULATOR_HV);
	public static final BlockEntityType<dev.wildcatter.block.PowerTransformerBlockEntity> POWER_TRANSFORMER_ENTITY = entity(dev.wildcatter.block.PowerTransformerBlockEntity::new, POWER_TRANSFORMER);
	public static final BlockEntityType<dev.wildcatter.block.DisconnectSwitchBlockEntity> DISCONNECT_ENTITY = entity(dev.wildcatter.block.DisconnectSwitchBlockEntity::new, DISCONNECT_HV, DISCONNECT_DIST);
	public static final BlockEntityType<TransformerBlockEntity> TRANSFORMER_ENTITY = entity(TransformerBlockEntity::new, POLE_TRANSFORMER, POLE_TRANSFORMER_MV,
			PADMOUNT_208, PADMOUNT_480, DRY_TYPE_TRANSFORMER, UNIT_SUBSTATION, GSU_TRANSFORMER, GSU_25, GSU_60, SUBSTATION_TRANSFORMER_60, UNIT_AUX_TRANSFORMER, SUBSTATION_TRANSFORMER_10, BESS_MV_SKID, UNIT_SUBSTATION_DELTA);
	public static final BlockEntityType<dev.wildcatter.block.GroundingBankBlockEntity> GROUNDING_BANK_ENTITY = entity(dev.wildcatter.block.GroundingBankBlockEntity::new, GROUNDING_BANK_MV, HRG_480);
	public static final BlockEntityType<dev.wildcatter.block.GroundDetectorBlockEntity> GROUND_DETECTOR_ENTITY = entity(dev.wildcatter.block.GroundDetectorBlockEntity::new, GROUND_DETECTOR_480);

	public static final BlockEntityType<FireboxBlockEntity> FIREBOX_ENTITY = entity(FireboxBlockEntity::new, FIREBOX);
	public static final BlockEntityType<dev.wildcatter.control.ValveBlockEntity> VALVE_ENTITY = entity(dev.wildcatter.control.ValveBlockEntity::new, CONTROL_VALVE, ON_OFF_VALVE, MOTOR_OPERATED_VALVE, CONTROL_VALVE_STEEL, ON_OFF_VALVE_STEEL, MOTOR_OPERATED_VALVE_STEEL);
	public static final BlockEntityType<dev.wildcatter.control.AirCompressorBlockEntity> AIR_COMPRESSOR_ENTITY = entity(dev.wildcatter.control.AirCompressorBlockEntity::new, AIR_COMPRESSOR);
	public static final BlockEntityType<dev.wildcatter.control.TransmitterBlockEntity> TRANSMITTER_ENTITY = entity(dev.wildcatter.control.TransmitterBlockEntity::new, TRANSMITTER);
	public static final BlockEntityType<dev.wildcatter.block.DayTankBlockEntity> DAY_TANK_ENTITY = entity(dev.wildcatter.block.DayTankBlockEntity::new, DAY_TANK);
	public static final BlockEntityType<dev.wildcatter.control.HmiPanelBlockEntity> HMI_PANEL_ENTITY = entity(dev.wildcatter.control.HmiPanelBlockEntity::new, HMI_PANEL);
	public static final BlockEntityType<PumpBlockEntity> PUMP_ENTITY = entity(PumpBlockEntity::new, PUMP, PROCESS_WATER_PUMP);
	public static final BlockEntityType<dev.wildcatter.block.DecantTowerBlockEntity> DECANT_TOWER_ENTITY = entity(dev.wildcatter.block.DecantTowerBlockEntity::new, DECANT_TOWER);

	public static final BlockEntityType<DrillingRigBlockEntity> DRILLING_RIG_ENTITY = entity(DrillingRigBlockEntity::new, DRILLING_RIG);
	public static final BlockEntityType<PumpjackBlockEntity> PUMPJACK_ENTITY = entity(PumpjackBlockEntity::new, PUMPJACK);
	public static final BlockEntityType<GasWellheadBlockEntity> GAS_WELLHEAD_ENTITY = entity(GasWellheadBlockEntity::new, GAS_WELLHEAD);

	public static final BlockEntityType<dev.wildcatter.block.TowerBasinBlockEntity> TOWER_BASIN_ENTITY = entity(dev.wildcatter.block.TowerBasinBlockEntity::new, TOWER_BASIN);
	public static final BlockEntityType<CoolingTowerBlockEntity> COOLING_TOWER_ENTITY = entity(CoolingTowerBlockEntity::new, COOLING_TOWER);
	/** The plain true-size parts that only remember they have grown (block/BigPartBlockEntity). */
	public static final BlockEntityType<dev.wildcatter.block.BigPartBlockEntity> BIG_PART_ENTITY = entity(dev.wildcatter.block.BigPartBlockEntity::new, COOLING_FILL, DRIFT_ELIMINATOR, RELAY_PANEL, FUEL_TRANSFER_SYSTEM, TURBINE_VALVE_CHEST, MOISTURE_SEPARATOR_REHEATER, LP_TURBINE,
			WOOD_POLE_30, WOOD_POLE_40, WOOD_POLE_75, CROSSARM_DIST, CROSSBEAM_138, X_BRACE_138, FUEL_ASSEMBLY);
	public static final BlockEntityType<dev.wildcatter.block.StationBusBlockEntity> STATION_BUS_ENTITY = entity(dev.wildcatter.block.StationBusBlockEntity::new, BUS_HV, BUS_DIST);

	private WildcatterBlocks() {
	}

	public static Block receptacleFor(PlugType type) {
		return switch (type) {
			case NEMA_5_15 -> RECEPTACLE_NEMA_5_15;
			case NEMA_5_20 -> RECEPTACLE_NEMA_5_20;
			case NEMA_14_50 -> RECEPTACLE_NEMA_14_50;
			case CEE_7 -> RECEPTACLE_CEE_7;
			case IEC_60309_BLUE -> RECEPTACLE_IEC_60309_BLUE;
			case NEMA_L21_30 -> RECEPTACLE_NEMA_L21_30;
			case NEMA_L22_30 -> RECEPTACLE_NEMA_L22_30;
			case IEC_60309_RED_32 -> RECEPTACLE_IEC_60309_RED_32;
			case IEC_60309_RED_63 -> RECEPTACLE_IEC_60309_RED_63;
		};
	}

	public static Block plugFor(PlugType type) {
		return switch (type) {
			case NEMA_5_15 -> PLUG_NEMA_5_15;
			case NEMA_5_20 -> PLUG_NEMA_5_20;
			case NEMA_14_50 -> PLUG_NEMA_14_50;
			case CEE_7 -> PLUG_CEE_7;
			case IEC_60309_BLUE -> PLUG_IEC_60309_BLUE;
			case NEMA_L21_30 -> PLUG_NEMA_L21_30;
			case NEMA_L22_30 -> PLUG_NEMA_L22_30;
			case IEC_60309_RED_32 -> PLUG_IEC_60309_RED_32;
			case IEC_60309_RED_63 -> PLUG_IEC_60309_RED_63;
		};
	}

	public static void register() {
		add("boiler", BOILER);
		add("steam_turbine", STEAM_TURBINE);
		add("firebox", FIREBOX);
		add("pipe", PIPE);
		add("pump", PUMP);
		add("process_water_pump", PROCESS_WATER_PUMP);
		add("control_valve", CONTROL_VALVE);
		add("on_off_valve", ON_OFF_VALVE);
		add("motor_operated_valve", MOTOR_OPERATED_VALVE);
		add("control_valve_steel", CONTROL_VALVE_STEEL);
		add("on_off_valve_steel", ON_OFF_VALVE_STEEL);
		add("motor_operated_valve_steel", MOTOR_OPERATED_VALVE_STEEL);
		add("air_tubing", AIR_TUBING);
		add("air_header", AIR_HEADER);
		add("slurry_pipe", SLURRY_PIPE);
		add("network_cable", NETWORK_CABLE);
		add("hmi_panel", HMI_PANEL);
		add("air_compressor", AIR_COMPRESSOR);
		add("air_dryer", AIR_DRYER);
		add("day_tank", DAY_TANK);
		add("transmitter", TRANSMITTER);
		add("cell_liner", CELL_LINER);
		add("settled_tails", SETTLED_TAILS);
		add("decant_tower", DECANT_TOWER);
		add("gas_line", GAS_LINE);
		add("drilling_rig", DRILLING_RIG);
		add("casing", CASING);
		add("pumpjack", PUMPJACK);
		add("gas_wellhead", GAS_WELLHEAD);
		add("oil_wellhead", OIL_WELLHEAD);
		add("cooling_tower", COOLING_TOWER);
		add("cooling_fill", COOLING_FILL);
		add("tower_basin", TOWER_BASIN);
		add("drift_eliminator", DRIFT_ELIMINATOR);
		add("plastic_wire_hot", PLASTIC_WIRE_HOT);
		add("plastic_wire_neutral", PLASTIC_WIRE_NEUTRAL);
		add("mv_plastic_wire_hot", MV_PLASTIC_WIRE_HOT);
		add("mv_plastic_wire_neutral", MV_PLASTIC_WIRE_NEUTRAL);
		add("hv_plastic_wire_hot", HV_PLASTIC_WIRE_HOT);
		add("hv_plastic_wire_neutral", HV_PLASTIC_WIRE_NEUTRAL);
		add("wire_hot", WIRE_HOT);
		add("wire_neutral", WIRE_NEUTRAL);
		add("wool_wire_hot", WOOL_WIRE_HOT);
		add("wool_wire_neutral", WOOL_WIRE_NEUTRAL);
		add("mv_wire_hot", MV_WIRE_HOT);
		add("mv_wire_neutral", MV_WIRE_NEUTRAL);
		add("dist_wire_hot", DIST_WIRE_HOT);
		add("dist_wire_neutral", DIST_WIRE_NEUTRAL);
		add("dist_plastic_wire_hot", DIST_PLASTIC_WIRE_HOT);
		add("dist_plastic_wire_neutral", DIST_PLASTIC_WIRE_NEUTRAL);
		add("hv_wire_hot", HV_WIRE_HOT);
		add("hv_wire_neutral", HV_WIRE_NEUTRAL);
		add("ground_rod", GROUND_ROD);
		add("guy_anchor", GUY_ANCHOR);
		add("ground_wire", GROUND_WIRE);
		add("pole", POLE);
		add("crossarm", CROSSARM);
		add("wood_pole_30", WOOD_POLE_30);
		add("wood_pole_40", WOOD_POLE_40);
		add("wood_pole_75", WOOD_POLE_75);
		add("crossarm_dist", CROSSARM_DIST);
		add("crossbeam_138", CROSSBEAM_138);
		add("x_brace_138", X_BRACE_138);
		add("breaker", BREAKER);
		for (PlugType type : PlugType.values()) {
			add("receptacle_" + type.id(), receptacleFor(type));
			add("plug_" + type.id(), plugFor(type));
		}
		add("fuse", FUSE);
		add("fused_cutout", FUSED_CUTOUT);
		add("termination_hv", TERMINATION_HV);
		add("termination_dist", TERMINATION_DIST);
		add("street_light", STREET_LIGHT);
		add("floodlight", FLOODLIGHT);
		add("insulator_lv", INSULATOR_LV);
		add("insulator_dist", INSULATOR_DIST);
		add("insulator_hv", INSULATOR_HV);
		add("switch", SWITCH);
		add("ufls_relay", UFLS_RELAY);
		add("power_transformer", POWER_TRANSFORMER);
		add("hv_breaker_3p", HV_BREAKER_3P);
		add("dist_breaker_3p", DIST_BREAKER_3P);
		add("disconnect_hv", DISCONNECT_HV);
		add("disconnect_dist", DISCONNECT_DIST);
		add("bus_hv", BUS_HV);
		add("bus_dist", BUS_DIST);
		add("relay_panel", RELAY_PANEL);
		add("chain_link_fence", CHAIN_LINK_FENCE);
		add("barbed_wire_top", BARBED_WIRE_TOP);
		add("pole_transformer", POLE_TRANSFORMER);
		add("electric_lamp", ELECTRIC_LAMP);
		add("electric_heater", ELECTRIC_HEATER);
		add("industrial_wire_hot", INDUSTRIAL_WIRE_HOT);
		add("industrial_wire_neutral", INDUSTRIAL_WIRE_NEUTRAL);
		add("industrial_plastic_wire_hot", INDUSTRIAL_PLASTIC_WIRE_HOT);
		add("industrial_plastic_wire_neutral", INDUSTRIAL_PLASTIC_WIRE_NEUTRAL);
		add("cable_lv", CABLE_LV);
		add("single_phase_cable", SINGLE_PHASE_CABLE);
		add("cable_industrial", CABLE_INDUSTRIAL);
		add("cable_mv", CABLE_MV);
		add("cable_dist", CABLE_DIST);
		add("cable_hv", CABLE_HV);
		add("busway_lv", BUSWAY_LV);
		add("busway_industrial", BUSWAY_INDUSTRIAL);
		add("breaker_3p_lv", BREAKER_3P_LV);
		add("breaker_3p_industrial", BREAKER_3P_INDUSTRIAL);
		add("three_phase_heater", THREE_PHASE_HEATER);
		add("motor_starter", MOTOR_STARTER);
		add("mcc_incoming", MCC_INCOMING);
		add("genset_control_panel", GENSET_CONTROL_PANEL);
		add("genset_diesel_engine", DIESEL_ENGINE_PART);
		add("genset_gas_engine", GAS_ENGINE_PART);
		add("alternator", ALTERNATOR);
		add("radiator", RADIATOR);
		add("fuel_tank", FUEL_TANK);
		add("exhaust_stack", EXHAUST_STACK);
		add("genset_base_frame", BASE_FRAME);
		add("exhaust_silencer_large", EXHAUST_SILENCER_LARGE);
		add("turbine_generator", TURBINE_GENERATOR);
		add("boiler_burner", BOILER_BURNER);
		add("boiler_drum", BOILER_DRUM);
		add("superheater", SUPERHEATER);
		add("turbine_casing", TURBINE_CASING);
		add("condenser", CONDENSER);
		add("feed_pump", FEED_PUMP);
		for (Block part : new Block[] {RIG_SUBSTRUCTURE, RIG_MAST, RIG_DRAWWORKS, MUD_PUMP, MUD_TANKS, RIG_DRIVE_HOUSE}) {
			add(((dev.wildcatter.block.RigPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {SEPARATOR, STOCK_TANK, WATER_TANK, FLARE_STACK, INJECTION_PUMP}) {
			add(((dev.wildcatter.block.LeasePartBlock) part).part().id(), part);
		}
		add("disposal_wellhead", DISPOSAL_WELLHEAD);
		for (Block part : new Block[] {GAS_COMPRESSOR, TEG_DEHYDRATOR, NGL_CHILLER, REFRIGERATION_COMPRESSOR, STABILIZER, LPG_BULLET}) {
			add(((dev.wildcatter.block.GasPlantPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {TOPPING_COLUMN, TOPPING_HEATER, TOPPING_SKID, ATMOSPHERIC_COLUMN, CRUDE_HEATER, DESALTER, CRUDE_CHARGE_PUMP, SIDE_STRIPPERS, OVERHEAD_CONDENSER}) {
			add(((dev.wildcatter.block.RefineryPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {GAS_TURBINE, GT_INLET_HOUSE, GT_GENERATOR, GEN_BREAKER, GT_EXHAUST_STACK, HRSG, STEAM_TURBINE_5, ST_GENERATOR, AIR_COOLED_CONDENSER, HRSG_FEED_PUMP, LOAD_BANK}) {
			add(((dev.wildcatter.block.TurbinePartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {AERO_TURBINE, AERO_INLET_HOUSE, AERO_GENERATOR, AERO_EXHAUST_STACK, GEN_BREAKER_3000}) {
			add(((dev.wildcatter.block.TurbinePartBlock) part).part().id(), part);
		}
		add("gsu_60", GSU_60);
		add("substation_transformer_60", SUBSTATION_TRANSFORMER_60);
		add("gsu_25", GSU_25);
		add("bus_duct_gen", BUS_DUCT_GEN);
		for (Block part : new Block[] {CRACKING_FURNACE, QUENCH_TOWER, CRACKED_GAS_COMPRESSOR, COLD_BOX, POLYETHYLENE_REACTOR, PELLETIZER}) {
			add(((dev.wildcatter.block.PetrochemPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {SULFUR_MELTER, DRYING_TOWER, MAIN_BLOWER, SULFUR_FURNACE, WASTE_HEAT_BOILER, CONVERTER, INTERPASS_ABSORBER, FINAL_ABSORBER, ACID_SUPERHEATER}) {
			add(((dev.wildcatter.block.AcidPlantPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {JAW_CRUSHER, SAG_MILL, LEACH_TANK, CCD_THICKENER, SX_CIRCUIT, PRECIPITATION_TANK, YELLOWCAKE_DRYER, DRUM_FILLER, URANIUM_CALCINER}) {
			add(((dev.wildcatter.block.MillPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {HEADER_HOUSE, OXYGEN_GENERATOR, IX_COLUMNS, CO2_LIQUEFIER, CO2_STORAGE_TANK, RO_UNIT}) {
			add(((dev.wildcatter.block.WellfieldPartBlock) part).part().id(), part);
		}
		add("resin_trailer", RESIN_TRAILER);
		add("isr_wellhead", ISR_WELLHEAD);
		add("monitor_wellhead", MONITOR_WELLHEAD);
		add("brine_wellhead", BRINE_WELLHEAD);
		for (Block part : new Block[] {BRINE_SATURATOR, BRINE_TREATMENT, MEMBRANE_CELL_ROOM, CHLORINE_TRAIN, CAUSTIC_EVAPORATOR, HCL_SYNTHESIS_UNIT, TI_CHLORINATOR, TICL4_PURIFICATION, TICL4_OXIDISER, VPSA_OXYGEN, PIGMENT_FINISHING, DECREPITATION_KILN, ACID_ROAST_KILN, LITHIUM_LEACH, LIOH_CRYSTALLIZER, LITHIUM_CARBONATOR,
				GRAPHITE_LINE, GRAPHITE_FURNACE, LFP_KILN, CELL_LINE}) {
			add(((dev.wildcatter.block.ChemPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {BESS_CONTAINER, BESS_PCS, BESS_PLANT_CONTROLLER, BESS_CABINET}) {
			add(((dev.wildcatter.block.BessPartBlock) part).part().id(), part);
		}
		add("bess_mv_skid", BESS_MV_SKID);
		for (Block part : new Block[] {REDUCTION_REACTOR, HYDROFLUORINATOR, FLUORINATOR, COLD_TRAPS, DISTILLATION_COLUMNS, CYLINDER_FILLER, STEAM_REFORMER, HF_KILN, HF_COLUMN, RECTIFIER, FLUORINE_CELL_HOUSE, CATHODE_GAS_SCRUBBER, KOH_SCRUBBER, RECTIFIER_MV, REDUCTION_REACTOR_LARGE, HYDROFLUORINATOR_LARGE, FLUORINATOR_LARGE, COLD_TRAPS_LARGE, DISTILLATION_COLUMNS_LARGE}) {
			add(((dev.wildcatter.block.ConversionPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {CENTRIFUGE, FREQUENCY_CONVERTER, FEED_STATION, PRODUCT_TAKEOFF, TAILS_TAKEOFF, CASCADE_COOLING_SKID, CRASHED_CENTRIFUGE, SAMPLING_AUTOCLAVE}) {
			add(((dev.wildcatter.block.EnrichmentPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {MINERAL_SEPARATOR, CHLORINATOR, HAFNIUM_COLUMN, KROLL_REACTOR, VACUUM_DISTILLATION, VAR_FURNACE, EXTRUSION_PRESS, PILGER_MILL, VACUUM_ANNEAL_FURNACE, MAGNESIUM_CELL, MAGNESIA_CHLORINATOR, CHLOR_ALKALI_CELL,
				FUMED_SILICA_BURNER, PIDGEON_FURNACE, CHROMATE_KILN}) {
			add(((dev.wildcatter.block.ZirconiumPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {BALL_MILL, DIGESTER, FLASH_TANKS, SETTLER, MUD_WASHER, RESIDUE_FILTER_PRESS, POLISHING_FILTER, PRECIPITATOR, HYDRATE_FILTER, CALCINER, EVAPORATOR, CAUSTICIZER, PACKAGE_BOILER, LIME_KILN, ALF3_REACTOR, BAGGING_STATION, CHLORINE_FILLER}) {
			add(((dev.wildcatter.block.AluminaPartBlock) part).part().id(), part);
		}
		add("red_mud", RED_MUD);
		for (Block part : new Block[] {COKER_FRACTIONATOR, COKER_HEATER, COKE_DRUM, COKE_PIT, COKE_KILN, COKE_COOLER, COAL_TOWER, COKE_OVEN_BATTERY, PUSHER_MACHINE, COKE_QUENCH_TOWER, BYPRODUCT_PLANT, TAR_STILL, PASTE_PLANT, FORMING_PRESS, BAKING_FURNACE, RODDING_SHOP}) {
			add(((dev.wildcatter.block.CarbonPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {BARITE_MILL, BENTONITE_DRYER, MUD_HOPPER, BOP_STACK, BOP_ACCUMULATOR}) {
			add(((dev.wildcatter.block.MudPartBlock) part).part().id(), part);
		}
		for (Block part : OILFIELD_PARTS) {
			add(((dev.wildcatter.block.OilfieldPartBlock) part).part().id(), part);
		}
		add("storage_wellhead", STORAGE_WELLHEAD);
		add("frasch_wellhead", FRASCH_WELLHEAD);
		for (Block part : new Block[] {METER_BUILDING, FILTER_SEPARATOR, ULTRASONIC_METER_RUN, REGULATOR_SKID, PIPELINE_TAP}) {
			add(((dev.wildcatter.block.SalesGasPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {NITROGEN_GENERATOR, SYNGAS_COMPRESSOR, AMMONIA_CONVERTER, NITRIC_ACID_UNIT, AN_NEUTRALISER, EMULSION_BLENDER}) {
			add(((dev.wildcatter.block.AmmoniaPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {FURNACE_TRANSFORMER, SUBMERGED_ARC_FURNACE, CAPACITOR_BANK, MOLY_ROASTER, ALUMINOTHERMIC_VESSEL}) {
			add(((dev.wildcatter.block.FerroalloyPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {FLUID_BED_ROASTER, NICKEL_ELECTRIC_FURNACE, PEIRCE_SMITH_CONVERTER, CHLORINE_LEACH_REACTOR, NI_PURIFICATION, NICKEL_TANKHOUSE,
				INDUCTION_FURNACE, AOD_CONVERTER, INGOT_CASTER}) {
			add(((dev.wildcatter.block.NickelPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {PHOSPHATE_MILL, PHOSPHORIC_REACTOR, TILTING_PAN_FILTER, ACID_EVAPORATOR, GRANULATION_PLANT, POTASH_DISSOLVER, VACUUM_CRYSTALLIZER, POTASH_DRYER, ACID_PRETREATMENT, DEPA_TOPO_CIRCUIT}) {
			add(((dev.wildcatter.block.PhosphatePartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {RECTIFORMER, POT, FUME_TREATMENT_CENTRE, FTC_FAN, CASTING_MACHINE}) {
			add(((dev.wildcatter.block.PotlinePartBlock) part).part().id(), part);
		}
		add("aluminium_block", ALUMINIUM_BLOCK);
		add("site_marker", SITE_MARKER);
		add("tower_crane", TOWER_CRANE);
		add("crawler_crane", CRAWLER_CRANE);
		add("ring_crane", RING_CRANE);
		add("crane_rail", CRANE_RAIL);
		add("gen_feeder_breaker", GEN_FEEDER_BREAKER);
		add("bus_relay_panel", BUS_RELAY_PANEL);
		add("mv_switchgear_main", MV_SWITCHGEAR_MAIN);
		add("mv_switchgear_feeder", MV_SWITCHGEAR_FEEDER);
		add("breaker_relay_cabinet", BREAKER_RELAY_CABINET);
		add("pole_transformer_mv", POLE_TRANSFORMER_MV);
		add("substation_transformer_10", SUBSTATION_TRANSFORMER_10);
		add("load_centre", LOAD_CENTRE);
		add("panelboard_480", PANELBOARD_480);
		add("panel_gutter", PANEL_GUTTER);
		add("safety_switch_100", SAFETY_SWITCH_100);
		add("safety_switch_200", SAFETY_SWITCH_200);
		add("lis_5kv", LIS_5KV);
		add("lis_5kv_fused", LIS_5KV_FUSED);
		add("ats_480", ATS_480);
		add("branch_cable", BRANCH_CABLE);
		add("branch_cable_industrial", BRANCH_CABLE_INDUSTRIAL);
		for (Block part : new Block[] {UF6_AUTOCLAVE, IDR_KILN, GRANULATOR, PELLET_PRESS, SINTERING_FURNACE, PELLET_GRINDER, ROD_LOADER, ROD_WELDER, ASSEMBLY_FIXTURE, HELIUM_RECOVERY_UNIT,
				PELLET_INSPECTION, ROD_INSPECTION, SCRAP_OXIDIZER, HF_RECOVERY_CONDENSER, IFBA_COATER}) {
			add(((dev.wildcatter.block.FuelPartBlock) part).part().id(), part);
		}
		add("fuel_assembly", FUEL_ASSEMBLY);
		for (Block part : new Block[] {REACTOR_VESSEL, CRDM_HEAD, REACTOR_CONSOLE, STEAM_GENERATOR, REACTOR_COOLANT_PUMP, PRESSURIZER, CVCS_SKID, AUX_FEED_PUMP, RHR_PUMP, RHR_HEAT_EXCHANGER}) {
			add(((dev.wildcatter.block.ReactorPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {TURBINE_VALVE_CHEST, HP_TURBINE, MOISTURE_SEPARATOR_REHEATER, LP_TURBINE, MAIN_CONDENSER, CONDENSATE_PUMP, DEAERATOR, MAIN_FEED_PUMP, HP_FEEDWATER_HEATER, CIRCULATING_WATER_PUMP}) {
			add(((dev.wildcatter.block.TurbineIslandPartBlock) part).part().id(), part);
		}
		add("tg_generator_60", TG_GENERATOR_60);
		add("natural_draft_tower", NATURAL_DRAFT_TOWER);
		for (Block part : new Block[] {REFUELLING_MACHINE, FUEL_TRANSFER_SYSTEM, SPENT_FUEL_POOL}) {
			add(((dev.wildcatter.block.FuelHandlingPartBlock) part).part().id(), part);
		}
		add("containment_concrete", CONTAINMENT_CONCRETE);
		add("hydrogen_igniter", HYDROGEN_IGNITER);
		for (Block part : new Block[] {EQUIPMENT_HATCH, PERSONNEL_AIRLOCK, HYDROGEN_RECOMBINER, CONTAINMENT_MONITOR, PRESSURIZER_RELIEF_TANK}) {
			add(((dev.wildcatter.block.ContainmentPartBlock) part).part().id(), part);
		}
		for (Block part : new Block[] {CASK_LOADING_STATION, STORAGE_MODULE, NEW_FUEL_INSPECTION_STAND, PERSONNEL_MONITOR}) {
			add(((dev.wildcatter.block.FuelStoragePartBlock) part).part().id(), part);
		}
		Registry.register(BuiltInRegistries.BLOCK, Wildcatter.id("tower_shell"), TOWER_SHELL);   // no item: the tower places it
		add("unit_auxiliary_transformer", UNIT_AUX_TRANSFORMER);
		for (Block part : new Block[] {BORAX_DISSOLVER, BORIC_ACID_CRYSTALLIZER, B4C_FURNACE, RCCA_BENCH}) {
			add(((dev.wildcatter.block.BoronPartBlock) part).part().id(), part);
		}
		Registry.register(BuiltInRegistries.BLOCK, Wildcatter.id("rotor"), ROTOR);   // no item: it is never placed
		Registry.register(BuiltInRegistries.BLOCK, Wildcatter.id("mcc_bucket"), MCC_BUCKET);   // its item is WildcatterItems.MCC_BUCKET
		add("mcc_section", MCC_SECTION);
		add("soft_starter", SOFT_STARTER);
		add("drive_cabinet", DRIVE_CABINET);
		add("control_cable", CONTROL_CABLE);
		add("junction_box", JUNCTION_BOX);
		add("control_supply", CONTROL_SUPPLY);
		add("plc_cabinet", PLC_CABINET);
		add("remote_io_drop", REMOTE_IO_DROP);
		add("pushbutton", PUSHBUTTON);
		add("pull_cord", PULL_CORD);
		add("selector_switch", SELECTOR_SWITCH);
		add("estop", ESTOP);
		add("pilot_light", PILOT_LIGHT);
		add("stack_light", STACK_LIGHT);
		add("horn", HORN);
		add("soft_starter_mv", SOFT_STARTER_MV);
		add("drive_mv_transformer", DRIVE_MV_TRANSFORMER);
		add("drive_mv_cells", DRIVE_MV_CELLS);
		add("drive_mv_control", DRIVE_MV_CONTROL);
		add("dc_bus_4k", DC_BUS_4K);
		add("dc_bus_16k", DC_BUS_16K);
		add("dc_bus_180k", DC_BUS_180K);
		add("dc_bus_180k_copper", DC_BUS_180K_COPPER);
		add("padmount_208", PADMOUNT_208);
		add("padmount_480", PADMOUNT_480);
		add("dry_type_transformer", DRY_TYPE_TRANSFORMER);
		add("unit_substation", UNIT_SUBSTATION);
		add("unit_substation_delta", UNIT_SUBSTATION_DELTA);
		add("grounding_bank_mv", GROUNDING_BANK_MV);
		add("hrg_480", HRG_480);
		add("ground_detector_480", GROUND_DETECTOR_480);
		add("gsu_transformer", GSU_TRANSFORMER);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("boiler"), BOILER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("steam_turbine"), STEAM_TURBINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("firebox"), FIREBOX_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("pump"), PUMP_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("decant_tower"), DECANT_TOWER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("drilling_rig"), DRILLING_RIG_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("pumpjack"), PUMPJACK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("gas_wellhead"), GAS_WELLHEAD_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("cooling_tower"), COOLING_TOWER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("big_part"), BIG_PART_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("station_bus"), STATION_BUS_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("wire"), WIRE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("load"), LOAD_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("breaker"), BREAKER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("fuse"), FUSE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("termination"), TERMINATION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("street_light"), STREET_LIGHT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("floodlight"), FLOODLIGHT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("receptacle"), RECEPTACLE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("plug_adapter"), PLUG_ADAPTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("insulator"), INSULATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("guy_anchor"), GUY_ANCHOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("transformer"), TRANSFORMER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("multi_cable"), MULTI_CABLE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("three_phase_heater"), THREE_PHASE_HEATER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("motor_starter"), MOTOR_STARTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("mcc_incoming"), MCC_INCOMING_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("mcc_section"), MCC_SECTION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("starter_cabinet"), STARTER_CABINET_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("control_supply"), CONTROL_SUPPLY_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("plc_cabinet"), PLC_CABINET_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("remote_io_drop"), REMOTE_IO_DROP_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("operator_device"), OPERATOR_DEVICE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("valve"), VALVE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("hmi_panel"), HMI_PANEL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("air_compressor"), AIR_COMPRESSOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("transmitter"), TRANSMITTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("day_tank"), DAY_TANK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("drive_section"), DRIVE_SECTION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("dc_bus"), DC_BUS_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("genset_part"), GENSET_PART_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("tower_basin"), TOWER_BASIN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("power_transformer"), POWER_TRANSFORMER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("disconnect_switch"), DISCONNECT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("steam_plant_part"), STEAM_PLANT_PART_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rig_substructure"), RIG_SUBSTRUCTURE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rig_drive_house"), RIG_DRIVE_HOUSE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rig_part"), RIG_PART_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("separator"), SEPARATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("storage_tank"), STORAGE_TANK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("flare_stack"), FLARE_STACK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("injection_pump"), INJECTION_PUMP_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("gas_compressor"), GAS_COMPRESSOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("dehydrator"), DEHYDRATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("chiller"), CHILLER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("stabilizer"), STABILIZER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("unit_motor"), UNIT_MOTOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("gas_turbine"), GAS_TURBINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("generator_part"), GENERATOR_PART_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("gen_breaker"), GEN_BREAKER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("hrsg"), HRSG_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("steam_cycle"), STEAM_CYCLE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("load_bank"), LOAD_BANK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("turbine_part"), TURBINE_PASSIVE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("fired_heater"), FIRED_HEATER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("side_strippers"), STRIPPER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("topping_column"), TOPPING_COLUMN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("crude_column"), CRUDE_COLUMN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("cracking_furnace"), CRACKING_FURNACE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("quench_tower"), QUENCH_TOWER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("cold_box"), COLD_BOX_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("polyethylene_reactor"), PE_REACTOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("pelletizer"), PELLETIZER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("sulfur_melter"), SULFUR_MELTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("acid_passive"), ACID_PASSIVE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("sulfur_furnace"), SULFUR_FURNACE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("waste_heat_boiler"), WASTE_HEAT_BOILER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("acid_superheater"), ACID_SUPERHEATER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("meter_building"), METER_BUILDING_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("mud_mill"), MUD_MILL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("mud_hopper"), MUD_HOPPER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("bop_stack"), BOP_STACK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("bop_accumulator"), BOP_ACCUMULATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("calcium_chloride_unit"), CALCIUM_CHLORIDE_UNIT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("choke_manifold"), CHOKE_MANIFOLD_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("remote_choke_panel"), REMOTE_CHOKE_PANEL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("mud_gas_separator"), MUD_GAS_SEPARATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("storage_compressor"), STORAGE_COMPRESSOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("glycol_dehydrator"), GLYCOL_DEHYDRATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("storage_wellhead"), STORAGE_WELLHEAD_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("frasch_water_heater"), FRASCH_WATER_HEATER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("lift_air_compressor"), LIFT_AIR_COMPRESSOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("sulfur_vat"), SULFUR_VAT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("frasch_wellhead"), FRASCH_WELLHEAD_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("sales_gas_unit"), SALES_GAS_UNIT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("converter"), CONVERTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("final_absorber"), FINAL_ABSORBER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("jaw_crusher"), JAW_CRUSHER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("sag_mill"), SAG_MILL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("leach_tank"), LEACH_TANK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ccd_thickener"), CCD_THICKENER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("sx_circuit"), SX_CIRCUIT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("precipitation_tank"), PRECIPITATION_TANK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("yellowcake_dryer"), YELLOWCAKE_DRYER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("drum_filler"), DRUM_FILLER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("uranium_calciner"), URANIUM_CALCINER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("header_house"), HEADER_HOUSE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("oxygen_generator"), OXYGEN_GENERATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ix_columns"), IX_COLUMNS_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("co2_liquefier"), CO2_LIQUEFIER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("co2_storage_tank"), CO2_STORAGE_TANK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ro_unit"), RO_UNIT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("monitor_wellhead"), MONITOR_WELLHEAD_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("resin_trailer"), RESIN_TRAILER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("isr_wellhead"), ISR_WELLHEAD_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("reduction_reactor"), REDUCTION_REACTOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("conversion_stage"), CONVERSION_STAGE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("uf6_stage"), UF6_STAGE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("cylinder_filler"), CYLINDER_FILLER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("steam_reformer"), STEAM_REFORMER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("hf_kiln"), HF_KILN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("hf_column"), HF_COLUMN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rectifier"), RECTIFIER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("fluorine_cell_house"), FLUORINE_CELL_HOUSE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("cathode_gas_scrubber"), CATHODE_GAS_SCRUBBER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("koh_scrubber"), KOH_SCRUBBER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("centrifuge"), CENTRIFUGE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("frequency_converter"), FREQUENCY_CONVERTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("feed_station"), FEED_STATION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("takeoff"), TAKEOFF_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("cascade_cooling_skid"), CASCADE_COOLING_SKID_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("crashed_centrifuge"), CRASHED_CENTRIFUGE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("sampling_autoclave"), SAMPLING_AUTOCLAVE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("zr_line"), ZR_LINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("chlorinator"), CHLORINATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("kroll_reactor"), KROLL_REACTOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("pilger_mill"), PILGER_MILL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("magnesium_cell"), MAGNESIUM_CELL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("magnesia_chlorinator"), MAGNESIA_CHLORINATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("chlor_alkali_cell"), CHLOR_ALKALI_CELL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("fumed_silica_burner"), FUMED_SILICA_BURNER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("pidgeon_furnace"), PIDGEON_FURNACE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("chromate_kiln"), CHROMATE_KILN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("bayer_stage"), BAYER_STAGE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("residue_filter_press"), RESIDUE_FILTER_PRESS_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("hydrate_filter"), HYDRATE_FILTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("calciner"), CALCINER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("causticizer"), CAUSTICIZER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("lime_kiln"), LIME_KILN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("alf3_reactor"), ALF3_REACTOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("bagging_station"), BAGGING_STATION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("chlorine_filler"), CHLORINE_FILLER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("coker_fractionator"), COKER_FRACTIONATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("coker_heater"), COKER_HEATER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("coke_drum"), COKE_DRUM_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("coke_pit"), COKE_PIT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("coke_kiln"), COKE_KILN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("coke_cooler"), COKE_COOLER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("coal_tower"), COAL_TOWER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("coke_oven_battery"), COKE_OVEN_BATTERY_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("coke_quench_tower"), COKE_QUENCH_TOWER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("byproduct_plant"), BYPRODUCT_PLANT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("tar_still"), TAR_STILL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("nitrogen_generator"), NITROGEN_GENERATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("syngas_compressor"), SYNGAS_COMPRESSOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ammonia_converter"), AMMONIA_CONVERTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("nitric_acid_unit"), NITRIC_ACID_UNIT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("an_neutraliser"), AN_NEUTRALISER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("emulsion_blender"), EMULSION_BLENDER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("furnace_transformer"), FURNACE_TRANSFORMER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("submerged_arc_furnace"), SUBMERGED_ARC_FURNACE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("capacitor_bank"), CAPACITOR_BANK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("moly_roaster"), MOLY_ROASTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("aluminothermic_vessel"), ALUMINOTHERMIC_VESSEL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("fluid_bed_roaster"), FLUID_BED_ROASTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("nickel_electric_furnace"), NICKEL_ELECTRIC_FURNACE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("peirce_smith_converter"), PEIRCE_SMITH_CONVERTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("chlorine_leach_reactor"), CHLORINE_LEACH_REACTOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ni_purification"), NI_PURIFICATION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("nickel_tankhouse"), NICKEL_TANKHOUSE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("induction_furnace"), INDUCTION_FURNACE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("aod_converter"), AOD_CONVERTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ingot_caster"), INGOT_CASTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("phosphate_mill"), PHOSPHATE_MILL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("phosphoric_reactor"), PHOSPHORIC_REACTOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("tilting_pan_filter"), TILTING_PAN_FILTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("acid_evaporator"), ACID_EVAPORATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("granulation_plant"), GRANULATION_PLANT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("potash_dissolver"), POTASH_DISSOLVER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("vacuum_crystallizer"), VACUUM_CRYSTALLIZER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("potash_dryer"), POTASH_DRYER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("brine_saturator"), BRINE_SATURATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("brine_treatment"), BRINE_TREATMENT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("membrane_cell_room"), MEMBRANE_CELL_ROOM_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("chlorine_train"), CHLORINE_TRAIN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("caustic_evaporator"), CAUSTIC_EVAPORATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("hcl_synthesis_unit"), HCL_SYNTHESIS_UNIT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rectifier_mv"), RECTIFIER_MV_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("brine_wellhead"), BRINE_WELLHEAD_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("decrepitation_kiln"), DECREPITATION_KILN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("acid_roast_kiln"), ACID_ROAST_KILN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("lithium_leach"), LITHIUM_LEACH_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("lioh_crystallizer"), LIOH_CRYSTALLIZER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("lithium_carbonator"), LITHIUM_CARBONATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("graphite_line"), GRAPHITE_LINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("graphite_furnace"), GRAPHITE_FURNACE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("lfp_kiln"), LFP_KILN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("cell_line"), CELL_LINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("bess_container"), BESS_CONTAINER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("bess_pcs"), BESS_PCS_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("bess_plant_controller"), BESS_PLANT_CONTROLLER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("bess_cabinet"), BESS_CABINET_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ti_chlorinator"), TI_CHLORINATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ticl4_purification"), TICL4_PURIFICATION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ticl4_oxidiser"), TICL4_OXIDISER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("vpsa_oxygen"), VPSA_OXYGEN_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("pigment_finishing"), PIGMENT_FINISHING_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("acid_pretreatment"), ACID_PRETREATMENT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("depa_topo_circuit"), DEPA_TOPO_CIRCUIT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("paste_plant"), PASTE_PLANT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("forming_press"), FORMING_PRESS_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("baking_furnace"), BAKING_FURNACE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rodding_shop"), RODDING_SHOP_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rectiformer"), RECTIFORMER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("pot"), POT_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("fume_treatment_centre"), FUME_TREATMENT_CENTRE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("casting_machine"), CASTING_MACHINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("site_marker"), SITE_MARKER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("crane"), CRANE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("bus_relay_panel"), BUS_RELAY_PANEL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("mv_switchgear"), SWITCHGEAR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("grounding_bank"), GROUNDING_BANK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ground_detector"), GROUND_DETECTOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("breaker_relay_cabinet"), BREAKER_RELAY_CABINET_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("panel"), PANEL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("panel_gutter"), PANEL_GUTTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("safety_switch"), SAFETY_SWITCH_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("load_interrupter"), LOAD_INTERRUPTER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("transfer_switch"), TRANSFER_SWITCH_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("fuel_line"), FUEL_LINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rod_welder"), ROD_WELDER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("assembly_fixture"), ASSEMBLY_FIXTURE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("pellet_inspection"), PELLET_INSPECTION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rod_inspection"), ROD_INSPECTION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("scrap_oxidizer"), SCRAP_OXIDIZER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("hf_recovery_condenser"), HF_RECOVERY_CONDENSER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("ifba_coater"), IFBA_COATER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("helium_recovery_unit"), HELIUM_RECOVERY_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("reactor_vessel"), REACTOR_VESSEL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("reactor_console"), REACTOR_CONSOLE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("steam_generator"), STEAM_GENERATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("reactor_coolant_pump"), REACTOR_COOLANT_PUMP_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("cvcs_skid"), CVCS_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("aux_feed_pump"), AUX_FEED_PUMP_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("boron_line"), BORON_LINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("hp_turbine"), HP_TURBINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("rhr_heat_exchanger"), RHR_HX_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("refuelling_machine"), REFUELLING_MACHINE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("spent_fuel_pool"), SPENT_FUEL_POOL_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("containment_door"), CONTAINMENT_DOOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("containment_monitor"), CONTAINMENT_MONITOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("pressurizer_relief_tank"), RELIEF_TANK_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("cask_loading_station"), CASK_STATION_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("storage_module"), STORAGE_MODULE_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("new_fuel_inspection_stand"), INSPECTION_STAND_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("personnel_monitor"), PERSONNEL_MONITOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("natural_draft_tower"), NATURAL_DRAFT_TOWER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("main_condenser"), CONDENSER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("deaerator"), DEAERATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("hp_feedwater_heater"), HP_HEATER_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("circulating_water_pump"), CW_PUMP_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("turbine_generator"), TURBINE_GENERATOR_ENTITY);
		Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Wildcatter.id("genset_control_panel"), GENSET_CONTROL_PANEL_ENTITY);
	}

	/** Registers the block and its item. */
	private static void add(String name, Block block) {
		Registry.register(BuiltInRegistries.BLOCK, Wildcatter.id(name), block);
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Wildcatter.id(name));
		Item.Properties props = new Item.Properties().setId(itemKey).useBlockDescriptionPrefix();
		Item item = block instanceof dev.wildcatter.block.BranchCableBlock ? new BlockItem(block, props)   // one size: it is not a sized conductor
				: block instanceof CableBlock wire ? new ConductorItem(block, props, wire.voltage(), ConductorSize.Kind.WIRE)
				: block instanceof MultiCableBlock cable ? new ConductorItem(block, props, cable.voltage(), cable.busway() ? ConductorSize.Kind.BUSWAY : ConductorSize.Kind.CABLE)
				: block instanceof dev.wildcatter.block.FuelAssemblyBlock ? new dev.wildcatter.item.FuelAssemblyItem(block, props.stacksTo(1))
				: block instanceof dev.wildcatter.block.ResinTrailerBlock ? new dev.wildcatter.item.ResinTrailerItem(block, props.stacksTo(1))
				: block instanceof dev.wildcatter.multiblock.BigPart ? new dev.wildcatter.item.BigPartItem(block, props)
				: new BlockItem(block, props);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
	}
}
