package com.chaudieres.compat.cee;

import com.chaudieres.ChaudieresMod;
import com.chaudieres.registry.ModCreativeTabs;
import com.george_vi.electroenergetics.CEERegistries;
import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Intégration native de « Create: Electro Energetics » : ajoute la résistance chauffante des chaufferies.
 * Cette classe n'est chargée que si le mod electroenergetics est présent (voir ChaudieresMod).
 */
public final class CeeCompat {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ChaudieresMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ChaudieresMod.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, ChaudieresMod.MODID);
    private static final DeferredRegister<SimulatedDeviceType<?>> DEVICES =
            DeferredRegister.create(CEERegistries.SIMULATED_DEVICE_TYPE, ChaudieresMod.MODID);

    public static final DeferredBlock<ElectricHeaterBlock> ELECTRIC_HEATER = BLOCKS.registerBlock("electric_heater",
            ElectricHeaterBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f, 6.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(ElectricHeaterBlock.LIT) ? 8 : 0));

    public static final DeferredItem<BlockItem> ELECTRIC_HEATER_ITEM =
            ITEMS.registerSimpleBlockItem("electric_heater", ELECTRIC_HEATER);

    public static final Supplier<BlockEntityType<ElectricHeaterBlockEntity>> ELECTRIC_HEATER_BE =
            BLOCK_ENTITIES.register("electric_heater", () -> BlockEntityType.Builder
                    .of(ElectricHeaterBlockEntity::new, ELECTRIC_HEATER.get()).build(null));

    public static final DeferredHolder<SimulatedDeviceType<?>, SimulatedDeviceType<ElectricHeaterDevice>> ELECTRIC_HEATER_DEVICE =
            DEVICES.register("electric_heater", () -> new SimulatedDeviceType<>(
                    ResourceLocation.fromNamespaceAndPath(ChaudieresMod.MODID, "electric_heater"),
                    (type, level, pos, sd) -> new ElectricHeaterDevice(level, pos, sd, type)));

    private CeeCompat() {}

    /** Appelée par réflexion depuis ChaudieresMod quand electroenergetics est installé. */
    public static void init(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        DEVICES.register(modEventBus);
        modEventBus.addListener(CeeCompat::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTab() == ModCreativeTabs.CHAUFFERIE.get()) {
            event.accept(ELECTRIC_HEATER_ITEM.get());
        }
    }
}
