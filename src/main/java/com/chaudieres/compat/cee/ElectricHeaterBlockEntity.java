package com.chaudieres.compat.cee;

import com.chaudieres.block.entity.HeatSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Résistance de chaudière électrique : 6 kW sous 240 V (R = U²/P = 9,6 Ω, soit 25 A, comme un vrai élément
 * monophasé). La puissance reçue vaut P = U² / R : à 170 V on n'a que la moitié, à 120 V le quart.
 * L'élément monte en température et refroidit progressivement (inertie). Au-delà de 240 V il ne donne pas plus
 * de chaleur à la chaudière (limité par son thermostat de sécurité) mais consomme davantage.
 * La chaudière voisine n'en profite que lorsque son aquastat demande de la chaleur ; sinon l'énergie est dissipée.
 */
public class ElectricHeaterBlockEntity extends BlockEntity implements HeatSource {
    public static final double NOMINAL_VOLTAGE = 240.0;
    public static final double NOMINAL_POWER = 6000.0; // W à 240 V
    public static final double RESISTANCE = NOMINAL_VOLTAGE * NOMINAL_VOLTAGE / NOMINAL_POWER; // 9,6 Ω
    public static final float POWER = 0.65f;      // puissance thermique donnée à la chaudière à chaleur maximale
    private static final float LIT_ON = 0.1f;
    private static final float LIT_OFF = 0.05f;

    private volatile float voltage = 0f;
    private volatile float heat = 0f;

    public ElectricHeaterBlockEntity(BlockPos pos, BlockState state) {
        super(CeeCompat.ELECTRIC_HEATER_BE.get(), pos, state);
    }

    public float getHeat() {
        return heat;
    }

    public float getVoltage() {
        return voltage;
    }

    /** Appelé à chaque tick de simulation avec la tension aux bornes. */
    public void setVoltage(float newVoltage) {
        voltage = newVoltage;
        float power = (float) (newVoltage * newVoltage / RESISTANCE);
        // température de l'élément : tend vers P / P_nominale (1 = pleine puissance à 240 V), avec de l'inertie
        float target = Mth.clamp(power / (float) NOMINAL_POWER, 0f, 1f);
        heat = Mth.clamp(heat + (target - heat) * 0.02f, 0f, 1f);
    }

    @Override
    public float burn(Level level, BlockPos pos, boolean wanted) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(ElectricHeaterBlock.LIT)) {
            boolean lit = state.getValue(ElectricHeaterBlock.LIT);
            boolean shouldBeLit = lit ? heat > LIT_OFF : heat >= LIT_ON;
            if (shouldBeLit != lit) {
                level.setBlock(pos, state.setValue(ElectricHeaterBlock.LIT, shouldBeLit), Block.UPDATE_ALL);
            }
        }
        return wanted ? heat * POWER : 0f;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Heat", heat);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        heat = tag.getFloat("Heat");
    }
}
