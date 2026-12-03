package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Verbunden sind Anlagen, die direkt neben- oder hintereinander stehen (Abstand der Mitten: 3), höchstens 21 × 21. */
public final class SiloGroup {

    public static final int MAX_SIDE = 21;
    private static final int PITCH = SiloLayout.WIDTH;

    /** Eine Anlage mit ihrem Platz auf der Karte (Spalte nach rechts, Reihe nach hinten). */
    public record Member(LaunchStationBlockEntity silo, int col, int row) {}

    private SiloGroup() {}

    @Nullable
    private static LaunchStationBlockEntity siloAt(Level level, BlockPos centre) {
        if (!level.isLoaded(centre)) return null;
        BlockState state = level.getBlockState(centre);
        if (!state.is(BioweaponsMod.STATION.get())) return null;
        BlockPos origin = LaunchStationBlock.terminal(state, centre);
        return level.getBlockEntity(origin) instanceof LaunchStationBlockEntity be && be.pad().equals(centre) ? be : null;
    }

    /** Alle Anlagen des Verbunds, von {@code start} aus gesehen in Blickrichtung {@code facing} (Vorderseite). */
    public static List<Member> members(Level level, LaunchStationBlockEntity start, Direction facing) {
        List<Member> out = new ArrayList<>();
        Direction back = facing.getOpposite(), right = back.getClockWise();
        BlockPos base = start.pad();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        queue.add(new int[] {0, 0});
        seen.add(0L);
        int minC = 0, maxC = 0, minR = 0, maxR = 0;
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            LaunchStationBlockEntity silo = siloAt(level, base.relative(right, at[0] * PITCH).relative(back, at[1] * PITCH));
            if (silo == null) continue;
            int c0 = Math.min(minC, at[0]), c1 = Math.max(maxC, at[0]), r0 = Math.min(minR, at[1]), r1 = Math.max(maxR, at[1]);
            if (c1 - c0 >= MAX_SIDE || r1 - r0 >= MAX_SIDE) continue;
            minC = c0;
            maxC = c1;
            minR = r0;
            maxR = r1;
            out.add(new Member(silo, at[0], at[1]));
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int c = at[0] + step[0], r = at[1] + step[1];
                if (seen.add((long) c << 32 | (r & 0xffffffffL))) queue.add(new int[] {c, r});
            }
        }
        int dc = minC, dr = minR;
        out.replaceAll(m -> new Member(m.silo, m.col - dc, m.row - dr));
        return out;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Verbund aus direkt aneinander stehenden Anlagen
 */
