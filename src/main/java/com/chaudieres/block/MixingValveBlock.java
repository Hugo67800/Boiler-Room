package com.chaudieres.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Vanne 3 voies : se place en ligne sur le départ d'un circuit. Tous les radiateurs situés après elle ne reçoivent
 * pas plus chaud que sa température réglée (30 à 80 °C, par pas de 5). Clic droit : +5 °C (Maj : -5 °C).
 */
public class MixingValveBlock extends Block {
    public static final IntegerProperty TEMP = IntegerProperty.create("temp", 0, 10);
    private static final VoxelShape SHAPE = Block.box(3, 3, 3, 13, 16, 13);

    public MixingValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TEMP, 8));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TEMP);
    }

    public static int temperatureOf(BlockState state) {
        return 30 + 5 * state.getValue(TEMP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide) {
            int next = Math.floorMod(state.getValue(TEMP) + (player.isShiftKeyDown() ? -1 : 1), 11);
            BlockState updated = state.setValue(TEMP, next);
            level.setBlock(pos, updated, Block.UPDATE_ALL);
            player.displayClientMessage(Component.translatable("message.chaudieres.mixing_valve",
                    temperatureOf(updated)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
