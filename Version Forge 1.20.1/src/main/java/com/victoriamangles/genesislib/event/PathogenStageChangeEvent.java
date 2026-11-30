package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Ein Erreger wechselt die Stufe. Abbrechen hält die alte Stufe.
 * Gepostet auf MinecraftForge.EVENT_BUS (1.20.1).
 */
@Cancelable
public class PathogenStageChangeEvent extends Event {
    private final LivingEntity entity;
    private final IPathogen pathogen;
    private final int oldStage;
    private final int newStage;

    public PathogenStageChangeEvent(LivingEntity entity, IPathogen pathogen, int oldStage, int newStage) {
        this.entity = entity;
        this.pathogen = pathogen;
        this.oldStage = oldStage;
        this.newStage = newStage;
    }

    public LivingEntity getEntity() { return entity; }

    public IPathogen getPathogen() { return pathogen; }

    public int getOldStage() { return oldStage; }

    public int getNewStage() { return newStage; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event PathogenStageChangeEvent (1.20.1)
 */
