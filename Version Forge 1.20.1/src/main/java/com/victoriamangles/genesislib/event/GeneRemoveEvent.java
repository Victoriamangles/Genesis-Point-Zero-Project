package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesis.core.GeneticsEnums.RemoveReason;
import com.victoriamangles.genesislib.IGene;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;

/**
 * Ein Gen wurde entfernt. Nicht abbrechbar (Spezifikation 6).
 * Gepostet auf MinecraftForge.EVENT_BUS (1.20.1).
 */
public class GeneRemoveEvent extends Event {
    private final ServerPlayer player;
    private final IGene gene;
    private final RemoveReason reason;

    public GeneRemoveEvent(ServerPlayer player, IGene gene, RemoveReason reason) {
        this.player = player;
        this.gene = gene;
        this.reason = reason;
    }

    public ServerPlayer getPlayer() { return player; }

    public IGene getGene() { return gene; }

    public RemoveReason getReason() { return reason; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event GeneRemoveEvent (1.20.1)
 */
