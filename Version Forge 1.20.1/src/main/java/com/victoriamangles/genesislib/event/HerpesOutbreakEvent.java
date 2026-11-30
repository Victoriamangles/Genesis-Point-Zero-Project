package com.victoriamangles.genesislib.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Herpes bricht aus oder wechselt die Stufe. Abbrechen verhindert den Ausbruch.
 * Gepostet auf MinecraftForge.EVENT_BUS (1.20.1).
 */
@Cancelable
public class HerpesOutbreakEvent extends Event {
    private final LivingEntity entity;
    private final int stage;

    public HerpesOutbreakEvent(LivingEntity entity, int stage) {
        this.entity = entity;
        this.stage = stage;
    }

    public LivingEntity getEntity() { return entity; }

    public int getStage() { return stage; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event HerpesOutbreakEvent (1.20.1)
 */
