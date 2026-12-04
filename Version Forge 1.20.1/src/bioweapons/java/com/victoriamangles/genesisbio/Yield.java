package com.victoriamangles.genesisbio;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * Sprengkraft in 8er-Schritten: 8 Pulver = normal (1x), 64 = 10x, 512 = 82x. Der Radius wächst wie bei echten
 * Explosionen mit der dritten Wurzel der Sprengkraft (64 Pulver: gut doppelt so weit, 512: gut vierfach).
 */
public final class Yield {

    public static final int STEP = 8, STANDARD = 90, MAX = 1_000_000, NUCLEAR = 256;
    /** Volle Ladung sprengt so viel mal weiter als die Standardladung. */
    private static final double MONSTER_TIMES = 2.5;
    /** Bis zu dieser Ladung je Rakete addieren sich die Raketen einer Punktsalve. */
    public static final int COMBINE_LIMIT = STANDARD;
    private static final String KEY = "gpz_powder";

    private Yield() {}

    public static double strength(int powder) {
        int steps = Math.min(powder, MAX) / STEP;
        return steps <= 1 ? 1 : 1 + (steps - 1) * 9.0 / 7.0;
    }

    /** Bis zur Standardladung mit der dritten Wurzel; darüber logarithmisch bis zum Zweieinhalbfachen davon. */
    public static float radiusFactor(int powder) {
        if (powder <= STANDARD) return (float) Math.cbrt(strength(powder));
        double base = Math.cbrt(strength(STANDARD));
        double t = Math.log((double) Math.min(powder, MAX) / STANDARD) / Math.log((double) MAX / STANDARD);
        return (float) (base * (1 + (MONSTER_TIMES - 1) * t));
    }

    /** Dicke der Rakete: 0 normal, 1 ab 64, 2 ab 4096, 3 ab 100.000 Pulver. */
    public static int fat(int powder) { return powder >= 100_000 ? 3 : powder >= 4096 ? 2 : powder >= 64 ? 1 : 0; }

    /** Breite je Stufe, bezogen auf die normale Rakete. */
    public static float width(int fat) { return new float[] {1f, 1.27f, 1.59f, 1.95f}[Math.max(0, Math.min(3, fat))]; }

    public static int powder(ItemStack rocket) {
        CompoundTag tag = rocket.getTag();
        return tag == null ? 0 : tag.getInt(KEY);
    }

    public static void set(ItemStack rocket, int powder) { rocket.getOrCreateTag().putInt(KEY, powder); }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Sprengkraft aus der Menge Schiesspulver
 */
