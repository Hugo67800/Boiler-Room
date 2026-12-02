package com.chaudieres.block.entity;

import com.chaudieres.block.ElectricBurnerBlock;
import com.chaudieres.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;

/**
 * Brûleur électrique : alimenté en énergie Forge Energy (FE), le standard de NeoForge. Il se branche donc sur
 * n'importe quel mod d'énergie compatible, y compris Create: Electro Energetics via son bloc « FE Converter ».
 * Pas de combustible ni de suie, rendement parfait. Un signal de redstone le coupe.
 */
public class ElectricBurnerBlockEntity extends BlockEntity implements HeatSource {
    public static final float POWER = 0.5f;
    public static final int ENERGY_PER_TICK = 40;     // FE consommés par tick pendant la chauffe
    public static final int CAPACITY = 20000;         // FE stockés au maximum
    public static final int MAX_RECEIVE = 2000;       // FE acceptés par tick

    /** Réserve d'énergie : se remplit depuis l'extérieur, ne se vide que par la chauffe. */
    public static final class Buffer extends EnergyStorage {
        public Buffer() {
            super(CAPACITY, MAX_RECEIVE, 0);
        }

        boolean tryDraw(int amount) {
            if (energy < amount) {
                return false;
            }
            energy -= amount;
            return true;
        }
    }

    private final Buffer buffer = new Buffer();
    private boolean firing = false;

    public ElectricBurnerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRIC_BURNER.get(), pos, state);
    }

    public EnergyStorage getEnergy() {
        return buffer;
    }

    @Override
    public float burn(Level level, BlockPos pos, boolean wanted) {
        boolean now = wanted && !level.hasNeighborSignal(pos) && buffer.tryDraw(ENERGY_PER_TICK);
        if (now != firing) {
            firing = now;
            BlockState state = level.getBlockState(pos);
            if (state.hasProperty(ElectricBurnerBlock.LIT) && state.getValue(ElectricBurnerBlock.LIT) != now) {
                level.setBlock(pos, state.setValue(ElectricBurnerBlock.LIT, now), Block.UPDATE_ALL);
            }
        }
        if (now) {
            setChanged();
        }
        return now ? POWER : 0f;
    }

    public boolean isFiring() {
        return firing;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Energy", buffer.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Tag energy = tag.get("Energy");
        if (energy != null) {
            buffer.deserializeNBT(registries, energy);
        }
    }
}
