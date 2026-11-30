package com.victoriamangles.genesis.core;

import java.util.List;

/**
 * BioSeal-Schutzanzug (2.2): Integrität aus der Haltbarkeit der getragenen Teile und wirksamer Schutz.
 * 1.20.1 mit Curios: 6 Pflichtteile (Handschuhe, Atemfilter), sonst 4 (Torso = Handschuhe, Helm = Atemfilter).
 */
public final class BioSealRules {

    private BioSealRules() {}

    public static final List<String> ARMOR = List.of("bioseal_helmet", "bioseal_chest", "bioseal_legs", "bioseal_boots");
    public static final List<String> CURIOS = List.of("bioseal_gloves", "bioseal_filter");
    public static final int DURABILITY = 210;
    /** Rüstungswerte wie Leder (Kopf, Brust, Beine, Füße): ein Schutzanzug, keine Kampfrüstung (Entscheidung 59). */
    public static final int[] DEFENSE = {1, 3, 2, 1};
    public static final int ENCHANTABILITY = 10;
    /** Blutabnahme an Infizierten ohne Handschutz: Ansteckungsrisiko (Entscheidung 61). */
    public static final float HANDLING_RISK = 0.10f;
    /** Integrität wird nur alle 5 s neu berechnet, wenn Curios-Slots im Spiel sind (kein Curios-Event ohne API). */
    public static final int CURIOS_RECHECK_TICKS = 100;

    /** Pflichtteile je Version: 6 mit Curios, sonst 4. */
    public static int requiredParts(boolean curios) {
        return curios ? 6 : 4;
    }

    /** Integrität 0..1 = Summe der Haltbarkeits-Anteile der getragenen Teile / Pflichtteile; fehlende Teile zählen 0. */
    public static float integrity(float[] wornFractions, int requiredParts) {
        float sum = 0;
        for (float f : wornFractions) sum += Math.max(0f, Math.min(1f, f));
        return requiredParts <= 0 ? 0f : Math.min(1f, sum / requiredParts);
    }

    /** Wirksamer Schutz 0..1 laut Tabelle 2.2. */
    public static float protection(float integrity) {
        if (integrity >= 0.9999f) return 1f;
        if (integrity >= 0.9f) return 0.95f + (integrity - 0.9f) / 0.1f * 0.045f; // 95 … 99,5 %
        if (integrity >= 0.5f) return integrity;
        return integrity / 2f;
    }

    /**
     * Faktor auf eine Ansteckungschance: 1 − Schutz. Bei vollem Schutz bleibt für Superviren (Kampfstoffe)
     * das Restrisiko {@code supervirusChance}.
     */
    public static float chanceFactor(float integrity, boolean supervirus, float supervirusChance) {
        float p = protection(integrity);
        if (p >= 1f) return supervirus ? supervirusChance : 0f;
        return 1f - p;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: BioSeal-Anzug: Integrität und wirksamer Schutz (gemeinsamer Kern)
 */
