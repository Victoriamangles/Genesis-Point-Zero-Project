package com.victoriamangles.genesis.core;

import java.util.Map;
import java.util.Set;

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

    /** Antigen-Schnelltests, wie es sie wirklich gibt. */
    public static final Set<String> RAPID = Set.of("corona", "influenza", "rsv", "strep_throat", "malaria", "dengue", "rotavirus", "norovirus");
    /** Im Stuhlpräparat mikroskopisch erkennbar (Wurmeier, Zysten). */
    public static final Set<String> STOOL_MICRO = Set.of("tapeworm", "ascariasis", "hookworm", "schistosomiasis", "giardiasis", "amoebiasis", "cryptosporidiosis");
    private static final Set<String> STOOL = Set.of("norovirus", "rotavirus", "salmonellosis", "cholera", "ehec", "shigellosis", "campylobacter", "typhoid",
            "hepatitis_a", "polio", "tapeworm", "ascariasis", "hookworm", "schistosomiasis", "giardiasis", "amoebiasis", "cryptosporidiosis");
    private static final Set<String> SWAB = Set.of("corona", "influenza", "rsv", "common_cold", "measles", "mumps", "rubella", "pertussis", "strep_throat",
            "diphtheria", "tuberculosis", "chickenpox", "herpes", "mrsa", "wound_infection", "trachoma", "meningococcal", "pneumococcal");
    private static final Set<String> BLOOD = Set.of("infected", "corona", "hepatitis_b", "hepatitis_c", "dengue", "zika", "west_nile", "yellow_fever",
            "chikungunya", "hemorrhagic_fever", "hantavirus", "mononucleosis", "malaria", "borreliosis", "leptospirosis", "plague", "meningococcal",
            "pneumococcal", "toxoplasmosis", "sleeping_sickness", "histoplasmosis", "brucellosis", "mrsa", "typhoid");
    /** Ohne brauchbaren Antikörpertest: reine Giftwirkung, oberflächliche Infektionen. */
    private static final Set<String> NO_ANTIBODIES = Set.of("tetanus", "botulism", "cholera", "athletes_foot", "ringworm", "candidiasis", "head_lice",
            "common_cold", "wound_infection", "mrsa", "trachoma", "sporotrichosis");

    /** An das Gesundheitsamt meldepflichtig (vereinfacht nach dem deutschen Infektionsschutzgesetz). */
    public static final Set<String> NOTIFIABLE = Set.of("measles", "mumps", "rubella", "chickenpox", "pertussis", "diphtheria", "polio", "tuberculosis",
            "cholera", "typhoid", "plague", "rabies", "botulism", "meningococcal", "hepatitis_a", "hepatitis_b", "hepatitis_c", "hemorrhagic_fever",
            "salmonellosis", "ehec", "shigellosis", "campylobacter", "influenza", "corona", "norovirus", "rotavirus", "legionellosis", "leptospirosis", "brucellosis");

    public static String bare(String id) {
        return id == null ? "" : id.substring(id.indexOf(':') + 1);
    }

    /** Findet die PCR den Erreger in dieser Probenart? material: blood, swab, stool. */
    public static boolean pcr(String material, String pathogen) {
        String p = bare(pathogen);
        return (material.equals("blood") ? BLOOD : material.equals("swab") ? SWAB : STOOL).contains(p);
    }

    public static boolean antibodies(String pathogen) {
        String p = bare(pathogen);
        return !p.isEmpty() && !NO_ANTIBODIES.contains(p);
    }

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
