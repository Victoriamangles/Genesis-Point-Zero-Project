package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.bus.CancellableEventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;
import net.minecraftforge.eventbus.api.event.characteristic.Cancellable;

/**
 * Eine Waffe soll mit einem Erreger verseucht werden. Abbrechen verhindert es.
 * EventBus 7 (26.3): eigener BUS, Listener mit WeaponContaminateEvent.BUS.addListener(...).
 * post(...) liefert true, wenn abgebrochen.
 */
public record WeaponContaminateEvent(LivingEntity holder, ItemStack weapon, IPathogen pathogen) implements RecordEvent, Cancellable {
    public static final CancellableEventBus<WeaponContaminateEvent> BUS = CancellableEventBus.create(WeaponContaminateEvent.class);
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event WeaponContaminateEvent (26.3)
 */
