package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesislib.IGene;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Ein Gen soll injiziert werden. Abbrechen verhindert es.
 * Gepostet auf MinecraftForge.EVENT_BUS (1.20.1).
 */
@Cancelable
public class GeneApplyEvent extends Event {
    private final ServerPlayer player;
    private final IGene gene;

    public GeneApplyEvent(ServerPlayer player, IGene gene) {
        this.player = player;
        this.gene = gene;
    }

    public ServerPlayer getPlayer() { return player; }

    public IGene getGene() { return gene; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event GeneApplyEvent (1.20.1)
 */
