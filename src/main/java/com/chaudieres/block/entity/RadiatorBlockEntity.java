package com.chaudieres.block.entity;

import com.chaudieres.block.RadiatorBlock;
import com.chaudieres.registry.ModBlockEntities;
import com.chaudieres.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Radiateur : reçoit la température de l'eau de la chaudière (mise à jour toutes les secondes).
 * Sans nouvelle mise à jour pendant 3 secondes, il refroidit d'un coup.
 * Chaud (>= 50 °C) : supprime le gel des joueurs proches et fait fondre la neige et la glace autour.
 */
public class RadiatorBlockEntity extends BlockEntity {
    public static final float HOT_THRESHOLD = 50f;
    private static final long TIMEOUT_TICKS = 60;

    private float heat = BoilerBlockEntity.AMBIENT;
    public static final int MAX_SETTING = 5;

    private int setting = MAX_SETTING; // réglage de la vanne thermostatique (0 = fermée, 5 = grande ouverte)
    private long lastHeatTime = Long.MIN_VALUE / 2;

    public RadiatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RADIATOR.get(), pos, state);
    }

    public float getHeat() {
        return heat;
    }

    public int getSetting() {
        return setting;
    }

    public void setSetting(int value) {
        setting = Mth.clamp(value, 0, MAX_SETTING);
        setChanged();
    }

    public void setHeat(float newHeat, long gameTime) {
        this.heat = newHeat;
        this.lastHeatTime = gameTime;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RadiatorBlockEntity radiator) {
        radiator.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        long time = level.getGameTime();
        if (time % 10 != 0) {
            return;
        }

        if (heat > BoilerBlockEntity.AMBIENT && time - lastHeatTime > TIMEOUT_TICKS) {
            heat = BoilerBlockEntity.AMBIENT;
            setChanged();
        }

        boolean hot = heat >= HOT_THRESHOLD;
        if (hot != state.getValue(RadiatorBlock.HOT)) {
            level.setBlock(pos, state.setValue(RadiatorBlock.HOT, hot), Block.UPDATE_ALL);
        }
        if (!hot) {
            return;
        }

        // Plus l'eau est chaude, plus le rayon de chauffe est grand (3 à 7 blocs)
        float radius = Mth.clamp(3f + (heat - HOT_THRESHOLD) / 15f, 3f, 7f);
        AABB area = new AABB(pos).inflate(radius);
        for (Player player : level.getEntitiesOfClass(Player.class, area)) {
            if (player.getTicksFrozen() > 0) {
                player.setTicksFrozen(0);
            }
            if (time % 20 == 0) {
                player.addEffect(new MobEffectInstance(ModEffects.WARMTH, 100, 0, true, true));
            }
        }

        if (time % 40 == 0) {
            meltAround(level, pos);
        }
        if (time % 20 == 0 && level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                    1, 0.25, 0.0, 0.25, 0.01);
        }
    }

    private void meltAround(Level level, BlockPos origin) {
        RandomSource random = level.random;
        for (int i = 0; i < 6; i++) {
            BlockPos target = origin.offset(random.nextInt(7) - 3, random.nextInt(5) - 2, random.nextInt(7) - 3);
            BlockState targetState = level.getBlockState(target);
            if (targetState.is(Blocks.SNOW)) {
                level.removeBlock(target, false);
            } else if (targetState.is(Blocks.ICE)) {
                level.setBlockAndUpdate(target, Blocks.WATER.defaultBlockState());
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Heat", heat);
        tag.putInt("Setting", setting);
        tag.putLong("LastHeatTime", lastHeatTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        setting = tag.contains("Setting") ? Mth.clamp(tag.getInt("Setting"), 0, MAX_SETTING) : MAX_SETTING;
        heat = tag.contains("Heat") ? tag.getFloat("Heat") : BoilerBlockEntity.AMBIENT;
        lastHeatTime = tag.contains("LastHeatTime") ? tag.getLong("LastHeatTime") : Long.MIN_VALUE / 2;
    }
}
