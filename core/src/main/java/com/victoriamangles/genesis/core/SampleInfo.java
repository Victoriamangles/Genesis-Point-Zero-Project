package com.victoriamangles.genesis.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Daten einer Probe bzw. eines Labor-Items (Blutprobe, Plasma, Gen-Material).
 * Reines Java; die Versionen speichern die Felder als NBT (1.20.1) bzw. CustomData-Component (26.3)
 * unter den Schlüsseln {@code K_*}.
 */
public final class SampleInfo {

    public static final String K_PATHOGEN = "pathogen";
    public static final String K_STAGE = "stage";
    public static final String K_SOURCE = "source";
    public static final String K_MOB = "mob";
    public static final String K_GENE = "gene";
    public static final String K_PURITY = "purity";
    public static final String K_CRYO = "cryo";
    public static final String K_TIME = "time";
    public static final String K_HISTORY = "history";
    public static final String K_STRAIN = "strain";

    /** Erreger-Pfad ohne Namespace ("corona", "herpes", "infected") oder leer = gesund. */
    public String pathogen = "";
    /** Erreger-Stufe zum Zeitpunkt der Entnahme. */
    public int stage;
    /** Anzeigename der Quelle (Spieler oder Mob). */
    public String source = "";
    /** Entity-Typ bei Mob-Proben, z. B. "minecraft:cat". */
    public String mob = "";
    /** Gen-Pfad bei Gen-Material, z. B. "gene_night_vision". */
    public String gene = "";
    /** Genetic Purity 0–100, −1 = noch nicht bestimmt (Grundwert gilt). */
    public int purity = -1;
    /** Kryokonserviert (Zentrifuge −5 °C). */
    public boolean cryo;
    /** Spielzeit der Entnahme. */
    public long time;
    /** Durchgemachte Erreger (Kommaliste), bleibt als Antikörper nachweisbar. */
    public String history = "";
    /** Beschreibung des Stamms (leer = Wildtyp). */
    public String strain = "";

    public boolean healthy() {
        return pathogen.isEmpty();
    }

    public SampleInfo copy() {
        SampleInfo s = new SampleInfo();
        s.pathogen = pathogen; s.stage = stage; s.source = source; s.mob = mob;
        s.gene = gene; s.purity = purity; s.cryo = cryo; s.time = time; s.history = history; s.strain = strain;
        return s;
    }

    /** Alle gesetzten Felder als einfache Werte (zum Schreiben in NBT). */
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        if (!pathogen.isEmpty()) m.put(K_PATHOGEN, pathogen);
        if (stage > 0) m.put(K_STAGE, stage);
        if (!source.isEmpty()) m.put(K_SOURCE, source);
        if (!mob.isEmpty()) m.put(K_MOB, mob);
        if (!gene.isEmpty()) m.put(K_GENE, gene);
        if (purity >= 0) m.put(K_PURITY, purity);
        if (cryo) m.put(K_CRYO, true);
        if (time > 0) m.put(K_TIME, time);
        if (!history.isEmpty()) m.put(K_HISTORY, history);
        if (!strain.isEmpty()) m.put(K_STRAIN, strain);
        return m;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Daten von Proben und Labor-Items (gemeinsamer Kern)
 */
