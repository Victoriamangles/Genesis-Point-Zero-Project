package com.victoriamangles.genesislib.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;
import net.minecraftforge.eventbus.api.event.characteristic.Cancellable;

/**
 * Ein Lebewesen wird zombifiziert ("Infiziert" Stufe 5 ohne Heilung). Abbrechen verhindert es.
 * EventBus 7 (26.3): eigener BUS, Listener mit ZombificationEvent.BUS.addListener(...).
 * post(...) liefert true, wenn abgebrochen.
 */
public record ZombificationEvent(LivingEntity entity) implements RecordEvent, Cancellable {
    public static final CancellableEventBus<ZombificationEvent> BUS = CancellableEventBus.create(ZombificationEvent.class);
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event ZombificationEvent (26.3)
 */
