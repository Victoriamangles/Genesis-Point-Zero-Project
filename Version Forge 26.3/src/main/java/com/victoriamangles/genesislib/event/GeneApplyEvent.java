package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesislib.IGene;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;
import net.minecraftforge.eventbus.api.event.characteristic.Cancellable;

/**
 * Ein Gen soll injiziert werden. Abbrechen verhindert es.
 * EventBus 7 (26.3): eigener BUS, Listener mit GeneApplyEvent.BUS.addListener(...).
 * post(...) liefert true, wenn abgebrochen.
 */
public record GeneApplyEvent(ServerPlayer player, IGene gene) implements RecordEvent, Cancellable {
    public static final CancellableEventBus<GeneApplyEvent> BUS = CancellableEventBus.create(GeneApplyEvent.class);
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event GeneApplyEvent (26.3)
 */
