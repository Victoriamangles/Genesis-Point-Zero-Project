package com.victoriamangles.genesis.core;

/**
 * Reine Rechenlogik von Genesis Point Zero ohne Minecraft-Abhängigkeit.
 * Alles hier ist in beiden Versionen identisch und kann ohne Spiel getestet werden.
 */
public final class GenesisMath {

    private GenesisMath() {}

    // ------------------------------------------------------------------
    // Zentrifuge (Designdokument 2.1)
    // ------------------------------------------------------------------

    /**
     * Gesamtenergie eines Zentrifugen-Laufs.
     * Grundenergie + |Zieltemperatur| × Zusatz-RF. Negative Temperaturen (Kühlung) kosten
     * gleich viel wie positive, solange coolingCostsRf aktiv ist.
     *
     * @param baseRf          centrifuge_rf_total (Standard 1000)
     * @param extraPerDegree  centrifuge_extra_rf_per_degree (Standard 100)
     * @param targetTemp      eingestellte Zieltemperatur in °C
     * @param coolingCostsRf  centrifuge_cooling_costs_rf
     * @return Energie in RF/FE
     */
    public static int centrifugeEnergy(int baseRf, int extraPerDegree, float targetTemp, boolean coolingCostsRf) {
        float degrees = targetTemp >= 0 ? targetTemp : (coolingCostsRf ? -targetTemp : 0);
        return baseRf + Math.round(degrees * extraPerDegree);
    }

    /**
     * Prüft, ob die Maschinentemperatur im Toleranzband der Zieltemperatur liegt.
     *
     * @return true = Prozess darf laufen
     */
    public static boolean withinTolerance(float machineTemp, float targetTemp, float tolerance) {
        return Math.abs(machineTemp - targetTemp) <= tolerance;
    }

    /**
     * Genetic Purity (2.1.4): 0–100. Setzt sich aus Eingangsqualität, Temperatur-Genauigkeit
     * (bis +30) und Prozessphase zusammen. Wird pro Tick neu berechnet.
     *
     * @param inputQuality  Grundwert der Probe (rein 70, infiziert 50, hochviral 30)
     * @param tempDeviation |Ist − Ziel| in °C
     * @param tolerance     erlaubte Abweichung in °C
     * @return Purity 0–100
     */
    public static float purity(float inputQuality, float tempDeviation, float tolerance) {
        float accuracy = tolerance <= 0 ? 1f : Math.max(0f, 1f - tempDeviation / tolerance);
        return clamp(inputQuality + 30f * accuracy, 0f, 100f);
    }

    // ------------------------------------------------------------------
    // Ansteckung (4.2, 9.1)
    // ------------------------------------------------------------------

    /**
     * Corona-Ansteckungschance pro Prüfintervall.
     *
     * @param distance       Abstand in Blöcken
     * @param close          Chance 1–2 Blöcke (0.30)
     * @param medium         Chance 3–5 Blöcke (0.10)
     * @param far            Chance über 5 Blöcke (0.005)
     * @param maskReduction  Masken-Reduktion 0–1 (0.80), 0 wenn keine Maske
     * @param geneReduction  Summe der Gen-Reduktionen 0–1 (z. B. 0.70 + 0.25), wird auf 0.95 gedeckelt
     * @return Wahrscheinlichkeit 0–1
     */
    public static float coronaChance(double distance, float close, float medium, float far,
                                     float maskReduction, float geneReduction) {
        float base = distance <= 2.0 ? close : distance <= 5.0 ? medium : far;
        return base * (1f - clamp(maskReduction, 0f, 1f)) * (1f - clamp(geneReduction, 0f, 0.95f));
    }

    // ------------------------------------------------------------------
    // BioSeal-Integrität (1.2)
    // ------------------------------------------------------------------

    /**
     * Gesamtintegrität des BioSeal Suits. Fehlende Teile zählen als 0.
     *
     * @param durabilityFractions  aktuelle Haltbarkeit/Max je getragenem Teil (0–1)
     * @param requiredParts         Teile, die zum vollen Anzug gehören (6 mit Curios, sonst 4)
     * @return Integrität 0–1
     */
    public static float bioSealIntegrity(float[] durabilityFractions, int requiredParts) {
        if (requiredParts <= 0) return 0f;
        float sum = 0f;
        for (float f : durabilityFractions) sum += clamp(f, 0f, 1f);
        return clamp(sum / requiredParts, 0f, 1f);
    }

    /**
     * Wirksamer Schutz aus der Integrität (Tabelle 1.2, linear angenähert):
     * 100 % → 1.0, 90 % → 0.95, 70 % → 0.70, 50 % → 0.50, darunter praktisch wirkungslos.
     */
    public static float bioSealProtection(float integrity) {
        if (integrity >= 1f) return 1f;
        if (integrity >= 0.9f) return 1f - (1f - integrity) * 0.5f;
        if (integrity >= 0.5f) return integrity;
        return integrity * 0.5f;
    }

    // ------------------------------------------------------------------
    // Fieber (4.3)
    // ------------------------------------------------------------------

    /** Normale Körpertemperatur in °C. */
    public static final float NORMAL_TEMP = 36.6f;
    /** Ab dieser Temperatur stirbt der Spieler (ohne gene_fever_tolerance). */
    public static final float DEATH_TEMP = 44.0f;

    /**
     * Zieltemperatur je Corona-Stufe (1–5). Stufe 5 steigt über 5 Minuten von 41,9 auf 44,0 °C.
     *
     * @param stage           Corona-Stufe 1–5
     * @param stage5Progress  Fortschritt innerhalb von Stufe 5 (0–1)
     */
    public static float feverTarget(int stage, float stage5Progress) {
        switch (stage) {
            case 2: return 37.0f;
            case 3: return 39.0f;
            case 4: return 41.0f;
            case 5: return 41.9f + (DEATH_TEMP - 41.9f) * clamp(stage5Progress, 0f, 1f);
            default: return NORMAL_TEMP;
        }
    }

    /** Todesgrenze mit gene_fever_tolerance (Entscheidung 21). */
    public static final float DEATH_TEMP_TOLERANT = 45.0f;
    /** Fieberänderung pro Prüfung in °C (4.3). */
    public static final float FEVER_STEP = 0.1f;
    /** Fiebersenker: höchstens so viel °C unter die Zieltemperatur, nie unter normal (2.1). */
    public static final float ANTIPYRETIC_DROP = 1.5f;
    /** Nach Ablauf von Stufe 5 steigt das Fieber weiter bis über jede Todesgrenze. */
    public static final float FEVER_OVERSHOOT = 46.0f;

    /**
     * Zieltemperatur mit allen Einflüssen.
     *
     * @param stage        Corona-Stufe (0 = keine/Inkubation)
     * @param progress     Fortschritt in der Stufe 0–1
     * @param expired      Stufe 5 abgelaufen
     * @param antipyretic  Fiebersenker wirkt
     */
    public static float feverGoal(int stage, float progress, boolean expired, boolean antipyretic) {
        float t = expired ? FEVER_OVERSHOOT : stage <= 0 ? NORMAL_TEMP : feverTarget(stage, progress);
        if (antipyretic) t = Math.max(NORMAL_TEMP, t - ANTIPYRETIC_DROP);
        return t;
    }

    /**
     * Ein Prüfschritt der Körpertemperatur: Annäherung an das Ziel um höchstens {@link #FEVER_STEP}.
     *
     * @param tempAdapt  gene_temperature_adapt: Anstieg nur halb so schnell (5.2)
     */
    public static float feverStep(float current, float goal, boolean tempAdapt) {
        float up = tempAdapt ? FEVER_STEP / 2f : FEVER_STEP;
        if (current < goal) return Math.min(goal, current + up);
        if (current > goal) return Math.max(goal, current - FEVER_STEP);
        return current;
    }

    /** Todesgrenze je nach Gen. */
    public static float deathTemp(boolean feverTolerance) {
        return feverTolerance ? DEATH_TEMP_TOLERANT : DEATH_TEMP;
    }

    /** Auf 0,1 °C runden (Anzeige und Event-Vergleich). */
    public static float round1(float v) {
        return Math.round(v * 10f) / 10f;
    }

    /** Begrenzt einen Wert auf [min, max]. */
    public static float clamp(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Rechenlogik (Zentrifuge, Ansteckung, BioSeal, Fieber) – gemeinsamer Kern beider Versionen
 */
