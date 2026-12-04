package com.victoriamangles.genesis.core;

import com.victoriamangles.genesis.core.GeneticsEnums.GeneRarity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * Programme von Inkubator, DNA Analyser und DNA Breeder (Spezifikation 3.2–3.4).
 * Eingänge als {@link Stack}; Ausgänge wie bei der Zentrifuge als {@link CentrifugeRecipes.Output}.
 */
public final class LabRecipes {

    private LabRecipes() {}

    /** Die drei Labor-Maschinen: Eingangs-Slots, Temperaturregler, RF gesamt, Dauer in Ticks, Block-ID. */
    public enum Machine {
        INCUBATOR("incubator", 2, true, 1000, 3600),
        ANALYSER("dna_analyser", 1, false, 1000, 3600),
        BREEDER("dna_breeder", 3, false, 2000, 6000),
        WARHEADS("military_warheads_table", 2, false, 500, 2400),
        DESINFECTOR("desinfector", 2, false, 500, 2400),
        GALENICA("galenica_table", 3, false, 100, 200);

        public final String id;
        public final int inputs;
        public final boolean temperature;
        public final int energy;
        public final int duration;

        Machine(String id, int inputs, boolean temperature, int energy, int duration) {
            this.id = id; this.inputs = inputs; this.temperature = temperature; this.energy = energy; this.duration = duration;
        }

        public static Machine byId(String id) {
            for (Machine m : values()) if (m.id.equals(id)) return m;
            return null;
        }
    }

    /** Platzhalter-Item: kontaminierte Waffe im Desinfector bzw. deren gereinigte Kopie. */
    public static final String CONTAMINATED = "contaminated_weapon", CLEANED = "cleaned_weapon";

    /** Inhalt eines Eingangs-Slots; {@code item == null} = leer. */
    public record Stack(String item, int count, SampleInfo info) {
        public static final Stack EMPTY = new Stack(null, 0, new SampleInfo());
        public boolean is(String path) { return path.equals(item); }
    }

    /** Ergebnis eines Laufs: wie viel je Eingang verbraucht wird, Ausgänge, und ob er misslungen ist. */
    public record Result(int[] consume, List<CentrifugeRecipes.Output> outputs, boolean failed) {}

    /** Gene einer Plasmid-Spritze (mehrere durch Komma getrennt). */
    public static List<String> genes(SampleInfo s) {
        List<String> out = new ArrayList<>();
        for (String g : s.gene.split(",")) if (!g.isBlank()) out.add(g.trim());
        return out;
    }

    /** Eigenes Spritzen-Item eines Launch-Gens (gene_<name>)? */
    public static boolean isGeneItem(String item) {
        if (item == null) return false;
        for (GenesisIds.Entry e : GenesisIds.ITEMS) if (e.group() == GenesisIds.Group.GENE && e.id().equals(item)) return true;
        return false;
    }

    /** Gene einer Spritze: Launch-Gen-Item = sein Gen, allgemeine Spritze = Gene aus den Daten. */
    public static List<String> genes(String item, SampleInfo s) {
        return isGeneItem(item) ? List.of(item) : "plasmid_syringe_filled".equals(item) ? genes(s) : List.of();
    }

    private static boolean geneSyringe(Stack s) {
        return !genes(s.item(), s.info()).isEmpty();
    }

    /** Menge Gen-Material aus einer Analyse: häufig 4, selten 2, episch/legendär 1 (Entscheidung 43). */
    public static int analysisYield(GeneRarity r) {
        if (r == null) return 1;
        return switch (r) {
            case COMMON, UNCOMMON -> 4;
            case RARE -> 2;
            default -> 1;
        };
    }

    // ------------------------------------------------------------------ Start-Prüfung

    /** Programm-ID zu Eingängen und Zieltemperatur oder null (Maschine startet nicht). */
    public static String match(Machine m, Stack[] in, int targetTemp) {
        return switch (m) {
            case INCUBATOR -> incubator(in, targetTemp);
            case ANALYSER -> analyser(in[0]);
            case BREEDER -> breeder(in);
            case WARHEADS -> warheads(in);
            case DESINFECTOR -> in[0].is(CONTAMINATED) && in[1].is("soap") ? "clean" : null;
            case GALENICA -> {
                GalenicaRecipes.Recipe r = GalenicaRecipes.find(in);
                yield r == null ? null : r.id();
            }
        };
    }

    /** Military Warheads Table (3.7): Erreger-Konzentrat oder hochvirales Plasma + Hülle → Kampfstoff. */
    private static String warheads(Stack[] in) {
        Stack a = in[0], b = in[1];
        if (!a.is("pathogen_concentrate") && !a.is("plasma_viral_high")) return null;
        if (b.is("bioagent_casing_arrow")) return "arrow";
        if (b.is("bioagent_casing_grenade")) return "grenade";
        if (b.is("bioagent_casing_rpg")) return "rpg";
        return null;
    }

    /** Erreger eines Warheads-Eingangs; hochvirales Plasma ohne Daten = Infiziert. */
    public static String warheadPathogen(Stack a) {
        String p = a.info().pathogen;
        return PathogenDefinitions.byPath(p) != null ? p : PathogenDefinitions.INFECTED;
    }

    private static String incubator(Stack[] in, int t) {
        Stack a = in[0], b = in[1];
        if (b.item() == null && t == 37) {
            if (a.is("blood_culture")) return "culture";
            if (a.is("antibiogram_plate")) return "antibiogram";
        }
        if (a.is("cell_medium_clean") && b.is("plasma_clean") && t == 37) return "serum";
        if (a.is("cell_medium_clean") && b.is("plasma_infected") && t == 37) return "viral";
        if (a.is("pathogen_sample_viral") && b.is("plasma_viral_high") && t == 39) return "concentrate";
        return null;
    }

    private static String analyser(Stack a) {
        if (a.is("pathogen_sample_viral") || a.is("cerebrospinal_fluid") || a.is("plasma_infected")) return "profile";
        if ((a.is("blood_sample_mob") || a.is("lymph_fluid")) && !GeneSources.genesOf(a.info().mob).isEmpty()) return "genes";
        return null;
    }

    private static String breeder(Stack[] in) {
        Stack a = in[0], b = in[1], c = in[2];
        if (geneSyringe(a) && geneSyringe(b)) return "combine";
        // synthetic gene: herpes profile ("herpes DNA") + plasmid carrier ("enzyme carrier")
        if (a.is("pathogen_profile") && PathogenDefinitions.HERPES.equals(a.info().pathogen) && b.is("plasmid_carrier")
                && c.is("plasmid_syringe_empty")) return "cleanse";
        if (a.is("gene_material_raw") && !a.info().gene.isEmpty() && b.is("plasmid_carrier") && c.is("plasmid_syringe_empty")) {
            GeneRarity r = GeneSources.rarityOf(a.info().gene);
            int need = r == null ? GeneRarity.COMMON.dnaAmount : r.dnaAmount;
            return a.count() >= need ? "breed" : null;
        }
        return null;
    }

    /** Fehlende Menge Gen-Material für den Breeder (für die GUI), 0 = genug oder nicht zutreffend. */
    public static int missingDna(Stack a) {
        if (!a.is("gene_material_raw")) return 0;
        GeneRarity r = GeneSources.rarityOf(a.info().gene);
        int need = r == null ? GeneRarity.COMMON.dnaAmount : r.dnaAmount;
        return Math.max(0, need - a.count());
    }

    // ------------------------------------------------------------------ Ergebnis

    /**
     * Ergebnis eines fertigen Laufs.
     *
     * @param purity  Reinheit des Laufs (Inkubator: Grundwert + Temperaturgenauigkeit; sonst Reinheit des Eingangs)
     * @param rate    Erfolgsrate je Seltenheit (Config breed_success_*)
     */
    public static Result finish(Machine m, String program, Stack[] in, int purity, Random random, ToDoubleFunction<GeneRarity> rate) {
        return switch (m) {
            case DESINFECTOR -> new Result(new int[]{1, 1}, List.of(new CentrifugeRecipes.Output(CLEANED, 1, new SampleInfo())), false);
            case GALENICA -> {
                GalenicaRecipes.Recipe r = GalenicaRecipes.find(in);
                yield new Result(GalenicaRecipes.consume(r, in),
                        List.of(new CentrifugeRecipes.Output(r.result(), r.count(), new SampleInfo())), false);
            }
            case INCUBATOR -> incubatorResult(program, in, purity);
            case ANALYSER -> analyserResult(program, in[0], purity, random);
            case BREEDER -> breederResult(program, in, random, rate);
            case WARHEADS -> {
                BioagentRules.Form f = BioagentRules.Form.valueOf(program.toUpperCase(java.util.Locale.ROOT));
                int n = f == BioagentRules.Form.ARROW ? BioagentRules.ARROWS_PER_CASING : 1;
                yield new Result(new int[]{1, 1}, List.of(new CentrifugeRecipes.Output(
                        BioagentRules.itemId(f, warheadPathogen(in[0])), n, new SampleInfo())), false);
            }
        };
    }

    private static Result incubatorResult(String program, Stack[] in, int purity) {
        boolean plate = program.equals("culture") || program.equals("antibiogram");
        int[] use = plate ? new int[]{1, 0} : new int[]{1, 1};
        // Bebrüten hat keine "Reinheit"; die Temperatur überwacht die Maschine
        if (!plate && purity < CentrifugeRecipes.MIN_PURITY) return new Result(use, List.of(), true);
        if (plate) return new Result(use, List.of(new CentrifugeRecipes.Output(program.equals("culture") ? "culture_grown" : "antibiogram_result", 1, in[0].info().copy())), false);
        SampleInfo d = new SampleInfo();
        d.purity = purity;
        d.source = in[1].info().source;
        switch (program) {
            case "serum" -> { return new Result(use, List.of(new CentrifugeRecipes.Output("serum_base", 1, d)), false); }
            case "viral" -> {
                d.pathogen = in[1].info().pathogen; d.stage = in[1].info().stage;
                return new Result(use, List.of(new CentrifugeRecipes.Output("pathogen_sample_viral", 1, d)), false);
            }
            default -> {
                d.pathogen = in[0].info().pathogen.isEmpty() ? in[1].info().pathogen : in[0].info().pathogen;
                return new Result(use, List.of(new CentrifugeRecipes.Output("pathogen_concentrate", 1, d)), false);
            }
        }
    }

    private static Result analyserResult(String program, Stack a, int purity, Random random) {
        int[] use = {1};
        SampleInfo d = new SampleInfo();
        if (program.equals("profile")) {
            d.pathogen = a.info().pathogen.isEmpty() && a.is("cerebrospinal_fluid") ? PathogenDefinitions.INFECTED : a.info().pathogen;
            d.purity = purity;
            if (d.pathogen.isEmpty()) return new Result(use, List.of(), true);
            return new Result(use, List.of(new CentrifugeRecipes.Output("pathogen_profile", 1, d)), false);
        }
        String mob = a.info().mob;
        // Lymphe: Immun-Gene mit höherer Reinheit (+10)
        int p = Math.min(100, a.is("lymph_fluid") ? purity + 10 : purity);
        List<String> pool = p >= CentrifugeRecipes.RARE_PURITY ? GeneSources.genesOf(mob) : GeneSources.commonGenesOf(mob);
        if (pool.isEmpty() || p < CentrifugeRecipes.MIN_PURITY) return new Result(use, List.of(), true);
        d.mob = mob;
        d.gene = pool.get(random.nextInt(pool.size()));
        d.purity = p;
        return new Result(use, List.of(new CentrifugeRecipes.Output("gene_material_raw", analysisYield(GeneSources.rarityOf(d.gene)), d)), false);
    }

    private static Result breederResult(String program, Stack[] in, Random random, ToDoubleFunction<GeneRarity> rate) {
        if (program.equals("combine")) {
            Set<String> all = new LinkedHashSet<>(genes(in[0].item(), in[0].info()));
            all.addAll(genes(in[1].item(), in[1].info()));
            double chance = 1;
            for (String g : all) chance *= rate.applyAsDouble(orCommon(GeneSources.rarityOf(g)));
            if (random.nextDouble() >= chance) return new Result(new int[]{0, 1, 0}, List.of(), true); // zweite Spritze verloren
            SampleInfo d = new SampleInfo();
            d.gene = String.join(",", all);
            return new Result(new int[]{1, 1, 0}, List.of(new CentrifugeRecipes.Output("plasmid_syringe_filled", 1, d)), false);
        }
        if (program.equals("cleanse")) {
            if (random.nextDouble() >= rate.applyAsDouble(GeneRarity.LEGENDARY)) return new Result(new int[]{1, 0, 0}, List.of(), true);
            return new Result(new int[]{1, 1, 1}, List.of(new CentrifugeRecipes.Output("gene_dna_cleanse_herpes", 1, new SampleInfo())), false);
        }
        String gene = in[0].info().gene;
        GeneRarity r = orCommon(GeneSources.rarityOf(gene));
        if (random.nextDouble() >= rate.applyAsDouble(r)) return new Result(new int[]{r.dnaAmount, 0, 0}, List.of(), true); // Träger + Spritze bleiben
        SampleInfo d = new SampleInfo();
        d.purity = in[0].info().purity;
        if (isGeneItem(gene)) // Launch-Gen: eigenes Spritzen-Item (Spezifikation 1.4)
            return new Result(new int[]{r.dnaAmount, 1, 1}, List.of(new CentrifugeRecipes.Output(gene, 1, d)), false);
        d.gene = gene;
        return new Result(new int[]{r.dnaAmount, 1, 1}, List.of(new CentrifugeRecipes.Output("plasmid_syringe_filled", 1, d)), false);
    }

    private static GeneRarity orCommon(GeneRarity r) {
        return r == null ? GeneRarity.COMMON : r;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Programme von Inkubator, DNA Analyser und DNA Breeder (gemeinsamer Kern)
 */
