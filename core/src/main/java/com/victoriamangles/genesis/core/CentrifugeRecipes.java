package com.victoriamangles.genesis.core;

import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Rezepte der Zentrifuge (Spezifikation 3.1). Ein Rezept gilt nur, wenn Eingang UND eingestellte Zieltemperatur passen
 * (Start-Regel). Ausgänge werden als Item-Pfad + Menge + Daten beschrieben; die Version baut daraus den ItemStack.
 */
public final class CentrifugeRecipes {

    private CentrifugeRecipes() {}

    /** Ein Ausgang. {@code item} ist der Item-Pfad im Namespace genesis, {@code null} = Eingang kopieren (Kryo). */
    public record Output(String item, int count, SampleInfo data) {}

    public enum Recipe {
        PLASMA_CLEAN(20), PLASMA_CONCENTRATE(4), CRYO(-5), PLASMA_INFECTED(37), LYMPH(30),
        PLASMA_VIRAL_HIGH(39), CEREBROSPINAL(39), GENE_ISOLATION(45), PCR(55);

        public final int temp;

        Recipe(int temp) { this.temp = temp; }

        /** Gesamtenergie laut Formel 1000 + |T| × 100 (Kühlung kostet wie Heizen). */
        public int energy() {
            return GenesisMath.centrifugeEnergy(1000, 100, temp, true);
        }
    }

    /** Items, die als Probe gelten (für die Kryokonservierung). */
    public static final Set<String> SAMPLES = Set.of("blood_sample_player", "blood_sample_mob", "plasma_clean",
            "plasma_infected", "plasma_viral_high", "plasma_concentrate", "lymph_fluid", "cerebrospinal_fluid",
            "gene_material_raw", "pathogen_sample_viral", "pathogen_sample_bacterial", "pathogen_concentrate", "serum_base");

    /** Blood and lymph spoil after maxTicks unless cryo preserved; 0 = never (config). */
    public static boolean spoiled(String item, SampleInfo in, long now, long maxTicks) {
        if (maxTicks <= 0 || item == null || in == null || in.cryo || in.time <= 0) return false;
        return (item.startsWith("blood_sample") || item.equals("lymph_fluid")) && now - in.time > maxTicks;
    }

    /**
     * Rezept zu Eingang und Zieltemperatur oder null (dann startet die Maschine nicht).
     *
     * @param item  Item-Pfad des Eingangs (nur Namespace genesis zählt)
     */
    public static Recipe match(String item, SampleInfo in, int targetTemp) {
        if (item == null || in == null) return null;
        switch (targetTemp) {
            case -5: return SAMPLES.contains(item) && !in.cryo ? Recipe.CRYO : null;
            case 4: return item.equals("plasma_clean") ? Recipe.PLASMA_CONCENTRATE : null;
            case 20: return item.equals("blood_sample_player") && in.healthy() ? Recipe.PLASMA_CLEAN : null;
            case 30: return item.equals("blood_sample_mob") && GeneSources.isMammal(in.mob) ? Recipe.LYMPH : null;
            case 37: return item.equals("blood_sample_player")
                    && (in.pathogen.equals(PathogenDefinitions.CORONA) || in.pathogen.equals(PathogenDefinitions.HERPES))
                    ? Recipe.PLASMA_INFECTED : null;
            case 39:
                if (item.equals("blood_sample_player") && in.pathogen.equals(PathogenDefinitions.INFECTED)) return Recipe.PLASMA_VIRAL_HIGH;
                return item.equals("blood_sample_mob") && GeneSources.ZOMBIES.contains(in.mob) ? Recipe.CEREBROSPINAL : null;
            case 45: return item.equals("blood_sample_mob") && !GeneSources.rareGenesOf(in.mob).isEmpty() ? Recipe.GENE_ISOLATION : null;
            case 55: return item.equals("gene_material_raw") && !in.gene.isEmpty() ? Recipe.PCR : null;
            default: return null;
        }
    }

    /** Grundwert der Reinheit: gesetzte Reinheit, sonst rein 70, infiziert 50, hochviral 30. */
    public static int basePurity(String item, SampleInfo in) {
        if (in.purity >= 0) return in.purity;
        if (item.equals("plasma_viral_high")) return 30;
        if (!in.healthy() || GeneSources.ZOMBIES.contains(in.mob)) return 50;
        return 70;
    }

    /** Ab dieser Reinheit sind seltene Gene möglich. */
    public static final int RARE_PURITY = 90;
    /** Unter dieser Reinheit wird der Ausgang vernichtet (außer Kryo). */
    public static final int MIN_PURITY = 50;

    /**
     * Ausgänge eines fertigen Laufs. Leere Liste = Ausgang vernichtet (Reinheit zu gering / kein passendes Gen).
     *
     * @param purity  Endreinheit des Laufs 0–100
     */
    public static List<Output> results(Recipe r, String item, SampleInfo in, int purity, Random random) {
        if (r == Recipe.CRYO) {
            SampleInfo d = in.copy();
            d.cryo = true;
            return List.of(new Output(null, 1, d));
        }
        if (purity < MIN_PURITY) return List.of();
        SampleInfo d = new SampleInfo();
        d.source = in.source;
        d.time = in.time;
        d.purity = purity;
        switch (r) {
            case PLASMA_CLEAN: return List.of(new Output("plasma_clean", 1, d));
            case PLASMA_CONCENTRATE: return List.of(new Output("plasma_concentrate", 1, d));
            case PLASMA_INFECTED:
                d.pathogen = in.pathogen; d.stage = in.stage;
                return List.of(new Output("plasma_infected", 1, d));
            case PLASMA_VIRAL_HIGH:
                d.pathogen = in.pathogen; d.stage = in.stage;
                return List.of(new Output("plasma_viral_high", 1, d));
            case CEREBROSPINAL:
                d.pathogen = PathogenDefinitions.INFECTED; d.mob = in.mob;
                return List.of(new Output("cerebrospinal_fluid", 1, d));
            case LYMPH:
                d.mob = in.mob;
                return List.of(new Output("lymph_fluid", 1, d));
            case GENE_ISOLATION: {
                List<String> pool = purity >= RARE_PURITY ? GeneSources.rareGenesOf(in.mob) : GeneSources.commonGenesOf(in.mob);
                if (pool.isEmpty()) return List.of();
                d.mob = in.mob;
                d.gene = pool.get(random.nextInt(pool.size()));
                return List.of(new Output("gene_material_raw", 1, d));
            }
            case PCR: {
                d.gene = in.gene; d.mob = in.mob;
                d.purity = Math.max(0, Math.min(purity, basePurity(item, in)) - 10);
                if (d.purity < MIN_PURITY) return List.of();
                return List.of(new Output("gene_material_raw", 2, d));
            }
            default: return List.of();
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Rezepte, Reinheit und Ausgänge der Zentrifuge (gemeinsamer Kern)
 */
