package com.victoriamangles.genesis.player;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Alle Genesis-Daten eines Spielers (Designdokument 6.4).
 * Wird als Forge-Capability am Spieler gespeichert und beim Tod über PlayerEvent.Clone kopiert.
 */
public final class GenesisPlayerData {

    // NBT-Schlüssel (persistent über Tod: siehe copyOnDeath)
    /** CompoundTag: Erreger-ID → {stage:int, timer:int, incubation:bool}. Nicht persistent über Tod. */
    private static final String K_PATHOGENS = "pathogens";
    /** ListTag<String>: aktive Gen-IDs. Persistent über Tod (Config genes_kept_on_death). */
    private static final String K_GENES = "genes";
    /** float: Körpertemperatur °C. Nicht persistent (Reset auf 36,6). */
    private static final String K_TEMP = "bodyTemperature";
    /** int: Zombifizierungs-Tode seit Reset. Persistent über Tod (Anti-Exploit). */
    private static final String K_ZDEATHS = "zombificationDeathCount";
    /** long: Spielzeit-Tick, bis zu dem die Zwangspause läuft. Persistent über Tod. */
    private static final String K_ZCOOLDOWN = "zombificationCooldownEnd";
    /** long: Spielzeit-Tick, bis zu dem die Impfung schützt. Nicht persistent. */
    private static final String K_VACCINE = "vaccineExpiry";
    /** boolean: Herpes vorhanden. Persistent über Tod (lebenslange Latenz). */
    private static final String K_HERPES = "herpesPresent";
    /** int: Herpes-Ausbruchsstufe (0 = latent). Nicht persistent. */
    private static final String K_HERPES_STAGE = "herpesOutbreakStage";
    /** long: Spielzeit-Tick, bis zu dem die Desinfektion schützt. Nicht persistent. */
    private static final String K_DISINFECT = "disinfectionExpiry";
    /** long: Spielzeit-Tick, bis zu dem der Fiebersenker wirkt. Nicht persistent. */
    private static final String K_ANTIPYRETIC = "antipyreticExpiry";
    /** long: Spielzeit-Tick, bis zu dem das Medi Kit Symptome unterdrückt. Nicht persistent. */
    private static final String K_SUPPRESS = "symptomsSuppressedExpiry";

    /** long: Spielzeit-Tick, an dem der Zombifizierte stirbt (0 = nicht zombifiziert). Nicht persistent. */
    private static final String K_ZOMBIFIEDEND = "zombifiedEnd";
    /** String: Spielmodus vor der Zwangspause. Persistent über Tod. */
    private static final String K_PREVGAMEMODE = "prevGameMode";
    /** long: Ende des laufenden Herpes-Ausbruchs. Nicht persistent. */
    private static final String K_HERPESOUTBREAKEND = "herpesOutbreakEnd";
    /** int: Anzahl Herpes-Ausbrüche (ab 3 chronisch). Persistent über Tod. */
    private static final String K_HERPESOUTBREAKS = "herpesOutbreaks";
    /** long: Letzter Minecraft-Tag mit Ausbruchsprüfung. Persistent über Tod. */
    private static final String K_HERPESLASTDAY = "herpesLastDay";
    /** long: Frühester Tick für den nächsten Zusatz-Auslöser. Nicht persistent. */
    private static final String K_HERPESTRIGGERNEXT = "herpesTriggerNext";
    /** int: Ticks mit hochviralem Plasma im Inventar am Stück. Nicht persistent. */
    private static final String K_VIRALCARRYTICKS = "viralCarryTicks";

    public final Map<String, CompoundTag> activePathogens = new LinkedHashMap<>();
    public final List<String> activeGenes = new ArrayList<>();
    public float bodyTemperature = 36.6f;
    public int zombificationDeathCount;
    public long zombificationCooldownEnd;
    public long vaccineExpiry;
    public boolean herpesPresent;
    public int herpesOutbreakStage;
    public long disinfectionExpiry;
    public long antipyreticExpiry;
    public long symptomsSuppressedExpiry;
    /** BioSeal-Integrität 0..1, wird neu berechnet (nicht gespeichert). */
    public float biosealIntegrity;
    public long zombifiedEnd;
    public String prevGameMode = "";
    public long herpesOutbreakEnd;
    public int herpesOutbreaks;
    public long herpesLastDay;
    public long herpesTriggerNext;
    public int viralCarryTicks;

    /** Schreibt alle Daten in einen CompoundTag. */
    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        CompoundTag p = new CompoundTag();
        activePathogens.forEach((k, v) -> p.put(k, v.copy()));
        t.put(K_PATHOGENS, p);
        ListTag g = new ListTag();
        activeGenes.forEach(id -> g.add(StringTag.valueOf(id)));
        t.put(K_GENES, g);
        t.putFloat(K_TEMP, bodyTemperature);
        t.putInt(K_ZDEATHS, zombificationDeathCount);
        t.putLong(K_ZCOOLDOWN, zombificationCooldownEnd);
        t.putLong(K_VACCINE, vaccineExpiry);
        t.putBoolean(K_HERPES, herpesPresent);
        t.putInt(K_HERPES_STAGE, herpesOutbreakStage);
        t.putLong(K_DISINFECT, disinfectionExpiry);
        t.putLong(K_ANTIPYRETIC, antipyreticExpiry);
        t.putLong(K_SUPPRESS, symptomsSuppressedExpiry);
        t.putLong(K_ZOMBIFIEDEND, zombifiedEnd);
        t.putString(K_PREVGAMEMODE, prevGameMode);
        t.putLong(K_HERPESOUTBREAKEND, herpesOutbreakEnd);
        t.putInt(K_HERPESOUTBREAKS, herpesOutbreaks);
        t.putLong(K_HERPESLASTDAY, herpesLastDay);
        t.putLong(K_HERPESTRIGGERNEXT, herpesTriggerNext);
        t.putInt(K_VIRALCARRYTICKS, viralCarryTicks);
        return t;
    }

    /** Liest alle Daten aus einem CompoundTag (fehlende Schlüssel = Standardwert). */
    public void load(CompoundTag t) {
        activePathogens.clear();
        CompoundTag p = t.getCompoundOrEmpty(K_PATHOGENS);
        for (String k : p.keySet()) activePathogens.put(k, p.getCompoundOrEmpty(k));
        activeGenes.clear();
        t.getListOrEmpty(K_GENES).forEach(x -> x.asString().ifPresent(activeGenes::add));
        bodyTemperature = t.getFloatOr(K_TEMP, 36.6f);
        zombificationDeathCount = t.getIntOr(K_ZDEATHS, 0);
        zombificationCooldownEnd = t.getLongOr(K_ZCOOLDOWN, 0L);
        vaccineExpiry = t.getLongOr(K_VACCINE, 0L);
        herpesPresent = t.getBooleanOr(K_HERPES, false);
        herpesOutbreakStage = t.getIntOr(K_HERPES_STAGE, 0);
        disinfectionExpiry = t.getLongOr(K_DISINFECT, 0L);
        antipyreticExpiry = t.getLongOr(K_ANTIPYRETIC, 0L);
        symptomsSuppressedExpiry = t.getLongOr(K_SUPPRESS, 0L);
        zombifiedEnd = t.getLongOr(K_ZOMBIFIEDEND, 0L);
        prevGameMode = t.getStringOr(K_PREVGAMEMODE, "");
        herpesOutbreakEnd = t.getLongOr(K_HERPESOUTBREAKEND, 0L);
        herpesOutbreaks = t.getIntOr(K_HERPESOUTBREAKS, 0);
        herpesLastDay = t.getLongOr(K_HERPESLASTDAY, 0L);
        herpesTriggerNext = t.getLongOr(K_HERPESTRIGGERNEXT, 0L);
        viralCarryTicks = t.getIntOr(K_VIRALCARRYTICKS, 0);
    }

    /**
     * Übernimmt beim Tod nur die Felder, die laut Design den Tod überleben:
     * Herpes, Anti-Exploit-Zähler und (per Config) die Gene. Alle Krankheiten verschwinden.
     *
     * @param old         Daten des gestorbenen Spielers
     * @param keepGenes   Config genes_kept_on_death
     */
    public void copyOnDeath(GenesisPlayerData old, boolean keepGenes) {
        herpesPresent = old.herpesPresent;
        zombificationDeathCount = old.zombificationDeathCount;
        zombificationCooldownEnd = old.zombificationCooldownEnd;
        prevGameMode = old.prevGameMode;
        herpesOutbreaks = old.herpesOutbreaks;
        herpesLastDay = old.herpesLastDay;
        if (keepGenes) activeGenes.addAll(old.activeGenes);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Spieler-Daten (Krankheiten, Gene, Temperatur, Anti-Exploit) mit NBT-Speicherung (26.3)
 */
