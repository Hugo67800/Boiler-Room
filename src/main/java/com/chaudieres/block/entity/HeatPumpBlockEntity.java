package com.chaudieres.block.entity;

import com.chaudieres.block.HeatPumpBlock;
import com.chaudieres.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;

/**
 * Pompe à chaleur air/eau, alimentée en FE. Elle déplace de la chaleur de l'air extérieur vers l'eau : elle fournit
 * COP fois plus de chaleur que l'énergie électrique consommée. Le COP vaut environ 45 % du COP idéal de Carnot : il
 * baisse quand il fait froid dehors et quand l'eau est chaude. Elle ne chauffe pas au-delà de 62 °C et s'arrête sous
 * -15 °C dehors. Le compresseur ne peut pas redémarrer pendant 5 s après un arrêt.
 */
public class HeatPumpBlockEntity extends BlockEntity implements HeatSource {
    public static final int ENERGY_PER_TICK = 16;
    public static final int CAPACITY = 20000;
    public static final int MAX_RECEIVE = 2000;
    public static final float POWER_PER_FE = 0.0125f; // même conversion que le brûleur électrique (40 FE = 0,5)
    public static final float MAX_SUPPLY = 62f;
    public static final float MIN_OUTDOOR = -15f;
    public static final int LOCKOUT_TICKS = 100;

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
    private float boilerTemp = 20f;
    private float outdoor = 10f;
    private float cop = 0f;
    private long lockUntil = 0L;

    public HeatPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEAT_PUMP.get(), pos, state);
    }

    public EnergyStorage getEnergy() {
        return buffer;
    }

    public float getCop() {
        return cop;
    }

    public float getOutdoor() {
        return outdoor;
    }

    @Override
    public void setBoilerTemperature(float temperature) {
        boilerTemp = temperature;
    }

    private void refreshOutdoor(Level level, BlockPos pos) {
        OutdoorSensorBlockEntity sensor = OutdoorSensorBlockEntity.findNearest(level, pos);
        outdoor = sensor != null ? sensor.getOutdoor()
                : 8f + level.getBiome(pos).value().getBaseTemperature() * 10f;
    }

    private float computeCop() {
        if (outdoor < MIN_OUTDOOR || boilerTemp >= MAX_SUPPLY) {
            return 0f;
        }
        float supplyK = boilerTemp + 5f + 273.15f;
        float outdoorK = outdoor + 273.15f;
        float carnot = supplyK / Math.max(10f, supplyK - outdoorK);
        float value = 0.45f * carnot;
        if (outdoor < 5f) {
            value *= 0.9f; // dégivrage
        }
        return Mth.clamp(value, 1.2f, 5f);
    }

    @Override
    public float burn(Level level, BlockPos pos, boolean wanted) {
        long time = level.getGameTime();
        if (time % 20 == 0) {
            refreshOutdoor(level, pos);
        }
        cop = computeCop();
        boolean can = wanted && cop > 0f && !level.hasNeighborSignal(pos) && time >= lockUntil;
        boolean now = can && buffer.tryDraw(ENERGY_PER_TICK);
        if (firing && !now) {
            lockUntil = time + LOCKOUT_TICKS;
        }
        if (now != firing) {
            firing = now;
            BlockState state = level.getBlockState(pos);
            if (state.hasProperty(HeatPumpBlock.LIT) && state.getValue(HeatPumpBlock.LIT) != now) {
                level.setBlock(pos, state.setValue(HeatPumpBlock.LIT, now), Block.UPDATE_ALL);
            }
        }
        if (now) {
            setChanged();
        }
        return now ? ENERGY_PER_TICK * POWER_PER_FE * cop : 0f;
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
