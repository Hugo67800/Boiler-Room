package com.chaudieres.registry;

import com.chaudieres.ChaudieresMod;
import com.chaudieres.block.entity.BalloonBlockEntity;
import com.chaudieres.block.entity.BoilerBlockEntity;
import com.chaudieres.block.entity.BurnerBlockEntity;
import com.chaudieres.block.entity.ElectricBurnerBlockEntity;
import com.chaudieres.block.entity.HeatPumpBlockEntity;
import com.chaudieres.block.entity.OutdoorSensorBlockEntity;
import com.chaudieres.block.entity.RadiatorBlockEntity;
import com.chaudieres.block.entity.ThermostatBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, ChaudieresMod.MODID);

    public static final Supplier<BlockEntityType<BoilerBlockEntity>> BOILER = BLOCK_ENTITIES.register("boiler",
            () -> BlockEntityType.Builder.of(BoilerBlockEntity::new, ModBlocks.BOILER.get()).build(null));

    public static final Supplier<BlockEntityType<RadiatorBlockEntity>> RADIATOR = BLOCK_ENTITIES.register("radiator",
            () -> BlockEntityType.Builder.of(RadiatorBlockEntity::new, ModBlocks.RADIATOR.get()).build(null));

    public static final Supplier<BlockEntityType<BurnerBlockEntity>> BURNER = BLOCK_ENTITIES.register("burner",
            () -> BlockEntityType.Builder.of(BurnerBlockEntity::new, ModBlocks.BURNER.get(),
                    ModBlocks.CONDENSING_BURNER.get()).build(null));

    public static final Supplier<BlockEntityType<BalloonBlockEntity>> BALLOON = BLOCK_ENTITIES.register("balloon",
            () -> BlockEntityType.Builder.of(BalloonBlockEntity::new, ModBlocks.BALLOON.get(), ModBlocks.BALLOON_LARGE.get()).build(null));

    public static final Supplier<BlockEntityType<ElectricBurnerBlockEntity>> ELECTRIC_BURNER =
            BLOCK_ENTITIES.register("electric_burner", () -> BlockEntityType.Builder
                    .of(ElectricBurnerBlockEntity::new, ModBlocks.ELECTRIC_BURNER.get()).build(null));

    public static final Supplier<BlockEntityType<ThermostatBlockEntity>> THERMOSTAT = BLOCK_ENTITIES.register(
            "thermostat", () -> BlockEntityType.Builder.of(ThermostatBlockEntity::new, ModBlocks.THERMOSTAT.get())
                    .build(null));

    public static final Supplier<BlockEntityType<OutdoorSensorBlockEntity>> OUTDOOR_SENSOR = BLOCK_ENTITIES.register(
            "outdoor_sensor", () -> BlockEntityType.Builder
                    .of(OutdoorSensorBlockEntity::new, ModBlocks.OUTDOOR_SENSOR.get()).build(null));

    public static final Supplier<BlockEntityType<HeatPumpBlockEntity>> HEAT_PUMP =
            BLOCK_ENTITIES.register("heat_pump", () -> BlockEntityType.Builder
                    .of(HeatPumpBlockEntity::new, ModBlocks.HEAT_PUMP.get()).build(null));

    private ModBlockEntities() {}
}
