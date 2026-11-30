package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;
import net.minecraftforge.eventbus.api.event.characteristic.Cancellable;

/**
 * Ein Erreger soll ein Lebewesen infizieren. Abbrechen verhindert die Infektion.
 * EventBus 7 (26.3): eigener BUS, Listener mit PathogenInfectEvent.BUS.addListener(...).
 * post(...) liefert true, wenn abgebrochen.
 */
public record PathogenInfectEvent(LivingEntity target, IPathogen pathogen, Entity source) implements RecordEvent, Cancellable {
    public static final CancellableEventBus<PathogenInfectEvent> BUS = CancellableEventBus.create(PathogenInfectEvent.class);
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event PathogenInfectEvent (26.3)
 */
