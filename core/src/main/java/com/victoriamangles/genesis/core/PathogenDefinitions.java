package com.victoriamangles.genesis.core;

import com.victoriamangles.genesis.core.GeneticsEnums.TransmissionType;

import java.util.List;

/**
 * Die Launch-Erreger (Spezifikation 4) als reine Daten.
 * "infected" ist die Zombievirus-Infektion mit allen Auslösern aus 4.1 (Entscheidung 30).
 */
public final class PathogenDefinitions {

    private PathogenDefinitions() {}

    public static final String CORONA = "corona";
    public static final String HERPES = "herpes";
    public static final String INFECTED = "infected";

    /** 1 Minute = 1200 Ticks. */
    private static final int MIN = 1200;

    /**
     * Ein Erreger.
     *
     * @param path                    ID-Pfad im Namespace genesis
     * @param transmission            Übertragungsweg
     * @param maxStage                höchste Stufe
     * @param stageTicks              Dauer je Stufe in Ticks (Index 0 = Stufe 1), 0 = unbegrenzt
     * @param incubationMin           Inkubation mindestens (Ticks)
     * @param incubationMax           Inkubation höchstens (Ticks)
     * @param contagiousInIncubation  schon in der Inkubation ansteckend
     * @param healItem                heilt Stufe 1 bis maxStage−1 (Item-Pfad), null = nicht heilbar
     * @param finalCureItem           einzige Heilung auf der letzten Stufe, null = keine
     * @param finalCureChance         Erfolgschance des finalen Heilmittels
     */
    public record Def(String path, TransmissionType transmission, int maxStage, int[] stageTicks,
                      int incubationMin, int incubationMax, boolean contagiousInIncubation,
                      String healItem, String finalCureItem, float finalCureChance) {}

    /** Stufendauern aus 4.1 (gelten auch für Corona): 10 / 10 / 20 / 5 / 5 Minuten. */
    private static final int[] FIVE_STAGES = {10 * MIN, 10 * MIN, 20 * MIN, 5 * MIN, 5 * MIN};

    public static final List<Def> LAUNCH = List.of(
        new Def(CORONA, TransmissionType.DROPLET, 5, FIVE_STAGES, 3 * MIN, 5 * MIN, true,
                "cure_corona", "cure_special", 0.30f),
        new Def(INFECTED, TransmissionType.CONTACT, 5, FIVE_STAGES, 0, 0, true,
                "medkit_normal", "cure_special", 0.30f),
        // Herpes: lebenslang latent, Stufe 1 = Ausbruch, Stufe 2 = chronisch; nicht heilbar (nur gene_dna_cleanse_herpes)
        new Def(HERPES, TransmissionType.CONTACT, 2, new int[]{0, 0}, 0, 0, true,
                null, null, 0f)
    );

    /** Definition zum Pfad oder null. */
    public static Def byPath(String path) {
        for (Def d : LAUNCH) if (d.path().equals(path)) return d;
        return null;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Daten der Launch-Erreger Corona, Infiziert, Herpes (gemeinsamer Kern)
 */
