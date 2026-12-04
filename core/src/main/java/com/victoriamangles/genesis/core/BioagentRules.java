package com.victoriamangles.genesis.core;

/**
 * Biologische Kampfstoffe (2.5, 3.7–3.9): Zuordnung Item ↔ Erreger, Wolken-Werte, Warheads-Ausbeute.
 * Umsetzung mit Vanilla-Entities (Pfeil, Wurfgeschoss, AreaEffectCloud) plus Erreger-Markierung (Entscheidung 64).
 */
public final class BioagentRules {

    /** Fiktive Daten-Erreger mit eigenem Kampfstoff: Namensteil im Item und Erreger-ID. */
    private static final java.util.Map<String, String> EXTRA = java.util.Map.of(
            "spore", "spore_fever", "frost", "frost_blight", "ender", "ender_resonance");

    private BioagentRules() {}

    public enum Form { ARROW, GRENADE, RPG }

    /** Kampfstoff: Form + Erreger-Pfad (corona, infected, herpes). */
    public record Bioagent(Form form, String pathogen) {}

    /** Jede Sekunde 30 % Ansteckung im Wolken-Radius (3.9). */
    public static final float CLOUD_CHANCE_PER_SECOND = 0.30f;
    public static final int CLOUD_MIN_TICKS = 60 * 20, CLOUD_MAX_TICKS = 120 * 20;
    /** Pfeile je Hülle (Entscheidung 65). */
    public static final int ARROWS_PER_CASING = 4;
    /** Schlüssel der Markierung an Pfeil, Wurfgeschoss und Wolke (Persistent Data). */
    public static final String TAG = "genesis_bioagent";

    /** Item-Namensteil je Erreger: Infiziert heißt beim Kampfstoff „zombie“. */
    public static String agentName(String pathogen) {
        if (PathogenDefinitions.INFECTED.equals(pathogen)) return "zombie";
        for (var e : EXTRA.entrySet()) if (e.getValue().equals(pathogen)) return e.getKey();
        return pathogen;
    }

    public static String pathogenOf(String agentName) {
        return "zombie".equals(agentName) ? PathogenDefinitions.INFECTED : EXTRA.getOrDefault(agentName, agentName);
    }

    /** Kampfstoff zur Item-ID oder null (Hüllen und andere Items). */
    public static Bioagent parse(String item) {
        if (item == null || !item.startsWith("bioagent_") || item.startsWith("bioagent_casing")) return null;
        String[] p = item.split("_");
        if (p.length != 3) return null;
        Form f = switch (p[1]) {
            case "arrow" -> Form.ARROW;
            case "grenade" -> Form.GRENADE;
            case "rpg" -> Form.RPG;
            default -> null;
        };
        String path = pathogenOf(p[2]);
        return f == null || PathogenDefinitions.byPath(path) == null && !EXTRA.containsValue(path) ? null : new Bioagent(f, path);
    }

    public static String itemId(Form form, String pathogen) {
        return "bioagent_" + form.name().toLowerCase(java.util.Locale.ROOT) + "_" + agentName(pathogen);
    }

    /** Farben: Herpes lila, Zombie grün, Corona orange (2.5). */
    public static int color(String pathogen) {
        return switch (pathogen) {
            case PathogenDefinitions.HERPES -> 0x9B4DCA;
            case PathogenDefinitions.INFECTED -> 0x4CAF50;
            case "spore_fever" -> 0xB5A642;
            case "frost_blight" -> 0x4FC3F7;
            case "ender_resonance" -> 0xD5379E;
            default -> 0xFF8C1A;
        };
    }

    /** Erzeugt ein Pfeil-Treffer am Block eine Wolke? Nur Corona (2.5). */
    public static boolean arrowCloudOnBlock(String pathogen) {
        return PathogenDefinitions.CORONA.equals(pathogen);
    }

    public static int cloudTicks(java.util.Random r) {
        return CLOUD_MIN_TICKS + r.nextInt(CLOUD_MAX_TICKS - CLOUD_MIN_TICKS + 1);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Biologische Kampfstoffe: Item-Zuordnung, Wolke, Farben (gemeinsamer Kern)
 */
