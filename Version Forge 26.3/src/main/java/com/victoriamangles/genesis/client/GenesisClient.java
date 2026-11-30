package com.victoriamangles.genesis.client;

import com.victoriamangles.genesis.GenesisMod;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Nur auf dem Client geladen: GUI-Bildschirme anmelden. */
public final class GenesisClient {

    private GenesisClient() {}

    public static void register(BusGroup modBus) {
        FMLClientSetupEvent.getBus(modBus).addListener(GenesisClient::setup);
    }

    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(GenesisMod.CENTRIFUGE_MENU.get(), CentrifugeScreen::new);
            MenuScreens.register(GenesisMod.LAB_MACHINE_MENU.get(), LabMachineScreen::new);
        });
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Client-Registrierung der GUIs (26.3)
 */
