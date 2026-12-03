package com.victoriamangles.genesis;

import com.victoriamangles.genesis.gene.GeneManager;
import com.victoriamangles.genesis.pathogen.PathogenManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Forge-Bus-Listener des Gen-Systems (1.20.1). Prüfungen laufen nur im Intervall, nie jeden Tick (Spezifikation 4).
 */
public final class GenesisForgeEvents {

    private GenesisForgeEvents() {}

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer sp)) return;
        int interval = GenesisConfig.INFECTION_CHECK_INTERVAL.get();
        if (sp.tickCount % interval != 0) return;
        GeneManager.tick(sp);
        // Curios-Teile wechseln ohne Ausrüstungs-Event: mit Curios alle 5 s neu berechnen
        if (com.victoriamangles.genesis.pathogen.BioSeal.curiosLoaded()
                && sp.tickCount % com.victoriamangles.genesis.core.BioSealRules.CURIOS_RECHECK_TICKS < interval)
            com.victoriamangles.genesis.pathogen.BioSeal.recalc(sp);
        PathogenManager.tick(sp, interval);
    }

    /** gene_fall_damage: kein Fallschaden. */
    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && GeneManager.has(sp, "gene_fall_damage")) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        GenesisCommand.register(event.getDispatcher());
        Consent.register(event.getDispatcher());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Forge-Bus-Listener: Gen-Tick, Fallschaden-Gen, Befehle (1.20.1)
 */
