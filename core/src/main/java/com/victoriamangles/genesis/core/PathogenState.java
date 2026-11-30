package com.victoriamangles.genesis.core;

/**
 * Verlauf eines Erregers in einem Lebewesen (Spezifikation 4): Inkubation → Stufe 1 … max.
 * Reines Java; die Versionen speichern die Felder als NBT {stage, timer, incubation, expired}.
 */
public final class PathogenState {

    /** 0 = noch in der Inkubation, sonst 1 … maxStage. */
    public int stage;
    /** Ticks in der aktuellen Stufe. */
    public int timer;
    /** Verbleibende Inkubation in Ticks. */
    public int incubation;
    /** true, sobald die letzte Stufe abgelaufen ist (Corona: Fiebertod, Infiziert: Zombifizierung). */
    public boolean expired;

    /** Was ein Schritt verändert hat. */
    public enum Change { NONE, STAGE_UP, FINAL_EXPIRED }

    public PathogenState() {}

    public PathogenState(int stage, int timer, int incubation, boolean expired) {
        this.stage = stage;
        this.timer = timer;
        this.incubation = incubation;
        this.expired = expired;
    }

    /** Neue Infektion: Inkubation läuft, bei 0 Ticks Inkubation sofort Stufe 1. */
    public static PathogenState infect(int incubationTicks) {
        return incubationTicks > 0 ? new PathogenState(0, 0, incubationTicks, false) : new PathogenState(1, 0, 0, false);
    }

    /**
     * Rückt den Verlauf um {@code ticks} weiter. Höchstens ein Stufenwechsel pro Aufruf.
     * Stufen mit Dauer 0 sind unbegrenzt (z. B. Herpes).
     */
    public Change advance(PathogenDefinitions.Def def, int ticks) {
        if (stage == 0) {
            incubation -= ticks;
            if (incubation > 0) return Change.NONE;
            incubation = 0;
            stage = 1;
            timer = 0;
            return Change.STAGE_UP;
        }
        int dur = def.stageTicks()[Math.min(stage, def.maxStage()) - 1];
        if (dur <= 0) return Change.NONE;
        timer += ticks;
        if (timer < dur) return Change.NONE;
        if (stage < def.maxStage()) {
            stage++;
            timer = 0;
            return Change.STAGE_UP;
        }
        timer = dur;
        if (expired) return Change.NONE;
        expired = true;
        return Change.FINAL_EXPIRED;
    }

    /** Fortschritt in der aktuellen Stufe 0–1 (für die Fieberkurve in Stufe 5). */
    public float progress(PathogenDefinitions.Def def) {
        if (stage == 0) return 0f;
        int dur = def.stageTicks()[Math.min(stage, def.maxStage()) - 1];
        return dur <= 0 ? 0f : GenesisMath.clamp(timer / (float) dur, 0f, 1f);
    }

    /** Ansteckend? In der Inkubation nur, wenn der Erreger das erlaubt. */
    public boolean contagious(PathogenDefinitions.Def def) {
        return stage > 0 || def.contagiousInIncubation();
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Verlauf eines Erregers (Inkubation, Stufen, Ablauf) – gemeinsamer Kern
 */
