package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bilden verbundene Anlagen ein vollständiges Quadrat (2, 3, 5, 7, ... bis 21 je Seite, gleiche Blickrichtung),
 * verschmelzen sie zu einem Großsilo mit Außenmauern. Jede Anlage bleibt dabei eigenständig.
 */
public final class SiloMerge {

    private static final int PITCH = SiloLayout.WIDTH;
    private static final int LIMIT = SiloGroup.MAX_SIDE * SiloGroup.MAX_SIDE;

    /** Stellen (Mitte einer Anlage), an denen sich etwas geändert hat; wird am Tick-Ende abgearbeitet. */
    private static final Map<ServerLevel, Set<BlockPos>> DIRTY = new HashMap<>();

    private SiloMerge() {}

    public static void changed(Level level, BlockPos centre) {
        if (level instanceof ServerLevel server) DIRTY.computeIfAbsent(server, l -> new HashSet<>()).add(centre.immutable());
    }

    private static boolean allowed(int side) {
        return side == 2 || side == SiloGroup.MAX_SIDE || side >= 3 && side % 2 == 1 && side < SiloGroup.MAX_SIDE;
    }

    @Nullable
    private static Direction facingAt(ServerLevel level, BlockPos centre) {
        if (!level.isLoaded(centre)) return null;
        BlockState state = level.getBlockState(centre);
        if (!state.is(BioweaponsMod.STATION.get())) return null;
        // nur die Mittelzelle unten, deren Datenzelle noch steht
        BlockPos origin = LaunchStationBlock.terminal(state, centre);
        BlockState anchor = level.getBlockState(origin);
        return anchor.is(BioweaponsMod.STATION.get()) && LaunchStationBlock.padCentre(anchor, origin).equals(centre)
                ? anchor.getValue(LaunchStationBlock.FACING) : null;
    }

    private static void update(ServerLevel level, BlockPos start, Set<BlockPos> done) {
        Direction facing = facingAt(level, start);
        if (facing == null || done.contains(start)) return;
        List<BlockPos> group = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        done.add(start);
        while (!queue.isEmpty() && group.size() <= LIMIT) {
            BlockPos at = queue.poll();
            group.add(at);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos next = at.relative(d, PITCH);
                if (!done.contains(next) && facingAt(level, next) == facing) {
                    done.add(next);
                    queue.add(next);
                }
            }
        }
        Direction across = facing.getClockWise(), back = facing.getOpposite();
        int minC = 0, maxC = 0, minR = 0, maxR = 0;
        for (BlockPos p : group) {
            int c = along(start, p, across), r = along(start, p, back);
            minC = Math.min(minC, c);
            maxC = Math.max(maxC, c);
            minR = Math.min(minR, r);
            maxR = Math.max(maxR, r);
        }
        int side = maxC - minC + 1;
        boolean square = side == maxR - minR + 1 && group.size() == side * side && allowed(side);
        for (BlockPos p : group) {
            apply(level, p, facing, square, along(start, p, across) - minC, along(start, p, back) - minR, side);
        }
    }

    private static int along(BlockPos from, BlockPos to, Direction d) {
        return ((to.getX() - from.getX()) * d.getStepX() + (to.getZ() - from.getZ()) * d.getStepZ()) / PITCH;
    }

    private static void apply(ServerLevel level, BlockPos centre, Direction facing, boolean square, int col, int row, int side) {
        BlockPos origin = LaunchStationBlock.terminal(level.getBlockState(centre), centre);
        for (int cell : SiloLayout.CELLS) {
            BlockPos at = origin.offset(LaunchStationBlock.offset(cell, facing));
            BlockState state = level.getBlockState(at);
            if (!state.is(BioweaponsMod.STATION.get()) || state.getValue(LaunchStationBlock.CELL) != cell) continue;
            int merge = 0;
            if (square) {
                int x = cell % SiloLayout.WIDTH, z = cell / SiloLayout.WIDTH % SiloLayout.DEPTH;
                boolean wallX = x == 0 && col == 0 || x == 2 && col == side - 1;
                boolean wallZ = z == 0 && row == 0 || z == 2 && row == side - 1;
                boolean gate = x == 1 && z == 0 && row == 0 && col == (side - 1) / 2;
                merge = 1 + (wallX ? 1 : 0) + (wallZ ? 2 : 0) + (gate ? 4 : 0);
            }
            if (state.getValue(LaunchStationBlock.MERGE) != merge) {
                level.setBlock(at, state.setValue(LaunchStationBlock.MERGE, merge), 2);
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        Set<BlockPos> dirty = DIRTY.remove(level);
        if (dirty == null) return;
        Set<BlockPos> done = new HashSet<>();
        for (BlockPos p : dirty) update(level, p, done);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Verschmilzt vollständige Quadrate aus Startanlagen zu einem Großsilo
 */
