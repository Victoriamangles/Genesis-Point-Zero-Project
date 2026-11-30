package com.victoriamangles.genesislib.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;
import net.minecraftforge.eventbus.api.event.characteristic.Cancellable;

/**
 * Die Körpertemperatur ändert sich um mindestens 0,1 °C. Abbrechen behält den alten Wert.
 * EventBus 7 (26.3): eigener BUS, Listener mit FeverChangeEvent.BUS.addListener(...).
 * post(...) liefert true, wenn abgebrochen.
 */
public record FeverChangeEvent(ServerPlayer player, float oldTemperature, float newTemperature) implements RecordEvent, Cancellable {
    public static final CancellableEventBus<FeverChangeEvent> BUS = CancellableEventBus.create(FeverChangeEvent.class);
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event FeverChangeEvent (26.3)
 */
