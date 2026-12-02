package com.chaudieres.block;

import com.chaudieres.block.entity.BalloonBlockEntity;
import com.chaudieres.item.ThermometerItem;
import com.chaudieres.registry.ModBlockEntities;
import com.chaudieres.registry.ModEffects;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ballon d'eau chaude sanitaire. Clic droit : douche chaude (régénération) s'il est assez chaud. */
public class BalloonBlock extends BaseEntityBlock {
    public static final MapCodec<BalloonBlock> CODEC = simpleCodec(BalloonBlock::new);
    public static final float SHOWER_MIN = 40f;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public BalloonBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BalloonBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModBlockEntities.BALLOON.get(), BalloonBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof ThermometerItem && level.getBlockEntity(pos) instanceof BalloonBlockEntity balloon) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.chaudieres.thermometer.balloon",
                        Math.round(balloon.getTemperature()), balloon.getStock()), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BalloonBlockEntity balloon) {
            long time = level.getGameTime();
            if (balloon.getTemperature() < SHOWER_MIN) {
                player.displayClientMessage(Component.translatable("message.chaudieres.shower_cold",
                        Math.round(balloon.getTemperature())), true);
            } else if (!balloon.canShower(time)) {
                player.displayClientMessage(Component.translatable("message.chaudieres.shower_wait"), true);
            } else if (!balloon.drawShower(time)) {
                player.displayClientMessage(Component.translatable("message.chaudieres.shower_empty",
                        balloon.getStock()), true);
            } else {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0));
                player.addEffect(new MobEffectInstance(ModEffects.WARMTH, 1200, 0, true, true));
                player.displayClientMessage(Component.translatable("message.chaudieres.shower_ok",
                        balloon.getStock()), true);
                if (level instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                            8, 0.3, 0.2, 0.3, 0.02);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
