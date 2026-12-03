package com.victoriamangles.genesis;

import com.victoriamangles.genesis.gene.GeneManager;
import com.victoriamangles.genesis.pathogen.PathogenManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;

import java.util.function.Predicate;

/**
 * Forge-Bus-Listener des Gen-Systems (26.3, EventBus 7: je Event ein eigener BUS).
 * Prüfungen laufen nur im Intervall, nie jeden Tick (Spezifikation 4).
 */
public final class GenesisForgeEvents {

    private GenesisForgeEvents() {}

    public static void register() {
        TickEvent.PlayerTickEvent.Post.BUS.addListener(GenesisForgeEvents::playerTick);
        // Predicate: true = Event abbrechen
        LivingFallEvent.BUS.addListener((Predicate<LivingFallEvent>) GenesisForgeEvents::fall);
        RegisterCommandsEvent.BUS.addListener(e -> { GenesisCommand.register(e.getDispatcher()); Consent.register(e.getDispatcher()); });
    }

    private static void playerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer sp)) return;
        int interval = GenesisConfig.INFECTION_CHECK_INTERVAL.get();
        if (sp.tickCount % interval != 0) return;
        GeneManager.tick(sp);
        PathogenManager.tick(sp, interval);
    }

    /** gene_fall_damage: kein Fallschaden. */
    private static boolean fall(LivingFallEvent event) {
        return event.getEntity() instanceof ServerPlayer sp && GeneManager.has(sp, "gene_fall_damage");
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Forge-Bus-Listener: Gen-Tick, Fallschaden-Gen, Befehle (26.3)
 */
