package com.victoriamangles.genesis.core;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Vanilla-Tierquellen der Gene (Spezifikation 5.4) und Mob-Gruppen für die Zentrifuge.
 * Pack-Tiere (nur 1.20.1) kommen mit dem DNA Analyser als Datapack-JSON dazu (Schritt 7).
 */
public final class GeneSources {

    private GeneSources() {}

    /** Mob → Gene (Pfade), Reihenfolge = Tabelle 5.4. */
    public static final Map<String, List<String>> VANILLA = Map.ofEntries(
        Map.entry("minecraft:bat", List.of("gene_corona_immunity")),
        Map.entry("minecraft:cat", List.of("gene_herpes_suppression", "gene_night_vision", "gene_fall_damage")),
        Map.entry("minecraft:ocelot", List.of("gene_herpes_suppression")),
        Map.entry("minecraft:pig", List.of("gene_zombie_resistance")),
        Map.entry("minecraft:hoglin", List.of("gene_zombie_resistance")),
        Map.entry("minecraft:camel", List.of("gene_fever_tolerance")),
        Map.entry("minecraft:elder_guardian", List.of("gene_broad_immunity")),
        Map.entry("minecraft:horse", List.of("gene_speed_boost")),
        Map.entry("minecraft:axolotl", List.of("gene_water_breath", "gene_regeneration")),
        Map.entry("minecraft:goat", List.of("gene_jump_boost")),
        Map.entry("minecraft:rabbit", List.of("gene_jump_boost")),
        Map.entry("minecraft:sniffer", List.of("gene_mining_speed")),
        Map.entry("minecraft:armadillo", List.of("gene_mining_speed")),
        Map.entry("minecraft:polar_bear", List.of("gene_strength", "gene_temperature_adapt")),
        Map.entry("minecraft:chicken", List.of("gene_fall_damage")),
        Map.entry("minecraft:wolf", List.of("gene_pathogen_detect")),
        Map.entry("minecraft:fox", List.of("gene_temperature_adapt")),
        Map.entry("minecraft:dolphin", List.of("gene_water_breath")),
        Map.entry("minecraft:turtle", List.of("gene_water_breath")),
        Map.entry("minecraft:frog", List.of("gene_jump_boost")),
        Map.entry("minecraft:donkey", List.of("gene_speed_boost")),
        Map.entry("minecraft:mule", List.of("gene_speed_boost")),
        Map.entry("minecraft:panda", List.of("gene_strength")),
        Map.entry("minecraft:llama", List.of("gene_fever_tolerance")),
        Map.entry("minecraft:strider", List.of("gene_temperature_adapt")),
        Map.entry("minecraft:parrot", List.of("gene_fall_damage")),
        Map.entry("minecraft:glow_squid", List.of("gene_night_vision"))
    );

    /** Säugetiere (Zentrifuge 30 °C → Lymphflüssigkeit). */
    public static final Set<String> MAMMALS = Set.of(
        "minecraft:bat", "minecraft:cat", "minecraft:ocelot", "minecraft:pig", "minecraft:hoglin", "minecraft:camel",
        "minecraft:horse", "minecraft:donkey", "minecraft:mule", "minecraft:llama", "minecraft:trader_llama",
        "minecraft:goat", "minecraft:rabbit", "minecraft:polar_bear", "minecraft:wolf", "minecraft:fox",
        "minecraft:cow", "minecraft:mooshroom", "minecraft:sheep", "minecraft:panda", "minecraft:dolphin",
        "minecraft:armadillo", "minecraft:villager", "minecraft:wandering_trader");

    /** Zombie- und Infiziert-Mobs (Zentrifuge 39 °C → Rückenmarksflüssigkeit). */
    public static final Set<String> ZOMBIES = Set.of(
        "minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager",
        "minecraft:zombified_piglin", "minecraft:zoglin", "minecraft:wither_skeleton");

    private static volatile Map<String, List<String>> extra = Map.of();
    private static volatile Set<String> extraMammals = Set.of();

    /** Zusätzliche Quellen aus data/&lt;ns&gt;/gene_sources/ (Pack-Mods, Addons). */
    public static void replaceExtra(Map<String, List<String>> sources, Set<String> mammals) {
        extra = Map.copyOf(sources);
        extraMammals = Set.copyOf(mammals);
    }

    public static boolean isMammal(String mob) {
        return MAMMALS.contains(mob) || extraMammals.contains(mob);
    }

    /** Gene eines Mobs (leer, wenn keine bekannt). */
    public static List<String> genesOf(String mob) {
        List<String> base = VANILLA.getOrDefault(mob, List.of()), more = extra.get(mob);
        if (more == null) return base;
        return java.util.stream.Stream.concat(base.stream(), more.stream()).distinct().toList();
    }

    /** Seltenheit eines Launch-Gens oder null. */
    public static GeneticsEnums.GeneRarity rarityOf(String genePath) {
        for (GeneDefinitions.Def d : GeneDefinitions.LAUNCH) if (d.path().equals(genePath)) return d.rarity();
        return null;
    }

    /** Gene des Mobs ab RARE (für die 45-°C-Isolation). */
    public static List<String> rareGenesOf(String mob) {
        return genesOf(mob).stream().filter(g -> {
            GeneticsEnums.GeneRarity r = rarityOf(g);
            return r != null && r.ordinal() >= GeneticsEnums.GeneRarity.RARE.ordinal();
        }).toList();
    }

    /** Gene des Mobs unter RARE (Ersatz bei zu geringer Reinheit). */
    public static List<String> commonGenesOf(String mob) {
        return genesOf(mob).stream().filter(g -> !rareGenesOf(mob).contains(g)).toList();
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Tierquellen der Gene und Mob-Gruppen (gemeinsamer Kern)
 */
