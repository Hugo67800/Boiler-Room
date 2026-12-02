package com.chaudieres.menu;

import com.chaudieres.block.entity.BoilerBlockEntity;
import com.chaudieres.registry.ModBlocks;
import com.chaudieres.registry.ModMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Interface de la chaudière : instruments et consigne d'aquastat (pas d'inventaire de combustible). */
public class BoilerMenu extends AbstractContainerMenu {
    public static final int BUTTON_LOWER = 0;
    public static final int BUTTON_RAISE = 1;
    private static final int SETPOINT_STEP = 5;

    private final ContainerData data;
    private final ContainerLevelAccess access;
    private final BoilerBlockEntity boiler; // null côté client

    /** Constructeur côté client. */
    public BoilerMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainerData(BoilerBlockEntity.DATA_COUNT),
                ContainerLevelAccess.NULL, null);
    }

    /** Constructeur côté serveur. */
    public BoilerMenu(int containerId, Inventory playerInventory, ContainerData data, ContainerLevelAccess access,
                      BoilerBlockEntity boiler) {
        super(ModMenus.BOILER.get(), containerId);
        checkContainerDataCount(data, BoilerBlockEntity.DATA_COUNT);
        this.data = data;
        this.access = access;
        this.boiler = boiler;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }

        addDataSlots(data);
    }

    public int getTemperature() {
        return data.get(0);
    }

    /** Pression relative, en bar. */
    public float getPressure() {
        return data.get(1) / 100f;
    }

    public int getWater() {
        return data.get(2);
    }

    public int getCapacity() {
        return Math.max(1, data.get(3));
    }

    public int getValveWear() {
        return data.get(4);
    }

    public int getRadiators() {
        return data.get(5);
    }

    public int getSetpoint() {
        return data.get(6);
    }

    public boolean isBurnerFiring() {
        return (data.get(7) & 1) != 0;
    }

    public boolean isPumpRunning() {
        return (data.get(7) & 2) != 0;
    }

    public boolean isCalling() {
        return (data.get(7) & 4) != 0;
    }

    public boolean isValveOpen() {
        return (data.get(7) & 8) != 0;
    }

    public int getVessels() {
        return data.get(8);
    }

    public int getPumps() {
        return data.get(9);
    }

    public int getBalloons() {
        return data.get(10);
    }

    public int getTier() {
        return data.get(12);
    }

    /** Consigne réellement appliquée (loi d'eau si une sonde extérieure est présente). */
    public int getEffectiveSetpoint() {
        return data.get(13);
    }

    public boolean hasOutdoor() {
        return data.get(14) != 0;
    }

    public int getOutdoor() {
        return data.get(14) - 100;
    }

    public int getAirPercent() {
        return data.get(11);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (boiler == null) {
            return false;
        }
        if (id == BUTTON_LOWER) {
            boiler.adjustSetpoint(-SETPOINT_STEP);
            return true;
        }
        if (id == BUTTON_RAISE) {
            boiler.adjustSetpoint(SETPOINT_STEP);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            boolean moved = index < 27
                    ? moveItemStackTo(stack, 27, 36, false)
                    : moveItemStackTo(stack, 0, 27, false);
            if (!moved) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.BOILER.get());
    }
}
