package com.chaudieres.block.entity;

import com.chaudieres.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ballon d'eau chaude sanitaire : un vrai stockage.
 * - Il contient jusqu'à 200 L d'eau, chauffée par un serpentin relié au circuit.
 * - Chaque douche en consomme 40 L ; l'eau fraîche du réseau (20 °C) revient ensuite et se mélange,
 *   ce qui refroidit le ballon. Plus le ballon est plein et chaud, plus il peut enchaîner de douches.
 * - À l'arrêt, il perd lentement sa chaleur.
 */
public class BalloonBlockEntity extends BlockEntity {
    public static final int CAPACITY = 200;      // litres
    public static final int SHOWER_LITERS = 40;
    public static final int REFILL_PER_SECOND = 2;
    public static final float STANDBY_LOSS = 0.0008f; // pertes par seconde et par °C d'écart

    private float temperature = BoilerBlockEntity.AMBIENT;
    private int stock = CAPACITY;
    public static final int LARGE_CAPACITY = 500;
    private long nextShower = 0L;

    public BalloonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BALLOON.get(), pos, state);
        this.stock = capacityOf(state);
    }

    public static int capacityOf(BlockState state) {
        return state.is(com.chaudieres.registry.ModBlocks.BALLOON_LARGE.get()) ? LARGE_CAPACITY : CAPACITY;
    }

    public int capacity() {
        return capacityOf(getBlockState());
    }

    /** Le gros ballon a un échangeur plus puissant et se remplit plus vite. */
    public float exchangerFactor() {
        return capacity() > CAPACITY ? 2f : 1f;
    }

    public float getTemperature() {
        return temperature;
    }

    public int getStock() {
        return stock;
    }

    /** Inertie thermique : proportionnelle à la quantité d'eau stockée. */
    public float thermalMass() {
        return 1f + stock / 40f;
    }

    public void addHeat(float heat) {
        temperature += heat / thermalMass();
        setChanged();
    }

    public boolean canShower(long gameTime) {
        return gameTime >= nextShower;
    }

    /** Tire l'eau d'une douche. Retourne false s'il n'y a pas assez d'eau dans le ballon. */
    public boolean drawShower(long gameTime) {
        if (stock < SHOWER_LITERS) {
            return false;
        }
        stock -= SHOWER_LITERS;
        nextShower = gameTime + 100;
        setChanged();
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BalloonBlockEntity balloon) {
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        // arrivée d'eau fraîche du réseau : se mélange à l'eau stockée
        int capacity = balloon.capacity();
        if (balloon.stock < capacity) {
            int add = Math.min(balloon.exchangerFactor() > 1f ? REFILL_PER_SECOND * 2 : REFILL_PER_SECOND,
                    capacity - balloon.stock);
            balloon.temperature = (balloon.temperature * balloon.stock + BoilerBlockEntity.AMBIENT * add)
                    / (balloon.stock + add);
            balloon.stock += add;
            balloon.setChanged();
        }
        if (balloon.temperature > BoilerBlockEntity.AMBIENT) {
            float delta = balloon.temperature - BoilerBlockEntity.AMBIENT;
            balloon.temperature = Math.max(BoilerBlockEntity.AMBIENT, balloon.temperature - STANDBY_LOSS * delta);
            balloon.setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Temperature", temperature);
        tag.putInt("Stock", stock);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : BoilerBlockEntity.AMBIENT;
        stock = tag.contains("Stock") ? Math.min(capacity(), tag.getInt("Stock")) : capacity();
    }
}
