package com.victoriamangles.genesislib.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;
import net.minecraftforge.eventbus.api.event.characteristic.Cancellable;

/**
 * Einem Spieler soll Blut abgenommen werden. Abbrechen verhindert es.
 * EventBus 7 (26.3): eigener BUS, Listener mit PlayerBloodSampleEvent.BUS.addListener(...).
 * post(...) liefert true, wenn abgebrochen.
 */
public record PlayerBloodSampleEvent(ServerPlayer target, Player sampler) implements RecordEvent, Cancellable {
    public static final CancellableEventBus<PlayerBloodSampleEvent> BUS = CancellableEventBus.create(PlayerBloodSampleEvent.class);
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event PlayerBloodSampleEvent (26.3)
 */
