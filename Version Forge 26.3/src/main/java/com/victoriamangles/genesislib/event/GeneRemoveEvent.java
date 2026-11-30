package com.victoriamangles.genesislib.event;

import com.victoriamangles.genesis.core.GeneticsEnums.RemoveReason;
import com.victoriamangles.genesislib.IGene;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.bus.EventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;

/**
 * Ein Gen wurde entfernt. Nicht abbrechbar (Spezifikation 6).
 * EventBus 7 (26.3): eigener BUS, Listener mit GeneRemoveEvent.BUS.addListener(...).
 * Nur zur Information, nicht abbrechbar.
 */
public record GeneRemoveEvent(ServerPlayer player, IGene gene, RemoveReason reason) implements RecordEvent {
    public static final EventBus<GeneRemoveEvent> BUS = EventBus.create(GeneRemoveEvent.class);
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event GeneRemoveEvent (26.3)
 */
