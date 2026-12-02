package com.chaudieres.registry;

import com.chaudieres.ChaudieresMod;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ChaudieresMod.MODID);

    public static final Supplier<CreativeModeTab> CHAUFFERIE = TABS.register("chaufferie",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.chaudieres"))
                    .icon(() -> new ItemStack(ModItems.BOILER_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.BOILER_ITEM.get());
                        output.accept(ModItems.BURNER_ITEM.get());
                        output.accept(ModItems.ELECTRIC_BURNER_ITEM.get());
                        output.accept(ModItems.CONDENSING_BURNER_ITEM.get());
                        output.accept(ModItems.HEAT_PUMP_ITEM.get());
                        output.accept(ModItems.SOLAR_PANEL_ITEM.get());
                        output.accept(ModItems.BALLOON_ITEM.get());
                        output.accept(ModItems.BALLOON_LARGE_ITEM.get());
                        output.accept(ModItems.SUPERVISION_PANEL_ITEM.get());
                        output.accept(ModItems.MIXING_VALVE_ITEM.get());
                        output.accept(ModItems.COLLECTOR_SUPPLY_ITEM.get());
                        output.accept(ModItems.COLLECTOR_RETURN_ITEM.get());
                        output.accept(ModItems.THERMOSTAT_ITEM.get());
                        output.accept(ModItems.OUTDOOR_SENSOR_ITEM.get());
                        output.accept(ModItems.FLUE_ITEM.get());
                        output.accept(ModItems.VESSEL_ITEM.get());
                        output.accept(ModItems.CIRCULATOR_ITEM.get());
                        output.accept(ModItems.FILL_VALVE_ITEM.get());
                        output.accept(ModItems.PIPE_SUPPLY_ITEM.get());
                        output.accept(ModItems.PIPE_RETURN_ITEM.get());
                        output.accept(ModItems.RADIATOR_ITEM.get());
                        output.accept(ModItems.BOILER_KIT.get());
                        output.accept(ModItems.BURNER_KIT.get());
                        output.accept(ModItems.THERMOMETER.get());
                        output.accept(ModItems.WRENCH.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
