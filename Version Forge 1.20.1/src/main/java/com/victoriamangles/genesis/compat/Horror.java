package com.victoriamangles.genesis.compat;

import com.victoriamangles.genesis.GenesisConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

/** The Knocker (optional): Horror-Ereignis beim Erreichen der letzten Infektions-Stufe. */
public final class Horror {

    private Horror() {}

    private static final ResourceLocation KNOCKER = ResourceLocation.fromNamespaceAndPath("the_knocker", "knocker");

    public static void finalStage(ServerPlayer player) {
        if (!GenesisConfig.HORROR_EVENTS.get() || !ForgeRegistries.ENTITY_TYPES.containsKey(KNOCKER)) return;
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(KNOCKER);
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition().relative(player.getDirection().getOpposite(), 12);
        // Unter freiem Himmel auf den Boden setzen, in Höhlen auf Spielerhöhe bleiben
        if (level.canSeeSky(player.blockPosition())) pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        type.spawn(level, pos, MobSpawnType.EVENT);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Horror-Ereignis mit The Knocker (1.20.1)
 */
