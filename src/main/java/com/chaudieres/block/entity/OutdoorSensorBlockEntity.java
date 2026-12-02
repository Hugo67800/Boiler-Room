package com.chaudieres.block.entity;

import com.chaudieres.block.OutdoorSensorBlock;
import com.chaudieres.registry.ModBlockEntities;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sonde extérieure : mesure la température dehors (climat du biome, jour/nuit, pluie, altitude).
 * Elle doit être posée à l'air libre. La chaudière la plus proche (à moins de 32 blocs) l'utilise pour sa loi d'eau.
 */
public class OutdoorSensorBlockEntity extends BlockEntity {
    public static final int RANGE = 32;
    private static final Map<Level, Set<BlockPos>> SENSORS = new WeakHashMap<>();

    private float outdoor = Float.NaN;
    private boolean outside = false;

    public OutdoorSensorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.OUTDOOR_SENSOR.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            synchronized (SENSORS) {
                SENSORS.computeIfAbsent(level, l -> new HashSet<>()).add(worldPosition);
            }
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) {
            synchronized (SENSORS) {
                Set<BlockPos> set = SENSORS.get(level);
                if (set != null) {
                    set.remove(worldPosition);
                }
            }
        }
        super.setRemoved();
    }

    /** Sonde valide (à l'air libre) la plus proche, ou null. */
    public static OutdoorSensorBlockEntity findNearest(Level level, BlockPos from) {
        Set<BlockPos> copy;
        synchronized (SENSORS) {
            Set<BlockPos> set = SENSORS.get(level);
            if (set == null || set.isEmpty()) {
                return null;
            }
            copy = new HashSet<>(set);
        }
        OutdoorSensorBlockEntity best = null;
        double bestDistance = (double) RANGE * RANGE;
        for (BlockPos candidate : copy) {
            double distance = candidate.distSqr(from);
            if (distance > bestDistance) {
                continue;
            }
            if (level.getBlockEntity(candidate) instanceof OutdoorSensorBlockEntity sensor
                    && sensor.outside && !Float.isNaN(sensor.outdoor)) {
                best = sensor;
                bestDistance = distance;
            }
        }
        return best;
    }

    public float getOutdoor() {
        return outdoor;
    }

    public boolean isOutside() {
        return outside;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OutdoorSensorBlockEntity sensor) {
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        sensor.measure(level, pos, state);
    }

    private void measure(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(OutdoorSensorBlock.FACING);
        BlockPos front = pos.relative(facing);
        outside = level.getBrightness(LightLayer.SKY, front) >= 8 || level.canSeeSky(pos.above());

        float target = 8f + level.getBiome(pos).value().getBaseTemperature() * 10f;
        double dayAngle = ((level.getDayTime() % 24000L) - 6000L) / 24000.0 * 2.0 * Math.PI;
        target += (float) (3.0 * Math.cos(dayAngle));                  // +3 °C à midi, -3 °C à minuit
        if (level.isRaining()) {
            target -= level.isThundering() ? 4f : 3f;
        }
        target -= (pos.getY() - 64) * 0.02f;                          // plus froid en altitude
        outdoor = Float.isNaN(outdoor) ? target : outdoor + (target - outdoor) * 0.1f; // inertie de la sonde
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!Float.isNaN(outdoor)) {
            tag.putFloat("Outdoor", outdoor);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        outdoor = tag.contains("Outdoor") ? tag.getFloat("Outdoor") : Float.NaN;
    }
}
