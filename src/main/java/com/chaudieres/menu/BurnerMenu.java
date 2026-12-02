package com.chaudieres.menu;

import com.chaudieres.block.entity.BurnerBlockEntity;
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
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Interface du brûleur : une case de combustible, état de la flamme, encrassement et rendement. */
public class BurnerMenu extends AbstractContainerMenu {
    public static final int FUEL_X = 44;
    public static final int FUEL_Y = 36;
    private static final int FUEL_SLOT = 0;
    private static final int PLAYER_START = 1;
    private static final int PLAYER_END = 37;

    private final ContainerData data;
    private final ContainerLevelAccess access;

    /** Constructeur côté client. */
    public BurnerMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new ItemStackHandler(1) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return BurnerBlockEntity.isFuel(stack);
            }
        }, new SimpleContainerData(BurnerBlockEntity.DATA_COUNT), ContainerLevelAccess.NULL);
    }

    /** Constructeur côté serveur. */
    public BurnerMenu(int containerId, Inventory playerInventory, IItemHandler fuel, ContainerData data,
                      ContainerLevelAccess access) {
        super(ModMenus.BURNER.get(), containerId);
        checkContainerDataCount(data, BurnerBlockEntity.DATA_COUNT);
        this.data = data;
        this.access = access;

        addSlot(new SlotItemHandler(fuel, 0, FUEL_X, FUEL_Y));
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

    public int getBurnTime() {
        return data.get(0);
    }

    public int getBurnTotal() {
        return data.get(1);
    }

    public int getSoot() {
        return data.get(2);
    }

    public int getEfficiency() {
        return data.get(3);
    }

    public int getTier() {
        return data.get(5);
    }

    /** État du conduit de fumée (0 = ok, 1 = aucun, 2 = bouché, 3 = trop court). */
    public int getDraft() {
        return data.get(6);
    }

    /** 0 = éteint, 1 = en marche, 2 = coupé par la redstone, 3 = pas de tirage. */
    public int getState() {
        return data.get(4);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index == FUEL_SLOT) {
                if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!BurnerBlockEntity.isFuel(stack) || !moveItemStackTo(stack, FUEL_SLOT, FUEL_SLOT + 1, false)) {
                boolean moved = index < 28
                        ? moveItemStackTo(stack, 28, PLAYER_END, false)
                        : moveItemStackTo(stack, PLAYER_START, 28, false);
                if (!moved) {
                    return ItemStack.EMPTY;
                }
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
        return stillValid(access, player, ModBlocks.BURNER.get());
    }
}
