package com.victoriamangles.genesis.core;

/** Wirkung der Jahreszeiten (Serene Seasons, optional). Namen wie im Season-Enum der Mod. */
public final class SeasonRules {

    private SeasonRules() {}

    /** Faktor auf den Fieberanstieg: Kälte −30 %, Hitze +20 % (4.2). */
    public static float feverRiseFactor(String season) {
        return "WINTER".equals(season) ? 0.7f : "SUMMER".equals(season) ? 1.2f : 1f;
    }

    /** Verschiebung der Umgebungstemperatur der Maschinen in °C (Entscheidung 73). */
    public static float ambientOffset(String season) {
        return switch (season) {
            case "WINTER" -> -8f;
            case "SUMMER" -> 6f;
            case "AUTUMN" -> -2f;
            default -> 0f;
        };
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Wirkung der Jahreszeiten (gemeinsamer Kern)
 */
