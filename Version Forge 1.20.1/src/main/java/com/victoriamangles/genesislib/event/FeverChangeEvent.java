package com.victoriamangles.genesislib.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Die Körpertemperatur ändert sich um mindestens 0,1 °C. Abbrechen behält den alten Wert.
 * Gepostet auf MinecraftForge.EVENT_BUS (1.20.1).
 */
@Cancelable
public class FeverChangeEvent extends Event {
    private final ServerPlayer player;
    private final float oldTemperature;
    private final float newTemperature;

    public FeverChangeEvent(ServerPlayer player, float oldTemperature, float newTemperature) {
        this.player = player;
        this.oldTemperature = oldTemperature;
        this.newTemperature = newTemperature;
    }

    public ServerPlayer getPlayer() { return player; }

    public float getOldTemperature() { return oldTemperature; }

    public float getNewTemperature() { return newTemperature; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Event FeverChangeEvent (1.20.1)
 */
