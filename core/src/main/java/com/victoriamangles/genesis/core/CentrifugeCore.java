package com.victoriamangles.genesis.core;

import java.util.List;
import java.util.Random;

/**
 * Zustand und Ablauf der Zentrifuge (Spezifikation 3.1) ohne Minecraft-Bezug. Wird jeden Tick vom BlockEntity aufgerufen.
 *
 * <ul>
 *   <li>Temperatur: Regler bringt die Ist-Temperatur mit 1 °C/s auf das Ziel, solange Energie da ist.
 *       Umgebung (Biom) zieht langsam zurück, Prozesswärme +0,05 °C/s je 10 % Fortschritt (Entscheidung 38).</li>
 *   <li>Prozess: läuft nur bei |Ist − Ziel| ≤ 2 °C, sonst Pause ohne Verlust. Energie wird gleichmäßig über 3600 Ticks verbraucht.</li>
 *   <li>Start-Regel: ohne passendes Rezept für Eingang + Zieltemperatur startet nichts.</li>
 * </ul>
 */
public final class CentrifugeCore {

    public static final int DURATION = 3600;
    public static final int MIN_TEMP = -10;
    public static final int MAX_TEMP = 60;
    public static final float TOLERANCE = 2f;
    public static final int CAPACITY = 20000;
    public static final int MAX_RECEIVE = 200;
    /** Regelung 1 °C/s = 0,05 °C/Tick. */
    private static final float REGULATE_PER_TICK = 0.05f;
    /** Umgebung zieht mit 1 % der Differenz pro Sekunde. */
    private static final float AMBIENT_PULL_PER_TICK = 0.0005f;
    /** Prozesswärme je 10 % Fortschritt: 0,05 °C/s. */
    private static final float PROCESS_HEAT_PER_TICK = 0.0025f;

    public enum Status { STANDBY, PROCESSING, TEMPERATURE_MISMATCH, INSUFFICIENT_POWER, COMPLETE, NO_RECIPE, OUTPUT_FULL, PURITY_TOO_LOW, BREED_FAILED }

    /** Anbindung an die Welt (Inventar, Biom, Config). */
    public interface Io {
        /** Item-Pfad im Eingang (Namespace genesis) oder null. */
        String inputItem();
        SampleInfo inputInfo();
        boolean canOutput(List<CentrifugeRecipes.Output> outputs);
        void output(List<CentrifugeRecipes.Output> outputs);
        void consumeInput();
        float ambientTemp();
        boolean requireEnergy();
        Random random();
        default boolean inputSpoiled() { return false; }
    }

    public int targetTemp = 20;
    public float temp = 20f;
    public int progress;
    public int energy;
    public boolean running;
    public double deviationSum;
    public int lastPurity = -1;
    public Status status = Status.STANDBY;
    public CentrifugeRecipes.Recipe recipe;

    public void setTarget(int t) {
        targetTemp = Math.max(MIN_TEMP, Math.min(MAX_TEMP, t));
    }

    /** Start-Knopf. Liefert false, wenn kein Rezept passt (Status NO_RECIPE). */
    public boolean start(Io io) {
        CentrifugeRecipes.Recipe r = CentrifugeRecipes.match(io.inputItem(), io.inputInfo(), targetTemp);
        if (r == null || io.inputSpoiled()) {
            status = Status.NO_RECIPE;
            return false;
        }
        recipe = r;
        running = true;
        progress = 0;
        deviationSum = 0;
        status = Status.PROCESSING;
        return true;
    }

    /** Stopp-Knopf: Fortschritt geht verloren, Eingang bleibt. */
    public void stop() {
        running = false;
        progress = 0;
        deviationSum = 0;
        recipe = null;
        status = Status.STANDBY;
    }

    public int receiveEnergy(int max, boolean simulate) {
        int r = Math.min(Math.min(max, MAX_RECEIVE), CAPACITY - energy);
        if (r > 0 && !simulate) energy += r;
        return Math.max(0, r);
    }

    /** Ein Spiel-Tick. */
    public void tick(Io io) {
        boolean free = !io.requireEnergy();
        // --- Temperatur ---
        float diff = targetTemp - temp;
        // Regler arbeitet nur mit Strom im Speicher; seine Energie ist in den Tabellenwerten enthalten
        if (Math.abs(diff) > 0.001f && (free || energy >= 2))
            temp += Math.signum(diff) * Math.min(Math.abs(diff), REGULATE_PER_TICK);
        temp += (io.ambientTemp() - temp) * AMBIENT_PULL_PER_TICK;
        if (running) temp += PROCESS_HEAT_PER_TICK * (progress * 10 / DURATION);

        if (!running) {
            if (status == Status.PROCESSING) status = Status.STANDBY;
            return;
        }
        // --- Eingang noch passend? ---
        CentrifugeRecipes.Recipe r = CentrifugeRecipes.match(io.inputItem(), io.inputInfo(), targetTemp);
        if (r != recipe) {
            stop();
            return;
        }
        if (progress >= DURATION) {
            finish(io);
            return;
        }
        float dev = Math.abs(temp - targetTemp);
        if (dev > TOLERANCE) {
            status = Status.TEMPERATURE_MISMATCH;
            return;
        }
        int total = recipe.energy();
        int need = (int) ((long) total * (progress + 1) / DURATION - (long) total * progress / DURATION);
        if (!free && energy < need) {
            status = Status.INSUFFICIENT_POWER;
            return;
        }
        if (!free) energy -= need;
        progress++;
        deviationSum += dev;
        status = Status.PROCESSING;
        if (progress >= DURATION) finish(io);
    }

    /** Reinheit aus Grundwert und mittlerer Abweichung. */
    public int currentPurity(Io io) {
        SampleInfo in = io.inputInfo();
        String item = io.inputItem();
        if (in == null || item == null) return 0;
        float avgDev = progress == 0 ? 0f : (float) (deviationSum / progress);
        return Math.round(GenesisMath.purity(CentrifugeRecipes.basePurity(item, in), avgDev, TOLERANCE));
    }

    private void finish(Io io) {
        int purity = currentPurity(io);
        List<CentrifugeRecipes.Output> out = CentrifugeRecipes.results(recipe, io.inputItem(), io.inputInfo(), purity, io.random());
        if (!out.isEmpty() && !io.canOutput(out)) {
            status = Status.OUTPUT_FULL;
            return;
        }
        if (!out.isEmpty()) io.output(out);
        io.consumeInput();
        lastPurity = purity;
        running = false;
        progress = 0;
        deviationSum = 0;
        recipe = null;
        status = out.isEmpty() ? Status.PURITY_TOO_LOW : Status.COMPLETE;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Ablauf der Zentrifuge: Temperatur, Energie, Fortschritt, Reinheit (gemeinsamer Kern)
 */
