package com.chaudieres.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tuyau fin. Deux sortes : départ (eau chaude, rouge) et retour (eau refroidie, bleu).
 * Un tuyau ne se connecte qu'à un tuyau de la même sorte et aux appareils du circuit.
 * Chaque côté peut être fermé / rouvert avec la clé (état BLOCKED) pour poser des tuyaux côte à côte.
 */
public abstract class PipeBlock extends Block {
    public static final int SUPPLY = 1;
    public static final int RETURN = 2;

    public enum Side implements StringRepresentable {
        OFF("off"),
        ON("on"),
        BLOCKED("blocked");

        private final String serializedName;

        Side(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }
    }

    private static final EnumProperty<Side> DOWN = EnumProperty.create("down", Side.class);
    private static final EnumProperty<Side> UP = EnumProperty.create("up", Side.class);
    private static final EnumProperty<Side> NORTH = EnumProperty.create("north", Side.class);
    private static final EnumProperty<Side> SOUTH = EnumProperty.create("south", Side.class);
    private static final EnumProperty<Side> WEST = EnumProperty.create("west", Side.class);
    private static final EnumProperty<Side> EAST = EnumProperty.create("east", Side.class);

    // Ordre = Direction.get3DDataValue() : DOWN, UP, NORTH, SOUTH, WEST, EAST
    private static final List<EnumProperty<Side>> SIDES = List.of(DOWN, UP, NORTH, SOUTH, WEST, EAST);

    private static final VoxelShape CENTER = Block.box(6.5, 6.5, 6.5, 9.5, 9.5, 9.5);
    private static final VoxelShape[] ARMS = {
            Block.box(6.5, 0, 6.5, 9.5, 6.5, 9.5),   // DOWN
            Block.box(6.5, 9.5, 6.5, 9.5, 16, 9.5),  // UP
            Block.box(6.5, 6.5, 0, 9.5, 9.5, 6.5),   // NORTH
            Block.box(6.5, 6.5, 9.5, 9.5, 9.5, 16),  // SOUTH
            Block.box(0, 6.5, 6.5, 6.5, 9.5, 9.5),   // WEST
            Block.box(9.5, 6.5, 6.5, 16, 9.5, 9.5)   // EAST
    };

    private static final VoxelShape THICK_CENTER = Block.box(4, 4, 4, 12, 12, 12);
    private static final VoxelShape[] THICK_ARMS = {
            Block.box(4, 0, 4, 12, 4, 12),
            Block.box(4, 12, 4, 12, 16, 12),
            Block.box(4, 4, 0, 12, 12, 4),
            Block.box(4, 4, 12, 12, 12, 16),
            Block.box(0, 4, 4, 4, 12, 12),
            Block.box(12, 4, 4, 16, 12, 12)
    };

    /** Collecteur : gros tuyau. */
    protected boolean thick() {
        return false;
    }

    protected PipeBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (EnumProperty<Side> property : SIDES) {
            state = state.setValue(property, Side.OFF);
        }
        registerDefaultState(state);
    }

    /** SUPPLY (départ) ou RETURN (retour). */
    public abstract int kind();

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DOWN, UP, NORTH, SOUTH, WEST, EAST);
    }

    public static boolean isConnected(BlockState state, Direction direction) {
        return state.getValue(SIDES.get(direction.get3DDataValue())) == Side.ON;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockGetter level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState();
        for (Direction direction : Direction.values()) {
            boolean connect = canConnect(level.getBlockState(pos.relative(direction)), direction.getOpposite());
            state = state.setValue(SIDES.get(direction.get3DDataValue()), connect ? Side.ON : Side.OFF);
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        EnumProperty<Side> property = SIDES.get(direction.get3DDataValue());
        if (state.getValue(property) == Side.BLOCKED) {
            return state;
        }
        return state.setValue(property, canConnect(neighborState, direction.getOpposite()) ? Side.ON : Side.OFF);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = thick() ? THICK_CENTER : CENTER;
        for (int i = 0; i < SIDES.size(); i++) {
            if (state.getValue(SIDES.get(i)) == Side.ON) {
                shape = Shapes.or(shape, thick() ? THICK_ARMS[i] : ARMS[i]);
            }
        }
        return shape;
    }

    /** @param fromNeighborToThis direction qui va du voisin vers ce tuyau */
    private boolean canConnect(BlockState neighbor, Direction fromNeighborToThis) {
        Block block = neighbor.getBlock();
        if (block instanceof PipeBlock pipe) {
            return pipe.kind() == kind()
                    && neighbor.getValue(SIDES.get(fromNeighborToThis.get3DDataValue())) != Side.BLOCKED;
        }
        return block instanceof BoilerBlock || block instanceof RadiatorBlock || block instanceof BalloonBlock
                || block instanceof VesselBlock || block instanceof CirculatorBlock
                || block instanceof FillValveBlock || block instanceof MixingValveBlock
                || block instanceof SolarPanelBlock;
    }

    /** Clé : ferme ou rouvre le côté du tuyau le plus proche de l'endroit cliqué. */
    public void toggleSide(Level level, BlockPos pos, BlockState state, Vec3 hit, Player player) {
        Vec3 local = hit.subtract(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        Direction best = Direction.UP;
        double bestDot = -Double.MAX_VALUE;
        for (Direction direction : Direction.values()) {
            double dot = local.x * direction.getStepX() + local.y * direction.getStepY()
                    + local.z * direction.getStepZ();
            if (dot > bestDot) {
                bestDot = dot;
                best = direction;
            }
        }

        EnumProperty<Side> property = SIDES.get(best.get3DDataValue());
        Side next;
        if (state.getValue(property) == Side.BLOCKED) {
            next = canConnect(level.getBlockState(pos.relative(best)), best.getOpposite()) ? Side.ON : Side.OFF;
        } else {
            next = Side.BLOCKED;
        }
        level.setBlock(pos, state.setValue(property, next), Block.UPDATE_ALL);
        player.displayClientMessage(Component.translatable(
                next == Side.BLOCKED ? "message.chaudieres.pipe_closed" : "message.chaudieres.pipe_open"), true);
    }

    /** Tuyau de départ (eau chaude). */
    public static class Supply extends PipeBlock {
        public static final MapCodec<Supply> CODEC = simpleCodec(Supply::new);

        public Supply(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        public int kind() {
            return SUPPLY;
        }
    }

    /** Collecteur de départ : gros tuyau rouge. */
    public static class CollectorSupply extends Supply {
        public static final MapCodec<CollectorSupply> CODEC = simpleCodec(CollectorSupply::new);

        public CollectorSupply(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected boolean thick() {
            return true;
        }
    }

    /** Collecteur de retour : gros tuyau bleu. */
    public static class CollectorReturn extends Return {
        public static final MapCodec<CollectorReturn> CODEC = simpleCodec(CollectorReturn::new);

        public CollectorReturn(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected boolean thick() {
            return true;
        }
    }

    /** Tuyau de retour (eau refroidie). */
    public static class Return extends PipeBlock {
        public static final MapCodec<Return> CODEC = simpleCodec(Return::new);

        public Return(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        public int kind() {
            return RETURN;
        }
    }
}
