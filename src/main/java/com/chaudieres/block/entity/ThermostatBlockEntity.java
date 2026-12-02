package com.chaudieres.block.entity;

import com.chaudieres.block.ThermostatBlock;
import com.chaudieres.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thermostat d'ambiance : estime la température de la pièce (climat du biome + radiateurs chauds à moins de
 * 7 blocs, murs ignorés) et émet un signal de redstone quand la consigne est atteinte.
 * Collé contre un circulateur, il l'arrête quand il fait assez chaud ; sinon, relie-les avec de la redstone.
 */
public class ThermostatBlockEntity extends BlockEntity {
    public static final int MIN_SETPOINT = 10;
    public static final int MAX_SETPOINT = 30;
    private static final int RADIUS = 7;
    private static final float HYSTERESIS = 1f;

    private int setpoint = 20;
    private float roomTemp = Float.NaN;

    public ThermostatBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.THERMOSTAT.get(), pos, state);
    }

    public int getSetpoint() {
        return setpoint;
    }

    public void adjustSetpoint(int delta) {
        setpoint = Mth.clamp(setpoint + delta, MIN_SETPOINT, MAX_SETPOINT);
        setChanged();
    }

    public float getRoomTemp() {
        return Float.isNaN(roomTemp) ? BoilerBlockEntity.AMBIENT : roomTemp;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ThermostatBlockEntity thermostat) {
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        thermostat.update(level, pos, state);
    }

    private void update(Level level, BlockPos pos, BlockState state) {
        float base = 8f + level.getBiome(pos).value().getBaseTemperature() * 10f;
        float target = base;
        for (BlockPos other : BlockPos.betweenClosed(pos.offset(-RADIUS, -3, -RADIUS), pos.offset(RADIUS, 3, RADIUS))) {
            if (level.getBlockEntity(other) instanceof RadiatorBlockEntity radiator) {
                double distance = Math.sqrt(other.distSqr(pos));
                if (distance <= RADIUS + 1.5) {
                    float excess = Math.max(0f, radiator.getHeat() - BoilerBlockEntity.AMBIENT);
                    target += (float) (excess * 0.08 * (1.0 - distance / (RADIUS + 1.5)));
                }
            }
        }
        if (Float.isNaN(roomTemp)) {
            roomTemp = base;
        }
        roomTemp += (target - roomTemp) * 0.15f; // inertie de la pièce

        boolean powered = state.getValue(ThermostatBlock.POWERED);
        boolean wantPowered = powered ? roomTemp >= setpoint - HYSTERESIS : roomTemp >= setpoint;
        if (wantPowered != powered) {
            level.setBlock(pos, state.setValue(ThermostatBlock.POWERED, wantPowered), Block.UPDATE_ALL);
        }
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Setpoint", setpoint);
        if (!Float.isNaN(roomTemp)) {
            tag.putFloat("Room", roomTemp);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        setpoint = tag.contains("Setpoint") ? Mth.clamp(tag.getInt("Setpoint"), MIN_SETPOINT, MAX_SETPOINT) : 20;
        roomTemp = tag.contains("Room") ? tag.getFloat("Room") : Float.NaN;
    }
}
