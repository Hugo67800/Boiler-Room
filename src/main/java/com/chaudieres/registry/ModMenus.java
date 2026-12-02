package com.chaudieres.registry;

import com.chaudieres.ChaudieresMod;
import com.chaudieres.menu.BoilerMenu;
import com.chaudieres.menu.BurnerMenu;
import com.chaudieres.menu.SupervisionMenu;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, ChaudieresMod.MODID);

    public static final Supplier<MenuType<BoilerMenu>> BOILER = MENUS.register("boiler",
            () -> new MenuType<>(BoilerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final Supplier<MenuType<BurnerMenu>> BURNER = MENUS.register("burner",
            () -> new MenuType<>(BurnerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final Supplier<MenuType<SupervisionMenu>> SUPERVISION = MENUS.register("supervision",
            () -> new MenuType<>(SupervisionMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {}
}
