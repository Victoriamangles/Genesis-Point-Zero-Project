package com.victoriamangles.genesislib.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Einem Spieler soll Blut abgenommen werden. Abbrechen verhindert es.
 * Gepostet auf MinecraftForge.EVENT_BUS (1.20.1).
 */
@Cancelable
public class PlayerBloodSampleEvent extends Event {
    private final ServerPlayer target;
    private final Player sampler;

    public PlayerBloodSampleEvent(ServerPlayer target, Player sampler) {
        this.target = target;
        this.sampler = sampler;
    }

    public ServerPlayer getTarget() { return target; }

    public Player getSampler() { return sampler; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event PlayerBloodSampleEvent (1.20.1)
 */
