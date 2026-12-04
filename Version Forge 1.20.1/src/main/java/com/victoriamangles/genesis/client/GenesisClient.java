package com.victoriamangles.genesis.client;

import com.victoriamangles.genesis.GenesisMod;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Nur auf dem Client geladen: GUI-Bildschirme anmelden. */
public final class GenesisClient {

    private GenesisClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(GenesisClient::setup);
        modBus.addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(com.victoriamangles.genesis.GenesisMod.CENTRIFUGE_BE.get(), c -> new LabAnimRenderer<>());
            e.registerBlockEntityRenderer(com.victoriamangles.genesis.GenesisMod.LAB_MACHINE_BE.get(), c -> new LabAnimRenderer<>());
        });
        modBus.addListener((net.minecraftforge.client.event.ModelEvent.RegisterAdditional e) -> LabAnimRenderer.registerModels(e));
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
 * description: Client-Registrierung der GUIs (1.20.1)
 */
