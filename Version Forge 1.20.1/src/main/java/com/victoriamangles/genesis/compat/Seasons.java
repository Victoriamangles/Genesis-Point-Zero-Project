package com.victoriamangles.genesis.compat;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.GenesisMod;
import net.minecraft.world.level.Level;

import java.lang.reflect.Method;

/** Serene Seasons (optional) über Reflection: keine Compile-Abhängigkeit; ohne Mod neutral. */
public final class Seasons {

    private Seasons() {}

    private static Method state, season;
    private static boolean checked;

    /** SPRING, SUMMER, AUTUMN, WINTER oder leer. */
    public static String current(Level level) {
        if (level == null || !GenesisConfig.SEASONS_ENABLED.get()) return "";
        if (!checked) {
            checked = true;
            try {
                state = Class.forName("sereneseasons.api.season.SeasonHelper").getMethod("getSeasonState", Level.class);
                season = Class.forName("sereneseasons.api.season.ISeasonState").getMethod("getSeason");
                GenesisMod.LOGGER.info("Serene Seasons erkannt");
            } catch (ClassNotFoundException e) {
                state = null; // Mod nicht installiert
            } catch (ReflectiveOperationException e) {
                state = null;
                GenesisMod.LOGGER.warn("Serene-Seasons-API unbekannt", e);
            }
        }
        if (state == null || season == null) return "";
        try {
            return ((Enum<?>) season.invoke(state.invoke(null, level))).name();
        } catch (ReflectiveOperationException | RuntimeException e) {
            state = null;
            GenesisMod.LOGGER.warn("Serene Seasons nicht lesbar, Integration aus", e);
            return "";
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Serene-Seasons-Anbindung (1.20.1)
 */
