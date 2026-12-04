package com.victoriamangles.genesis;

import com.victoriamangles.genesis.core.GeneticsEnums.OverlimitBehavior;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Config genesis-common.toml (Designdokument Abschnitt 9). Kommentare zweisprachig DE/EN.
 * Hier zunächst die Werte, die Kern-Mechaniken brauchen; weitere Schlüssel kommen mit den Systemen.
 */
public final class GenesisConfig {

    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    // --- Infektion ---
    static { B.comment("Infektion / Infection").push("infection"); }
    /** Prüfintervall in Ticks für Nähe-Ansteckung (20 = 1 Sekunde). */
    public static final ForgeConfigSpec.IntValue INFECTION_CHECK_INTERVAL = B
            .comment("DE: Pruefintervall fuer Ansteckung in Ticks (20 = 1 s, nie unter 10)", "EN: Infection proximity check interval in ticks")
            .defineInRange("infection_check_interval_ticks", 20, 10, 200);
    public static final ForgeConfigSpec.DoubleValue CORONA_CLOSE = B
            .comment("DE: Corona-Chance 1-2 Bloecke pro Pruefung (0-1)", "EN: Corona chance at 1-2 blocks per check")
            .defineInRange("corona_close_infection_chance", 0.30, 0.0, 1.0);
    public static final ForgeConfigSpec.DoubleValue CORONA_MEDIUM = B
            .comment("DE: Corona-Chance 3-5 Bloecke", "EN: Corona chance at 3-5 blocks")
            .defineInRange("corona_medium_infection_chance", 0.10, 0.0, 1.0);
    public static final ForgeConfigSpec.DoubleValue CORONA_FAR = B
            .comment("DE: Corona-Chance ueber 5 Bloecke", "EN: Corona chance beyond 5 blocks")
            .defineInRange("corona_far_infection_chance", 0.005, 0.0, 1.0);
    public static final ForgeConfigSpec.DoubleValue MASK_REDUCTION = B
            .comment("DE: Schutz der Maske (0.8 = -80 %)", "EN: Mask protection factor")
            .defineInRange("corona_mask_reduction", 0.80, 0.0, 1.0);
    public static final ForgeConfigSpec.DoubleValue ZOMBIE_CONTACT_RADIUS = B
            .comment("DE: Kontaktradius Zombievirus in Bloecken (Pflichtwert, max 4)", "EN: Zombie virus contact radius")
            .defineInRange("zombie_contact_radius", 1.5, 0.5, 4.0);
    public static final ForgeConfigSpec.IntValue CORONA_MAX_DISTANCE = B
            .comment("DE: Größte Entfernung (Blöcke), in der Corona noch übertragen wird (über 5 Blöcke gilt die Fern-Chance)",
                     "EN: Max distance (blocks) for corona transmission (beyond 5 blocks the far chance applies)")
            .defineInRange("corona_max_distance", 16, 6, 64);
    public static final ForgeConfigSpec.IntValue VACCINE_DURATION = B
            .comment("DE: Schutzdauer der Impfung in Ticks (864000 = 12 h Spielzeit)", "EN: Vaccine protection in ticks (864000 = 12 h game time)")
            .defineInRange("vaccine_duration_ticks", 864000, 1200, 8640000);
    public static final ForgeConfigSpec.IntValue ANTIPYRETIC_DURATION = B
            .comment("DE: Wirkdauer des Fiebersenkers in Ticks (6000 = 5 Min.)", "EN: Antipyretic duration in ticks (6000 = 5 min)")
            .defineInRange("antipyretic_duration_ticks", 6000, 200, 72000);
    public static final ForgeConfigSpec.IntValue MEDKIT_SUPPRESS_DURATION = B
            .comment("DE: Medi Kit unterdrückt Symptome so viele Ticks (6000 = 5 Min.)", "EN: Medkit suppresses symptoms for this many ticks")
            .defineInRange("medkit_symptom_suppress_ticks", 6000, 0, 72000);
    public static final ForgeConfigSpec.DoubleValue ZOMBIE_BITE_CHANCE = B
            .comment("DE: Chance, dass ein Zombie-Angriff mit „Infiziert“ ansteckt", "EN: Chance a zombie attack infects")
            .defineInRange("zombie_bite_infection_chance", 0.99, 0.0, 1.0);
    public static final ForgeConfigSpec.BooleanValue ZOMBIE_BROADCAST = B
            .comment("DE: Server-Nachricht, wenn ein Spieler zombifiziert", "EN: Broadcast when a player zombifies")
            .define("zombie_broadcast_message", true);
    static { B.pop(); }

    // --- Gene ---
    static { B.comment("Gene / Genes").push("genes"); }
    public static final ForgeConfigSpec.IntValue GENE_LIMIT = B
            .comment("DE: Gen-Limit pro Spieler (absolutes Maximum 20)", "EN: Gene limit per player (hard max 20)")
            .defineInRange("gene_limit_default", 10, 1, 20);
    public static final ForgeConfigSpec.BooleanValue GENES_KEPT_ON_DEATH = B
            .comment("DE: Bleiben Gene nach dem Tod erhalten?", "EN: Keep genes on death?")
            .define("genes_kept_on_death", true);
    public static final ForgeConfigSpec.EnumValue<OverlimitBehavior> GENE_OVERLIMIT = B
            .comment("DE: Verhalten am Gen-Limit: REJECT (ablehnen) oder REPLACE_OLDEST (ältestes ersetzen)",
                     "EN: Behaviour at the gene limit: REJECT or REPLACE_OLDEST")
            .defineEnum("gene_overlimit_behavior", OverlimitBehavior.REJECT);
    public static final ForgeConfigSpec.BooleanValue HERPES_CLEARED_ON_DEATH = B
            .comment("DE: Entfernt der Tod Herpes? (Standard nein, Herpes ist lebenslang)",
                     "EN: Does death clear herpes? (default no, herpes is lifelong)")
            .define("herpes_cleared_on_death", false);
    public static final ForgeConfigSpec.DoubleValue BREED_COMMON = breed("common", 1.00);
    public static final ForgeConfigSpec.DoubleValue BREED_UNCOMMON = breed("uncommon", 0.80);
    public static final ForgeConfigSpec.DoubleValue BREED_RARE = breed("rare", 0.40);
    public static final ForgeConfigSpec.DoubleValue BREED_EPIC = breed("epic", 0.10);
    public static final ForgeConfigSpec.DoubleValue BREED_LEGENDARY = breed("legendary", 0.02);
    static { B.pop(); }

    private static ForgeConfigSpec.DoubleValue breed(String rarity, double def) {
        return B.comment("DE: Erfolgsrate des DNA Breeders für Gene der Seltenheit " + rarity,
                         "EN: DNA Breeder success rate for " + rarity + " genes")
                .defineInRange("breed_success_" + rarity, def, 0.0, 1.0);
    }

    /** Erfolgsrate des Breeders je Seltenheit (Spezifikation 3.4). */
    public static double breedSuccess(com.victoriamangles.genesis.core.GeneticsEnums.GeneRarity r) {
        return switch (r) {
            case COMMON -> BREED_COMMON.get();
            case UNCOMMON -> BREED_UNCOMMON.get();
            case RARE -> BREED_RARE.get();
            case EPIC -> BREED_EPIC.get();
            case LEGENDARY -> BREED_LEGENDARY.get();
        };
    }

    // --- Server ---
    static { B.comment("Server / Multiplayer").push("server"); }
    public static final ForgeConfigSpec.BooleanValue ALLOW_PVP_BIOWEAPONS = B
            .comment("DE: Kampfstoffe infizieren Spieler", "EN: Bioweapons infect players")
            .define("allow_pvp_bioweapons", false);
    public static final ForgeConfigSpec.DoubleValue BIOAGENT_CLOUD_RADIUS = B
            .comment("DE: Radius der Kampfstoff-Wolke in Blöcken", "EN: Bioagent cloud radius in blocks")
            .defineInRange("bioagent_cloud_radius", 2.5, 0.5, 10.0);
    public static final ForgeConfigSpec.DoubleValue BIOSEAL_SUPERVIRUS = B
            .comment("DE: Restrisiko trotz voll intaktem BioSeal-Anzug bei Superviren (Kampfstoffe)", "EN: Residual risk of a fully intact BioSeal suit against superviruses")
            .defineInRange("bioseal_supervirus_chance", 0.02, 0.0, 1.0);
    public static final ForgeConfigSpec.IntValue SAMPLE_SPOIL_MINUTES = B
            .comment("DE: Blut/Lymphe verderben nach X Minuten ohne Kryo (0 = nie)", "EN: Blood/lymph spoil after X minutes without cryo (0 = never)")
            .defineInRange("sample_spoil_minutes", 0, 0, 10000);
    public static final ForgeConfigSpec.BooleanValue VACCINE_CONSENT = B
            .comment("DE: Impfen anderer Spieler braucht Zustimmung", "EN: Vaccinating others requires consent")
            .define("vaccine_requires_consent", false);
    public static final ForgeConfigSpec.BooleanValue BLOOD_CONSENT = B
            .comment("DE: Blutabnahme bei anderen Spielern braucht Zustimmung", "EN: Blood sampling others requires consent")
            .define("blood_sample_requires_consent", false);
    public static final ForgeConfigSpec.BooleanValue SEASONS_ENABLED = B
            .comment("DE: Jahreszeiten (Serene Seasons) wirken auf Fieber und Maschinen", "EN: Seasons (Serene Seasons) affect fever and machines")
            .define("seasons_enabled", true);
    public static final ForgeConfigSpec.BooleanValue HORROR_EVENTS = B
            .comment("DE: The Knocker erscheint bei Infektion Stufe 5 (nur wenn installiert)", "EN: The Knocker appears at infection stage 5 (only if installed)")
            .define("horror_events", true);
    static { B.pop(); }

    public static final ForgeConfigSpec.DoubleValue OUTBREAK_CHANCE = B.comment("Chance je 5 Minuten, dass in einem Dorf in Spielernaehe eine Krankheit ausbricht (0 = aus)").defineInRange("village_outbreak_chance", 0.08, 0.0, 1.0);

    public static final ForgeConfigSpec SPEC = B.build();

    private GenesisConfig() {}
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Config-Definition genesis-common.toml (1.20.1)
 */
