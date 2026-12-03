package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;

final class Docks {

    private Docks() {}

    /** Alle Blöcke eines Typs, die vorne an der ersten Reihe des Verbunds stehen. */
    static <T extends BlockEntity> List<T> front(Level level, List<SiloGroup.Member> members, Direction facing, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (SiloGroup.Member m : members) {
            if (m.row() != 0) continue;
            for (int cell = 0; cell < SiloLayout.WIDTH; cell++) {
                BlockPos at = m.silo().getBlockPos().offset(LaunchStationBlock.offset(cell, facing)).relative(facing);
                if (level.isLoaded(at) && type.isInstance(level.getBlockEntity(at))) found.add(type.cast(level.getBlockEntity(at)));
            }
        }
        return found;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Findet Tanks und Terminals vor einem Silo-Verbund
 */
