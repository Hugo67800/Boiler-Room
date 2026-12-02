package com.chaudieres.registry;

import com.chaudieres.ChaudieresMod;
import com.chaudieres.item.ThermometerItem;
import com.chaudieres.item.UpgradeKitItem;
import com.chaudieres.item.WrenchItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ChaudieresMod.MODID);

    public static final DeferredItem<BlockItem> BOILER_ITEM = ITEMS.registerSimpleBlockItem("boiler", ModBlocks.BOILER);

    public static final DeferredItem<BlockItem> BURNER_ITEM = ITEMS.registerSimpleBlockItem("burner", ModBlocks.BURNER);
    public static final DeferredItem<BlockItem> ELECTRIC_BURNER_ITEM = ITEMS.registerSimpleBlockItem("electric_burner", ModBlocks.ELECTRIC_BURNER);
    public static final DeferredItem<BlockItem> THERMOSTAT_ITEM = ITEMS.registerSimpleBlockItem("thermostat", ModBlocks.THERMOSTAT);
    public static final DeferredItem<BlockItem> BALLOON_ITEM = ITEMS.registerSimpleBlockItem("balloon", ModBlocks.BALLOON);
    public static final DeferredItem<BlockItem> VESSEL_ITEM = ITEMS.registerSimpleBlockItem("vessel", ModBlocks.VESSEL);
    public static final DeferredItem<BlockItem> CIRCULATOR_ITEM = ITEMS.registerSimpleBlockItem("circulator", ModBlocks.CIRCULATOR);
    public static final DeferredItem<BlockItem> FILL_VALVE_ITEM = ITEMS.registerSimpleBlockItem("fill_valve", ModBlocks.FILL_VALVE);
    public static final DeferredItem<BlockItem> PIPE_SUPPLY_ITEM = ITEMS.registerSimpleBlockItem("pipe_supply", ModBlocks.PIPE_SUPPLY);
    public static final DeferredItem<BlockItem> PIPE_RETURN_ITEM = ITEMS.registerSimpleBlockItem("pipe_return", ModBlocks.PIPE_RETURN);
    public static final DeferredItem<BlockItem> RADIATOR_ITEM = ITEMS.registerSimpleBlockItem("radiator", ModBlocks.RADIATOR);

    public static final DeferredItem<BlockItem> FLUE_ITEM = ITEMS.registerSimpleBlockItem("flue", ModBlocks.FLUE);
    public static final DeferredItem<BlockItem> OUTDOOR_SENSOR_ITEM = ITEMS.registerSimpleBlockItem("outdoor_sensor", ModBlocks.OUTDOOR_SENSOR);

    public static final DeferredItem<BlockItem> COLLECTOR_SUPPLY_ITEM = ITEMS.registerSimpleBlockItem("collector_supply", ModBlocks.COLLECTOR_SUPPLY);
    public static final DeferredItem<BlockItem> COLLECTOR_RETURN_ITEM = ITEMS.registerSimpleBlockItem("collector_return", ModBlocks.COLLECTOR_RETURN);
    public static final DeferredItem<BlockItem> MIXING_VALVE_ITEM = ITEMS.registerSimpleBlockItem("mixing_valve", ModBlocks.MIXING_VALVE);
    public static final DeferredItem<BlockItem> BALLOON_LARGE_ITEM = ITEMS.registerSimpleBlockItem("balloon_large", ModBlocks.BALLOON_LARGE);
    public static final DeferredItem<BlockItem> SUPERVISION_PANEL_ITEM = ITEMS.registerSimpleBlockItem("supervision_panel", ModBlocks.SUPERVISION_PANEL);

    public static final DeferredItem<BlockItem> CONDENSING_BURNER_ITEM = ITEMS.registerSimpleBlockItem("condensing_burner", ModBlocks.CONDENSING_BURNER);
    public static final DeferredItem<BlockItem> HEAT_PUMP_ITEM = ITEMS.registerSimpleBlockItem("heat_pump", ModBlocks.HEAT_PUMP);
    public static final DeferredItem<BlockItem> SOLAR_PANEL_ITEM = ITEMS.registerSimpleBlockItem("solar_panel", ModBlocks.SOLAR_PANEL);

    public static final DeferredItem<UpgradeKitItem> BOILER_KIT = ITEMS.registerItem("boiler_kit",
            props -> new UpgradeKitItem(UpgradeKitItem.Target.BOILER, props), new Item.Properties());
    public static final DeferredItem<UpgradeKitItem> BURNER_KIT = ITEMS.registerItem("burner_kit",
            props -> new UpgradeKitItem(UpgradeKitItem.Target.BURNER, props), new Item.Properties());

    public static final DeferredItem<ThermometerItem> THERMOMETER = ITEMS.registerItem("thermometer",
            ThermometerItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<WrenchItem> WRENCH = ITEMS.registerItem("wrench",
            WrenchItem::new, new Item.Properties().stacksTo(1).durability(128));

    private ModItems() {}
}
