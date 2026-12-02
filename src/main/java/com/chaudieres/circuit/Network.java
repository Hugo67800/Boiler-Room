package com.chaudieres.circuit;

import com.chaudieres.block.BalloonBlock;
import com.chaudieres.block.BoilerBlock;
import com.chaudieres.block.CirculatorBlock;
import com.chaudieres.block.FillValveBlock;
import com.chaudieres.block.MixingValveBlock;
import com.chaudieres.block.PipeBlock;
import com.chaudieres.block.RadiatorBlock;
import com.chaudieres.block.SolarPanelBlock;
import com.chaudieres.block.VesselBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Parcours d'un circuit : on suit séparément les tuyaux de départ et de retour (qui ne se connectent jamais
 * entre eux) à partir d'un bloc de départ (chaudière, radiateur...).
 *
 * - Un radiateur ou un ballon n'est relié que s'il touche un tuyau de départ ET un tuyau de retour.
 * - Le circulateur se place en ligne dans un tuyau : le parcours le traverse.
 * - Vase d'expansion et robinet de remplissage sont des piquages : un seul tuyau suffit.
 */
public final class Network {
    public static final int MAX_CELLS = 600;

    public BlockPos boiler = null;
    /** Toutes les chaudières reliées à ce réseau (cascade de chaudières). */
    public final List<BlockPos> boilers = new ArrayList<>();
    public int pipeCount = 0;
    public final List<BlockPos> radiators = new ArrayList<>();
    public final List<BlockPos> balloons = new ArrayList<>();
    public final List<BlockPos> pumps = new ArrayList<>();
    public final List<BlockPos> vessels = new ArrayList<>();
    public final List<BlockPos> solars = new ArrayList<>();
    public final List<BlockPos> fillValves = new ArrayList<>();
    /** Température de départ maximale vue par un appareil (plafonnée par les vannes 3 voies en amont). */
    public final Map<BlockPos, Integer> caps = new HashMap<>();

    private Network() {}

    public static Network scan(Level level, BlockPos start) {
        Network net = new Network();
        if (level.getBlockState(start).getBlock() instanceof BoilerBlock) {
            net.boiler = start;
            net.boilers.add(start);
        }
        Map<BlockPos, Integer> masks = new HashMap<>();

        for (int kind : new int[] {PipeBlock.SUPPLY, PipeBlock.RETURN}) {
            Set<BlockPos> seen = new HashSet<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            Map<BlockPos, Integer> capAt = new HashMap<>();
            capAt.put(start, 999);
            seen.add(start);
            queue.add(start);

            while (!queue.isEmpty() && seen.size() < MAX_CELLS) {
                BlockPos current = queue.poll();
                BlockState currentState = level.getBlockState(current);
                boolean currentIsPipe = currentState.getBlock() instanceof PipeBlock;
                boolean currentIsBoiler = currentState.getBlock() instanceof BoilerBlock;
                boolean currentIsInline = currentState.getBlock() instanceof CirculatorBlock
                        || currentState.getBlock() instanceof MixingValveBlock;
                int currentCap = capAt.getOrDefault(current, 999);

                for (Direction direction : Direction.values()) {
                    BlockPos next = current.relative(direction);
                    if (seen.contains(next) || !level.hasChunkAt(next)) {
                        continue;
                    }
                    if (currentIsPipe && !PipeBlock.isConnected(currentState, direction)) {
                        continue;
                    }
                    BlockState nextState = level.getBlockState(next);
                    Block nextBlock = nextState.getBlock();

                    if (nextBlock instanceof PipeBlock pipe) {
                        if (pipe.kind() != kind || !PipeBlock.isConnected(nextState, direction.getOpposite())) {
                            continue;
                        }
                        seen.add(next);
                        queue.add(next);
                        capAt.put(next, currentCap);
                        net.pipeCount++;
                    } else if (nextBlock instanceof CirculatorBlock || nextBlock instanceof MixingValveBlock) {
                        if (!currentIsPipe && !currentIsBoiler && !currentIsInline) {
                            continue;
                        }
                        seen.add(next);
                        queue.add(next);
                        masks.merge(next, kind, (a, b) -> a | b);
                        capAt.put(next, nextBlock instanceof MixingValveBlock
                                ? Math.min(currentCap, MixingValveBlock.temperatureOf(nextState)) : currentCap);
                    } else if (nextBlock instanceof BoilerBlock) {
                        if (net.boiler == null) {
                            net.boiler = next;
                        }
                        if (!net.boilers.contains(next)) {
                            net.boilers.add(next);
                        }
                        seen.add(next);
                    } else if (isDevice(nextBlock)) {
                        if (!currentIsPipe && !currentIsBoiler) {
                            continue;
                        }
                        seen.add(next);
                        masks.merge(next, kind, (a, b) -> a | b);
                        if (kind == PipeBlock.SUPPLY) {
                            net.caps.putIfAbsent(next, currentCap);
                        }
                    }
                }
            }
        }

        for (Map.Entry<BlockPos, Integer> entry : masks.entrySet()) {
            BlockPos pos = entry.getKey();
            int mask = entry.getValue();
            Block block = level.getBlockState(pos).getBlock();
            if (block instanceof RadiatorBlock) {
                if (mask == (PipeBlock.SUPPLY | PipeBlock.RETURN)) {
                    net.radiators.add(pos);
                }
            } else if (block instanceof BalloonBlock) {
                if (mask == (PipeBlock.SUPPLY | PipeBlock.RETURN)) {
                    net.balloons.add(pos);
                }
            } else if (block instanceof SolarPanelBlock) {
                if (mask == (PipeBlock.SUPPLY | PipeBlock.RETURN)) {
                    net.solars.add(pos);
                }
            } else if (block instanceof VesselBlock) {
                net.vessels.add(pos);
            } else if (block instanceof CirculatorBlock) {
                net.pumps.add(pos);
            } else if (block instanceof FillValveBlock) {
                net.fillValves.add(pos);
            }
        }
        return net;
    }

    private static boolean isDevice(Block block) {
        return block instanceof RadiatorBlock || block instanceof BalloonBlock || block instanceof VesselBlock
                || block instanceof FillValveBlock || block instanceof SolarPanelBlock;
    }
}
