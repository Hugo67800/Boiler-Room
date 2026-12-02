package com.chaudieres;

import com.chaudieres.registry.ModBlockEntities;
import com.chaudieres.registry.ModBlocks;
import com.chaudieres.registry.ModCreativeTabs;
import com.chaudieres.registry.ModEffects;
import com.chaudieres.registry.ModItems;
import com.chaudieres.registry.ModMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ChaudieresMod.MODID)
public class ChaudieresMod {
    public static final String MODID = "chaudieres";
    private static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public ChaudieresMod(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);

        modEventBus.addListener(this::registerCapabilities);

        // Intégration facultative de Create: Electro Energetics (chargée seulement si le mod est présent)
        if (ModList.get().isLoaded("electroenergetics")) {
            try {
                Class.forName("com.chaudieres.compat.cee.CeeCompat").getMethod("init", IEventBus.class)
                        .invoke(null, modEventBus);
                LOGGER.info("Electro Energetics détecté : résistance chauffante activée.");
            } catch (ClassNotFoundException e) {
                LOGGER.warn("Electro Energetics détecté, mais ce build n'inclut pas l'intégration (cee=false).");
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.error("Impossible d'activer l'intégration d'Electro Energetics", e);
            }
        }
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Permet aux entonnoirs d'alimenter le brûleur en combustible
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.BURNER.get(),
                (burner, side) -> burner.getInventory());
        // Brûleur électrique : énergie FE (compatible Create: Electro Energetics via son FE Converter, etc.)
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.ELECTRIC_BURNER.get(),
                (burner, side) -> burner.getEnergy());
        // Pompe à chaleur : énergie FE
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.HEAT_PUMP.get(),
                (pump, side) -> pump.getEnergy());
    }
}
