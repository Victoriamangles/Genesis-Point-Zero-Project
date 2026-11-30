package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Ein Erreger soll ein Lebewesen infizieren. Abbrechen verhindert die Infektion.
 * Gepostet auf MinecraftForge.EVENT_BUS (1.20.1).
 */
@Cancelable
public class PathogenInfectEvent extends Event {
    private final LivingEntity target;
    private final IPathogen pathogen;
    private final Entity source;

    public PathogenInfectEvent(LivingEntity target, IPathogen pathogen, Entity source) {
        this.target = target;
        this.pathogen = pathogen;
        this.source = source;
    }

    public LivingEntity getTarget() { return target; }

    public IPathogen getPathogen() { return pathogen; }

    public Entity getSource() { return source; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event PathogenInfectEvent (1.20.1)
 */
