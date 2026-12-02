package com.chaudieres.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Panneau solaire thermique : se raccorde aux tuyaux de départ et de retour, comme un radiateur. Il chauffe l'eau du
 * circuit avec le soleil (à l'air libre, de jour, moins par temps de pluie). Il faut un circulateur et son rendement
 * baisse quand l'eau est déjà chaude.
 */
public class SolarPanelBlock extends Block {
    public static final float POWER = 0.22f; // par tick au plein soleil (environ 2,2 kW)
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 5, 16);

    public SolarPanelBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Puissance captée par ce panneau à cet instant (avant le rendement lié à la température de l'eau). */
    public static float output(Level level, BlockPos pos) {
        if (!level.canSeeSky(pos.above())) {
            return 0f;
        }
        double angle = ((level.getDayTime() % 24000L) - 6000L) / 24000.0 * 2.0 * Math.PI;
        float sun = (float) Math.max(0.0, Math.cos(angle)); // 1 à midi, 0 la nuit
        if (level.isThundering()) {
            sun *= 0.1f;
        } else if (level.isRaining()) {
            sun *= 0.25f;
        }
        return POWER * sun;
    }
}
