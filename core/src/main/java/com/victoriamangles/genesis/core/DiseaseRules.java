package com.victoriamangles.genesis.core;

/**
 * Zahlen und Regeln für „Infiziert“, Zombifizierung, Herpes und Waffen-Kontamination (Spezifikation 4.1, 4.4–4.6).
 * Ohne Minecraft-Bezug, damit beide Versionen exakt gleich rechnen.
 */
public final class DiseaseRules {

    private DiseaseRules() {}

    /** 1 Minute = 1200 Ticks, 1 Minecraft-Tag = 24.000 Ticks. */
    public static final int MIN = 1200, DAY = 24000;

    // ------------------------------------------------------------------ Infiziert (4.1)

    /** Schaden einer Stufe: alle {@code period} Ticks {@code amount} Lebenspunkte (2 LP = 1 Herz). */
    public record Damage(int period, float amount) {}

    /** Stufe 2: 0,5 Herz / 10 s, Stufe 3: 1,5 Herzen / 20 s, Stufe 5: 3 Herzen / Min.; sonst kein Schaden. */
    public static Damage infectedDamage(int stage) {
        return switch (stage) {
            case 2 -> new Damage(200, 1f);
            case 3 -> new Damage(400, 3f);
            case 5 -> new Damage(MIN, 6f);
            default -> null;
        };
    }

    /** Liegt ein Ereignis mit Periode {@code period} im aktuellen Prüffenster ({@code interval} Ticks)? */
    public static boolean due(long gameTime, int period, int interval) {
        return period > 0 && gameTime % period < interval;
    }

    /** Chance je Prüfung aus einer Chance je Sekunde (z. B. Silent Spread 5 %/s bei Intervall 20 = 5 %). */
    public static float perCheck(float perSecond, int interval) {
        return (float) (1 - Math.pow(1 - perSecond, interval / 20.0));
    }

    // ------------------------------------------------------------------ Zombifiziert (4.5)

    /** Zombifiziert: 1 h Spielzeit bis zum Tod. */
    public static final int ZOMBIFIED_TICKS = 60 * MIN;
    /** Erlaubte Zombie-Tode; der nächste löst die Zwangspause aus. */
    public static final int MAX_ZOMBIE_DEATHS = 5;
    /** Zwangspause im Zuschauer-Modus. */
    public static final int PAUSE_TICKS = 60 * MIN;
    /** Hochvirales Plasma so lange im Inventar → „Infiziert“ (2.3). */
    public static final int VIRAL_CARRY_TICKS = 30 * MIN;
    /** Eisengolems greifen Zombifizierte in diesem Umkreis an. */
    public static final double GOLEM_RANGE = 16;

    /** Löst dieser Zombie-Tod (bereits mitgezählt) die Zwangspause aus? */
    public static boolean pauseAfter(int zombieDeaths) {
        return zombieDeaths > MAX_ZOMBIE_DEATHS;
    }

    // ------------------------------------------------------------------ Herpes (4.4)

    public static final float OUTBREAK_DAILY_CHANCE = 0.15f;
    /** Ein Ausbruch dauert einen Minecraft-Tag (Entscheidung 50). */
    public static final int OUTBREAK_TICKS = DAY;
    /** Zusatz-Auslöser (Kampf, Hunger < 3, Fieber > 39 °C) würfeln höchstens alle 10 Min. */
    public static final int TRIGGER_COOLDOWN = 10 * MIN;
    /** Ab so vielen Ausbrüchen ist Herpes chronisch (Stufe 2). */
    public static final int CHRONIC_AFTER = 3;
    public static final int STUN_TICKS = 40;
    public static final float OUTBREAK_MINING_FACTOR = 0.8f;
    public static final float SILENT_SPREAD_PER_SECOND = 0.05f;
    public static final float HUNGER_TRIGGER = 3f;
    public static final float FEVER_TRIGGER = 39f;

    /** Betäubung + Kratzen: Stufe 1 alle 10 Min., chronisch alle 5 Min. */
    public static int stunPeriod(int outbreakStage) {
        return outbreakStage >= 2 ? 5 * MIN : 10 * MIN;
    }

    /** Ausbruch-Stufe nach so vielen Ausbrüchen insgesamt. */
    public static int outbreakStage(int outbreaks) {
        return outbreaks >= CHRONIC_AFTER ? 2 : 1;
    }

    // ------------------------------------------------------------------ Waffen-Kontamination (4.6)

    public static final float KILL_ZOMBIE_CONTAMINATION = 0.40f;
    /** 2 h im eigenen Inventar → „Infiziert“ Stufe 1. */
    public static final int CONTAMINATION_INFECT_TICKS = 120 * MIN;
    /** 2 h außerhalb des Inventars → von selbst sauber. */
    public static final int CONTAMINATION_CLEAN_TICKS = 120 * MIN;
    /** Inventar-Prüfung jede Minute (schont Netz und Leistung). */
    public static final int CONTAMINATION_SCAN_TICKS = MIN;

    /** Daten einer kontaminierten Waffe (nur am Item gespeichert, Entscheidung 24). */
    public static final class Contamination {
        public String pathogen = "";
        public long since;
        public int invTicks;
        public long lastSeen;

        public boolean active() { return !pathogen.isEmpty(); }

        /** Restzeit bis zur Infektion des Trägers (für den Tooltip). */
        public int ticksUntilInfection() { return Math.max(0, CONTAMINATION_INFECT_TICKS - invTicks); }
    }

    public enum Scan { KEEP, INFECT, CLEAN }

    /**
     * Inventar-Prüfung einer kontaminierten Waffe. Lag sie seit der letzten Prüfung außerhalb (Lücke &gt; 2 Prüfungen),
     * zählt diese Zeit nicht als Tragezeit; war sie mindestens 2 h draußen, ist sie sauber.
     */
    public static Scan scan(Contamination c, long now) {
        if (!c.active()) return Scan.KEEP;
        long gap = c.lastSeen == 0 ? 0 : now - c.lastSeen;
        c.lastSeen = now;
        if (gap >= CONTAMINATION_CLEAN_TICKS) return Scan.CLEAN;
        if (gap <= 2L * CONTAMINATION_SCAN_TICKS) c.invTicks += (int) gap;
        return c.invTicks >= CONTAMINATION_INFECT_TICKS ? Scan.INFECT : Scan.KEEP;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Regeln für Infiziert, Zombifizierung, Herpes und Waffen-Kontamination (gemeinsamer Kern)
 */
