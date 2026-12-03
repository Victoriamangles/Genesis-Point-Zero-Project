package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.compat.Seasons;
import com.victoriamangles.genesis.core.SeasonRules;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.GenesisMath;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.core.PathogenState;
import com.victoriamangles.genesis.gene.GeneManager;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.event.FeverChangeEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraftforge.common.MinecraftForge;

/**
 * Körpertemperatur (Spezifikation 4.3): nähert sich der Zieltemperatur der Corona-Stufe um 0,1 °C je Prüfung,
 * alle 10 Min. 5 % Chance auf ±0,2 °C, Fiebersenker senkt das Ziel um bis zu 1,5 °C.
 * Ab 44,0 °C (mit gene_fever_tolerance 45,0 °C) stirbt der Spieler. Jahreszeiten (Serene Seasons) folgen in Schritt 12.
 */
public final class FeverManager {

    private FeverManager() {}

    /** Eigener Schadenstyp, Datei data/genesis/damage_type/fever.json. */
    public static final ResourceKey<DamageType> FEVER = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "fever"));

    private static final int FLUCTUATION_PERIOD = 12000;
    private static final float FLUCTUATION_CHANCE = 0.05f;
    private static final float FLUCTUATION = 0.2f;

    public static void tick(ServerPlayer player, int interval) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null) return;
        long now = player.level().getGameTime();
        PathogenState corona = PathogenManager.state(player, PathogenManager.CORONA_ID);
        PathogenDefinitions.Def def = PathogenDefinitions.byPath(PathogenDefinitions.CORONA);
        int stage = corona == null ? 0 : corona.stage;
        float progress = corona == null ? 0f : corona.progress(def);
        boolean expired = corona != null && corona.expired;

        float goal = GenesisMath.feverGoal(stage, progress, expired, d.antipyreticExpiry > now);
        float old = d.bodyTemperature;
        float next = GenesisMath.feverStep(old, goal, GeneManager.has(player, "gene_temperature_adapt"));
        if (stage > 0 && now % FLUCTUATION_PERIOD < interval && player.getRandom().nextFloat() < FLUCTUATION_CHANCE)
            next += player.getRandom().nextBoolean() ? FLUCTUATION : -FLUCTUATION;
        if (next > old) next = old + (next - old) * SeasonRules.feverRiseFactor(Seasons.current(player.level()));
        if (next == old) return;
        if (Math.abs(GenesisMath.round1(next) - GenesisMath.round1(old)) >= 0.099f
                && MinecraftForge.EVENT_BUS.post(new FeverChangeEvent(player, old, next))) return;
        d.bodyTemperature = next;

        if (next >= GenesisMath.deathTemp(GeneManager.has(player, "gene_fever_tolerance")) - 0.001f && !player.isCreative())
            player.hurt(source(player), Float.MAX_VALUE);
    }

    private static DamageSource source(ServerPlayer player) {
        return new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(FEVER));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Körpertemperatur und Fiebertod (1.20.1)
 */
