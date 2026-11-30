package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Eine Waffe soll mit einem Erreger verseucht werden. Abbrechen verhindert es.
 * Gepostet auf MinecraftForge.EVENT_BUS (1.20.1).
 */
@Cancelable
public class WeaponContaminateEvent extends Event {
    private final LivingEntity holder;
    private final ItemStack weapon;
    private final IPathogen pathogen;

    public WeaponContaminateEvent(LivingEntity holder, ItemStack weapon, IPathogen pathogen) {
        this.holder = holder;
        this.weapon = weapon;
        this.pathogen = pathogen;
    }

    public LivingEntity getHolder() { return holder; }

    public ItemStack getWeapon() { return weapon; }

    public IPathogen getPathogen() { return pathogen; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event WeaponContaminateEvent (1.20.1)
 */
