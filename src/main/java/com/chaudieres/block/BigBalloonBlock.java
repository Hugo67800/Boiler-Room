package com.chaudieres.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;

/** Gros ballon d'eau chaude sanitaire (500 L, échangeur plus puissant) pour un immeuble. */
public class BigBalloonBlock extends BalloonBlock {
    public static final MapCodec<BigBalloonBlock> CODEC = simpleCodec(BigBalloonBlock::new);

    public BigBalloonBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
