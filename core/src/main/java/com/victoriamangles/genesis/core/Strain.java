package com.victoriamangles.genesis.core;

import java.util.Random;

/**
 * Ein Stamm: eigene Werte eines Erregers in einem Lebewesen. 1.0 = Grundwert.
 *
 * @param contagion Faktor auf die Ansteckungschance
 * @param speed     Faktor auf Inkubation und Stufenverlauf
 * @param severity  Faktor auf Schaden und Effektstärke
 * @param generation 0 = Wildtyp, +1 je Mutation
 */
public record Strain(float contagion, float speed, float severity, int generation) {

    public static final Strain WILD = new Strain(1f, 1f, 1f, 0);
    public static final float MIN = 0.25f, MAX = 3f;
    /** Chance, dass ein Stamm bei einer Übertragung mutiert. */
    public static final float MUTATION_CHANCE = 0.15f;

    public Strain {
        contagion = limit(contagion);
        speed = limit(speed);
        severity = limit(severity);
        generation = Math.max(0, generation);
    }

    private static float limit(float v) {
        return Float.isNaN(v) ? 1f : Math.max(MIN, Math.min(MAX, v));
    }

    /** Weitergabe an das nächste Wirtstier: meist unverändert, sonst jeder Wert um −15 … +20 %. */
    public Strain pass(Random random) {
        if (random.nextFloat() >= MUTATION_CHANCE) return this;
        return new Strain(contagion * drift(random), speed * drift(random), severity * drift(random), generation + 1);
    }

    private static float drift(Random random) {
        return 0.85f + random.nextFloat() * 0.35f;
    }

    public boolean wild() {
        return generation == 0 && contagion == 1f && speed == 1f && severity == 1f;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Stamm-Werte eines Erregers mit Mutation bei der Uebertragung
 */
