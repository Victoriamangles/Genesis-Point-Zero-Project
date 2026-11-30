package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;
import net.minecraftforge.eventbus.api.event.characteristic.Cancellable;

/**
 * Ein Erreger wechselt die Stufe. Abbrechen hält die alte Stufe.
 * EventBus 7 (26.3): eigener BUS, Listener mit PathogenStageChangeEvent.BUS.addListener(...).
 * post(...) liefert true, wenn abgebrochen.
 */
public record PathogenStageChangeEvent(LivingEntity entity, IPathogen pathogen, int oldStage, int newStage) implements RecordEvent, Cancellable {
    public static final CancellableEventBus<PathogenStageChangeEvent> BUS = CancellableEventBus.create(PathogenStageChangeEvent.class);
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event PathogenStageChangeEvent (26.3)
 */
