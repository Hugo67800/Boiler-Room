package com.chaudieres.block;

import com.chaudieres.block.entity.OutdoorSensorBlockEntity;
import com.chaudieres.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Sonde extérieure murale. Clic droit : affiche la température mesurée. */
public class OutdoorSensorBlock extends BaseEntityBlock {
    public static final MapCodec<OutdoorSensorBlock> CODEC = simpleCodec(OutdoorSensorBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape NORTH = Block.box(5, 3, 13, 11, 13, 16);
    private static final VoxelShape SOUTH = Block.box(5, 3, 0, 11, 13, 3);
    private static final VoxelShape WEST = Block.box(13, 3, 5, 16, 13, 11);
    private static final VoxelShape EAST = Block.box(0, 3, 5, 3, 13, 11);

    public OutdoorSensorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OutdoorSensorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModBlockEntities.OUTDOOR_SENSOR.get(), OutdoorSensorBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof OutdoorSensorBlockEntity sensor) {
            if (Float.isNaN(sensor.getOutdoor())) {
                player.displayClientMessage(Component.translatable("message.chaudieres.sensor_wait"), true);
            } else if (!sensor.isOutside()) {
                player.displayClientMessage(Component.translatable("message.chaudieres.sensor_indoors"), true);
            } else {
                player.displayClientMessage(Component.translatable("message.chaudieres.sensor",
                        String.format(Locale.ROOT, "%.1f", sensor.getOutdoor())), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
