package com.victoriamangles.genesis.core;

import java.util.Map;

/** Laborwissen für Kultur, Gramfärbung und Antibiogramm (vereinfachte, typische Muster). */
public final class Diagnostics {

    private Diagnostics() {}

    /** Wirkstoffe der Testplättchen in fester Reihenfolge. */
    public static final String[] DRUGS = {"penicillin", "cefoxitin", "ceftriaxone", "ciprofloxacin", "doxycycline", "vancomycin"};

    /** gram: "+", "-" oder "fungus"; shape: Form im Gram-Präparat; zones: je Wirkstoff S, I oder R (leer = kein Antibiogramm). */
    public record Culture(String gram, String shape, String zones) {}

    private static final Map<String, Culture> GROWS = Map.ofEntries(
            Map.entry("plague", new Culture("-", "rods", "RRSSSR")),
            Map.entry("meningococcal", new Culture("-", "diplococci", "SRSSIR")),
            Map.entry("pneumococcal", new Culture("+", "diplococci", "SSSISS")),
            Map.entry("mrsa", new Culture("+", "clusters", "RRRRSS")),
            Map.entry("wound_infection", new Culture("+", "clusters", "RSSSSS")),
            Map.entry("salmonellosis", new Culture("-", "rods", "RRSSIR")),
            Map.entry("typhoid", new Culture("-", "rods", "RRSRIR")),
            Map.entry("brucellosis", new Culture("-", "coccobacilli", "RRIISR")),
            Map.entry("cryptococcosis", new Culture("+", "yeast", "")),
            Map.entry("histoplasmosis", new Culture("fungus", "yeast", "")));

    /** Kultur zum Erreger (Pfad ohne Namensraum) oder null, wenn aus Blut auf Agar nichts wächst. */
    public static Culture culture(String pathogen) {
        return pathogen == null || pathogen.isEmpty() ? null : GROWS.get(pathogen.substring(pathogen.indexOf(':') + 1));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Kultur, Gramfärbung, Antibiogramm (gemeinsamer Kern)
 */
