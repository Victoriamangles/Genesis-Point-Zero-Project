package com.victoriamangles.genesislib.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Ein Lebewesen wird zombifiziert ("Infiziert" Stufe 5 ohne Heilung). Abbrechen verhindert es.
 * Gepostet auf MinecraftForge.EVENT_BUS (1.20.1).
 */
@Cancelable
public class ZombificationEvent extends Event {
    private final LivingEntity entity;

    public ZombificationEvent(LivingEntity entity) {
        this.entity = entity;
    }

    public LivingEntity getEntity() { return entity; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event ZombificationEvent (1.20.1)
 */
