package com.victoriamangles.genesislib.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;
import net.minecraftforge.eventbus.api.event.characteristic.Cancellable;

/**
 * Herpes bricht aus oder wechselt die Stufe. Abbrechen verhindert den Ausbruch.
 * EventBus 7 (26.3): eigener BUS, Listener mit HerpesOutbreakEvent.BUS.addListener(...).
 * post(...) liefert true, wenn abgebrochen.
 */
public record HerpesOutbreakEvent(LivingEntity entity, int stage) implements RecordEvent, Cancellable {
    public static final CancellableEventBus<HerpesOutbreakEvent> BUS = CancellableEventBus.create(HerpesOutbreakEvent.class);
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event HerpesOutbreakEvent (26.3)
 */
