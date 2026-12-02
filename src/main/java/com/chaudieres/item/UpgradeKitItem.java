package com.chaudieres.item;

import net.minecraft.world.item.Item;

/** Kit d'amélioration : un clic droit sur la chaudière ou le brûleur correspondant monte son niveau (1 à 3). */
public class UpgradeKitItem extends Item {
    public enum Target { BOILER, BURNER }

    private final Target target;

    public UpgradeKitItem(Target target, Properties properties) {
        super(properties);
        this.target = target;
    }

    public Target getTarget() {
        return target;
    }
}
