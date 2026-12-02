package com.chaudieres.registry;

import com.chaudieres.ChaudieresMod;
import com.chaudieres.block.BalloonBlock;
import com.chaudieres.block.BigBalloonBlock;
import com.chaudieres.block.MixingValveBlock;
import com.chaudieres.block.SupervisionPanelBlock;
import com.chaudieres.block.BoilerBlock;
import com.chaudieres.block.BurnerBlock;
import com.chaudieres.block.CirculatorBlock;
import com.chaudieres.block.ElectricBurnerBlock;
import com.chaudieres.block.FillValveBlock;
import com.chaudieres.block.FlueBlock;
import com.chaudieres.block.HeatPumpBlock;
import com.chaudieres.block.SolarPanelBlock;
import com.chaudieres.block.OutdoorSensorBlock;
import com.chaudieres.block.PipeBlock;
import com.chaudieres.block.RadiatorBlock;
import com.chaudieres.block.ThermostatBlock;
import com.chaudieres.block.VesselBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ChaudieresMod.MODID);

    public static final DeferredBlock<BoilerBlock> BOILER = BLOCKS.registerBlock("boiler", BoilerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(BoilerBlock.LIT) ? 13 : 0));

    public static final DeferredBlock<PipeBlock.Supply> PIPE_SUPPLY = BLOCKS.registerBlock("pipe_supply",
            PipeBlock.Supply::new, pipeProperties(MapColor.COLOR_RED));

    public static final DeferredBlock<PipeBlock.Return> PIPE_RETURN = BLOCKS.registerBlock("pipe_return",
            PipeBlock.Return::new, pipeProperties(MapColor.COLOR_BLUE));

    public static final DeferredBlock<BurnerBlock> BURNER = BLOCKS.registerBlock("burner", BurnerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(BurnerBlock.LIT) ? 10 : 0));

    public static final DeferredBlock<ElectricBurnerBlock> ELECTRIC_BURNER = BLOCKS.registerBlock("electric_burner",
            ElectricBurnerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(ElectricBurnerBlock.LIT) ? 8 : 0));

    public static final DeferredBlock<BurnerBlock> CONDENSING_BURNER = BLOCKS.registerBlock("condensing_burner",
            BurnerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(BurnerBlock.LIT) ? 10 : 0));

    public static final DeferredBlock<HeatPumpBlock> HEAT_PUMP = BLOCKS.registerBlock("heat_pump",
            HeatPumpBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(HeatPumpBlock.LIT) ? 4 : 0));

    public static final DeferredBlock<SolarPanelBlock> SOLAR_PANEL = BLOCKS.registerBlock("solar_panel",
            SolarPanelBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(1.5f, 4.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion());

    public static final DeferredBlock<ThermostatBlock> THERMOSTAT = BLOCKS.registerBlock("thermostat",
            ThermostatBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(0.8f)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .noCollission());

    public static final DeferredBlock<VesselBlock> VESSEL = BLOCKS.registerBlock("vessel", VesselBlock::new,
            equipmentProperties());

    public static final DeferredBlock<CirculatorBlock> CIRCULATOR = BLOCKS.registerBlock("circulator",
            CirculatorBlock::new, equipmentProperties());

    public static final DeferredBlock<FillValveBlock> FILL_VALVE = BLOCKS.registerBlock("fill_valve",
            FillValveBlock::new, equipmentProperties());

    public static final DeferredBlock<BalloonBlock> BALLOON = BLOCKS.registerBlock("balloon", BalloonBlock::new,
            equipmentProperties());

    public static final DeferredBlock<RadiatorBlock> RADIATOR = BLOCKS.registerBlock("radiator", RadiatorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5f, 5.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion());

    public static final DeferredBlock<FlueBlock> FLUE = BLOCKS.registerBlock("flue", FlueBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5f, 5.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion());

    public static final DeferredBlock<OutdoorSensorBlock> OUTDOOR_SENSOR = BLOCKS.registerBlock("outdoor_sensor",
            OutdoorSensorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(0.8f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .noCollission());

    public static final DeferredBlock<PipeBlock.CollectorSupply> COLLECTOR_SUPPLY = BLOCKS.registerBlock(
            "collector_supply", PipeBlock.CollectorSupply::new, pipeProperties(MapColor.COLOR_RED));

    public static final DeferredBlock<PipeBlock.CollectorReturn> COLLECTOR_RETURN = BLOCKS.registerBlock(
            "collector_return", PipeBlock.CollectorReturn::new, pipeProperties(MapColor.COLOR_BLUE));

    public static final DeferredBlock<MixingValveBlock> MIXING_VALVE = BLOCKS.registerBlock("mixing_valve",
            MixingValveBlock::new, equipmentProperties());

    public static final DeferredBlock<BigBalloonBlock> BALLOON_LARGE = BLOCKS.registerBlock("balloon_large",
            BigBalloonBlock::new, equipmentProperties());

    public static final DeferredBlock<SupervisionPanelBlock> SUPERVISION_PANEL = BLOCKS.registerBlock(
            "supervision_panel", SupervisionPanelBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5f, 4.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .noCollission());

    private static BlockBehaviour.Properties pipeProperties(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(1.5f, 5.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.COPPER)
                .noOcclusion();
    }

    private static BlockBehaviour.Properties equipmentProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.5f, 5.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)
                .noOcclusion();
    }

    private ModBlocks() {}
}
