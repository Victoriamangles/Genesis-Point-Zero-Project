package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.core.Strain;
import net.minecraft.nbt.CompoundTag;

/** Stamm-Werte im NBT-Eintrag einer Infektion. */
public final class Strains {

    private Strains() {}

    public static Strain read(CompoundTag t) {
        if (t == null || !t.contains("st_c")) return Strain.WILD;
        return new Strain(t.getFloat("st_c"), t.getFloat("st_s"), t.getFloat("st_v"), t.getInt("st_gen"));
    }

    public static CompoundTag write(CompoundTag t, Strain s) {
        if (s.wild()) {
            for (String key : new String[]{"st_c", "st_s", "st_v", "st_gen"}) t.remove(key);
            return t;
        }
        t.putFloat("st_c", s.contagion());
        t.putFloat("st_s", s.speed());
        t.putFloat("st_v", s.severity());
        t.putInt("st_gen", s.generation());
        return t;
    }

    public static String describe(Strain s) {
        return s.wild() ? "" : String.format(java.util.Locale.GERMANY, " [Stamm G%d: x%.2f / x%.2f / x%.2f]",
                s.generation(), s.contagion(), s.speed(), s.severity());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Stamm-Werte speichern und anzeigen (1.20.1)
 */
