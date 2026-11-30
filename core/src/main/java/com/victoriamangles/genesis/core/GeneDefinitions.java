package com.victoriamangles.genesis.core;

import com.victoriamangles.genesis.core.GeneticsEnums.GeneCategory;
import com.victoriamangles.genesis.core.GeneticsEnums.GeneRarity;

import java.util.List;
import java.util.Map;

/**
 * Die 16 Launch-Gene (Spezifikation 5.2 und 5.3) als reine Daten.
 * Beide Minecraft-Versionen bauen daraus ihre IGene-Objekte, damit Werte nur an einer Stelle stehen.
 */
public final class GeneDefinitions {

    private GeneDefinitions() {}

    /** Dauer-Effekt eines Gens. Die Umsetzung (Minecraft-Effekt) macht die jeweilige Version. */
    public enum EffectKind { NONE, NIGHT_VISION, SPEED, WATER_BREATHING, JUMP_BOOST, HASTE, STRENGTH, REGENERATION }

    /**
     * Ein Launch-Gen.
     *
     * @param path           ID-Pfad im Namespace genesis (gleich der Item-ID)
     * @param category       Kategorie
     * @param rarity         Seltenheit (bestimmt DNA-Menge und Erfolgsrate im DNA Breeder)
     * @param effect         Dauer-Effekt, NONE wenn das Gen nur über Erreger/Events wirkt
     * @param interactions   Erreger-Pfad → Multiplikator auf die Ansteckung (0.30 = −70 %), "*" = alle Erreger
     * @param countsToLimit  false = Einmal-Effekt, wird nicht gespeichert und zählt nicht zum Gen-Limit
     * @param vanillaSource  Vanilla-Tier-Quelle (für Buch/Tooltip), "synthetic" wenn künstlich
     */
    public record Def(String path, GeneCategory category, GeneRarity rarity, EffectKind effect,
                      Map<String, Float> interactions, boolean countsToLimit, String vanillaSource) {}

    /** Erreger-Pfad als Platzhalter für "gilt für alle Erreger" (gene_broad_immunity). */
    public static final String ALL_PATHOGENS = "*";

    /** Aufteilung wie im Original: 5 Immunität, 8 Fähigkeiten, 3 Sonder (MODIFIER bleibt für Addons). */
    public static final List<Def> LAUNCH = List.of(
        new Def("gene_corona_immunity", GeneCategory.IMMUNITY, GeneRarity.RARE, EffectKind.NONE,
                Map.of(PathogenDefinitions.CORONA, 0.30f), true, "minecraft:bat"),
        new Def("gene_herpes_suppression", GeneCategory.IMMUNITY, GeneRarity.UNCOMMON, EffectKind.NONE,
                Map.of(PathogenDefinitions.HERPES, 0.20f), true, "minecraft:cat"),
        new Def("gene_zombie_resistance", GeneCategory.IMMUNITY, GeneRarity.UNCOMMON, EffectKind.NONE,
                Map.of(PathogenDefinitions.INFECTED, 0.50f), true, "minecraft:pig"),
        new Def("gene_fever_tolerance", GeneCategory.IMMUNITY, GeneRarity.UNCOMMON, EffectKind.NONE,
                Map.of(), true, "minecraft:camel"),
        new Def("gene_broad_immunity", GeneCategory.IMMUNITY, GeneRarity.LEGENDARY, EffectKind.NONE,
                Map.of(ALL_PATHOGENS, 0.75f), true, "minecraft:elder_guardian"),
        new Def("gene_night_vision", GeneCategory.ABILITY, GeneRarity.COMMON, EffectKind.NIGHT_VISION,
                Map.of(), true, "minecraft:cat"),
        new Def("gene_speed_boost", GeneCategory.ABILITY, GeneRarity.RARE, EffectKind.SPEED,
                Map.of(), true, "minecraft:horse"),
        new Def("gene_water_breath", GeneCategory.ABILITY, GeneRarity.COMMON, EffectKind.WATER_BREATHING,
                Map.of(), true, "minecraft:axolotl"),
        new Def("gene_jump_boost", GeneCategory.ABILITY, GeneRarity.UNCOMMON, EffectKind.JUMP_BOOST,
                Map.of(), true, "minecraft:goat"),
        new Def("gene_mining_speed", GeneCategory.ABILITY, GeneRarity.COMMON, EffectKind.HASTE,
                Map.of(), true, "minecraft:sniffer"),
        new Def("gene_strength", GeneCategory.ABILITY, GeneRarity.RARE, EffectKind.STRENGTH,
                Map.of(), true, "minecraft:polar_bear"),
        new Def("gene_regeneration", GeneCategory.SPECIAL, GeneRarity.RARE, EffectKind.REGENERATION,
                Map.of(), true, "minecraft:axolotl"),
        new Def("gene_fall_damage", GeneCategory.ABILITY, GeneRarity.COMMON, EffectKind.NONE,
                Map.of(), true, "minecraft:cat"),
        new Def("gene_dna_cleanse_herpes", GeneCategory.SPECIAL, GeneRarity.LEGENDARY, EffectKind.NONE,
                Map.of(), false, "synthetic"),
        new Def("gene_pathogen_detect", GeneCategory.ABILITY, GeneRarity.UNCOMMON, EffectKind.NONE,
                Map.of(), true, "minecraft:wolf"),
        new Def("gene_temperature_adapt", GeneCategory.SPECIAL, GeneRarity.UNCOMMON, EffectKind.NONE,
                Map.of(), true, "minecraft:polar_bear")
    );

    /** Regeneration laut Design: 1 Herz (2 HP) alle 10 Sekunden. */
    public static final int REGEN_INTERVAL_TICKS = 200;
    public static final float REGEN_AMOUNT = 2.0f;

    /** Corona-Stufe, ab der Atemnot das Sprung-Gen abschaltet (Entscheidung 31). */
    public static final int JUMP_OFF_CORONA_STAGE = 3;
    /** "Infiziert"-Stufe, ab der das Stärke-Gen ausfällt (5.2). */
    public static final int STRENGTH_OFF_INFECTED_STAGE = 3;
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Daten der 16 Launch-Gene (gemeinsamer Kern)
 */
