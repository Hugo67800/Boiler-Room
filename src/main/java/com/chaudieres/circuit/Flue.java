package com.chaudieres.circuit;

import com.chaudieres.block.FlueBlock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Conduit de fumée : suit les tuyaux de fumée collés au brûleur et vérifie qu'ils montent d'au moins 3 blocs et
 * débouchent à l'air libre. Sans cela il n'y a pas de tirage et le brûleur se met en sécurité.
 */
public final class Flue {
    public static final int OK = 0;
    public static final int NONE = 1;     // aucun conduit raccordé au brûleur
    public static final int BLOCKED = 2;  // le haut du conduit ne débouche pas à l'air libre
    public static final int SHORT = 3;    // conduit trop court pour tirer
    public static final int MIN_RISE = 3;
    public static final int MAX_BLOCKS = 64;

    public record Result(int status, BlockPos top) {}

    public static Result trace(Level level, BlockPos burnerPos) {
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        for (Direction direction : Direction.values()) {
            BlockPos next = burnerPos.relative(direction);
            if (level.getBlockState(next).getBlock() instanceof FlueBlock && seen.add(next)) {
                queue.add(next);
            }
        }
        if (queue.isEmpty()) {
            return new Result(NONE, null);
        }
        BlockPos top = queue.peek();
        while (!queue.isEmpty() && seen.size() <= MAX_BLOCKS) {
            BlockPos current = queue.poll();
            if (current.getY() > top.getY()) {
                top = current;
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (!seen.contains(next) && level.getBlockState(next).getBlock() instanceof FlueBlock) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        if (!level.canSeeSky(top.above())) {
            return new Result(BLOCKED, top);
        }
        if (top.getY() - burnerPos.getY() < MIN_RISE) {
            return new Result(SHORT, top);
        }
        return new Result(OK, top);
    }

    private Flue() {}
}
