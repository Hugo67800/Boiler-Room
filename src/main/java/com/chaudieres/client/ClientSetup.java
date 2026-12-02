package com.chaudieres.client;

import com.chaudieres.ChaudieresMod;
import com.chaudieres.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = ChaudieresMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.BOILER.get(), BoilerScreen::new);
        event.register(ModMenus.BURNER.get(), BurnerScreen::new);
        event.register(ModMenus.SUPERVISION.get(), SupervisionScreen::new);
    }
}
