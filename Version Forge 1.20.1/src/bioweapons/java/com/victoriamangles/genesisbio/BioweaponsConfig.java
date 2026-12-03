package com.victoriamangles.genesisbio;

import net.minecraftforge.common.ForgeConfigSpec;

public final class BioweaponsConfig {

    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.DoubleValue STRENGTH = B
            .comment("DE: Sprengkraft der Rakete als Vielfaches von TNT (Kugel-Radius = 2 Blöcke je Stufe)",
                    "EN: Rocket blast strength in multiples of TNT (sphere radius = 2 blocks per step)")
            .defineInRange("explosion_strength", 10.0, 1.0, 20.0);
    public static final ForgeConfigSpec.BooleanValue DESTROY_BLOCKS = B
            .comment("DE: false = keine Blöcke zerstören", "EN: false = the rocket breaks no blocks")
            .define("destroy_blocks", true);

    public static final ForgeConfigSpec.IntValue ARC_RANGE = B
            .comment("DE: Bis zu dieser Entfernung fliegt die Rakete sichtbar im Bogen", "EN: Up to this distance the rocket flies a visible arc")
            .defineInRange("arc_range", 500, 0, 1000);

    public static final ForgeConfigSpec.IntValue POINT_MAX = B
            .comment("DE: Größter Radius einer gebündelten Salve (Modus Punkt)", "EN: Largest radius of a focused salvo")
            .defineInRange("point_max_radius", 96, 20, 192);
    public static final ForgeConfigSpec.IntValue SPREAD_MAX = B
            .comment("DE: Größte Streuweite um das Ziel (Modus Streuen)", "EN: Largest scatter distance around the target")
            .defineInRange("spread_max_radius", 160, 0, 320);

    public static final ForgeConfigSpec.IntValue MAX_BLAST = B
            .comment("DE: Obergrenze für den Sprengradius je Rakete", "EN: Upper limit of the blast radius per rocket")
            .defineInRange("blast_radius_limit", 512, 20, 512);

    public static final ForgeConfigSpec SPEC = B.build();

    private BioweaponsConfig() {}
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Einstellungen des Add-ons
 */
