package com.victoriamangles.genesisbio;

import java.util.HashMap;
import java.util.Map;

/** Aufbau der Startanlage (aus dem Modell erzeugt): belegte Zellen und ihre Umrisse. */
public final class SiloLayout {
    public static final int WIDTH = 3, DEPTH = 3, HEIGHT = 5;
    /** Zelle des Terminals; sie hält Inventar und Strom. */
    public static final int TERMINAL = 1;
    public static final int[] CELLS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44};
    public static final Map<Integer, double[]> BOUNDS = new HashMap<>();

    static {
        BOUNDS.put(0, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(1, new double[]{0.0, 0.0, 0.0, 16.0, 15.0, 16.0});
        BOUNDS.put(2, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(3, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(4, new double[]{0.0, 0.0, 0.0, 16.0, 15.0, 16.0});
        BOUNDS.put(5, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(6, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(7, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(8, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(9, new double[]{0.0, 0.0, 1.5, 11.0, 16.0, 16.0});
        BOUNDS.put(11, new double[]{5.0, 0.0, 2.0, 16.0, 16.0, 16.0});
        BOUNDS.put(12, new double[]{0.0, 0.0, 0.0, 12.5, 16.0, 16.0});
        BOUNDS.put(14, new double[]{3.5, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(15, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 15.5});
        BOUNDS.put(16, new double[]{0.0, 0.0, 4.0, 16.0, 16.0, 13.0});
        BOUNDS.put(17, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 15.5});
        BOUNDS.put(18, new double[]{0.0, 0.0, 10.0, 11.0, 16.0, 16.0});
        BOUNDS.put(20, new double[]{5.0, 0.0, 10.0, 16.0, 16.0, 16.0});
        BOUNDS.put(21, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(22, new double[]{0.0, 3.5, 5.4, 16.0, 7.0, 10.6});
        BOUNDS.put(23, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(24, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 14.0});
        BOUNDS.put(25, new double[]{0.0, 0.0, 4.0, 16.0, 16.0, 13.0});
        BOUNDS.put(26, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 14.0});
        BOUNDS.put(27, new double[]{0.0, 0.0, 10.0, 11.0, 16.0, 16.0});
        BOUNDS.put(29, new double[]{5.0, 0.0, 10.0, 16.0, 16.0, 16.0});
        BOUNDS.put(30, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(31, new double[]{0.0, 7.5, 5.4, 16.0, 11.0, 10.6});
        BOUNDS.put(32, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 16.0});
        BOUNDS.put(33, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 13.0});
        BOUNDS.put(34, new double[]{0.0, 0.0, 0.0, 16.0, 5.0, 13.0});
        BOUNDS.put(35, new double[]{0.0, 0.0, 0.0, 16.0, 16.0, 13.0});
        BOUNDS.put(36, new double[]{0.0, 0.0, 10.0, 11.0, 13.0, 16.0});
        BOUNDS.put(38, new double[]{5.0, 0.0, 10.0, 16.0, 13.0, 16.0});
        BOUNDS.put(39, new double[]{0.0, 0.0, 0.0, 12.5, 10.0, 16.0});
        BOUNDS.put(41, new double[]{3.5, 0.0, 0.0, 16.0, 10.0, 16.0});
        BOUNDS.put(42, new double[]{0.0, 0.0, 0.0, 16.0, 13.0, 10.0});
        BOUNDS.put(43, new double[]{0.0, 2.0, 4.0, 16.0, 9.0, 7.0});
        BOUNDS.put(44, new double[]{0.0, 0.0, 0.0, 16.0, 13.0, 10.0});
    }

    private SiloLayout() {}
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Aufbau der Startanlage
 */
