package com.victoriamangles.genesisbio;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Verteilt die Einschläge so, dass ein Totenkopf entsteht. Augen, Zähne und Beiwerk werden jedes Mal ausgewürfelt. */
final class Skull {

    private final int eyes;
    private final boolean horns, bones, crack;
    private final double teeth, wide, jaw;

    private Skull(Random r) {
        eyes = r.nextInt(4);
        horns = r.nextBoolean();
        bones = r.nextBoolean();
        crack = r.nextBoolean();
        teeth = 3 + r.nextInt(3);
        wide = 0.58 + r.nextDouble() * 0.14;
        jaw = 0.30 + r.nextDouble() * 0.14;
    }

    private static double segment(double u, double v, double ax, double ay, double bx, double by) {
        double dx = bx - ax, dy = by - ay;
        double t = Math.max(0, Math.min(1, ((u - ax) * dx + (v - ay) * dy) / (dx * dx + dy * dy)));
        return Math.hypot(u - ax - t * dx, v - ay - t * dy);
    }

    /** u nach rechts, v nach oben, beides in -1..1. */
    private boolean filled(double u, double v) {
        double a = Math.abs(u);
        if (horns && segment(a, v, wide * 0.7, 0.68, 0.96, 1.0) < 0.09) return true;
        if (bones && v < -0.35 && (segment(a, v, 0.0, -0.78, 0.95, -0.45) < 0.08 || segment(a, v, 0.0, -0.62, 0.95, -0.98) < 0.08)
                && a > jaw + 0.1) return true;
        boolean head = u * u / (wide * wide) + (v - 0.22) * (v - 0.22) / (0.62 * 0.62) <= 1;
        boolean chin = a <= jaw && v <= -0.2 && v >= -0.82;
        if (!head && !chin) return false;
        double ex = a - wide * 0.45, ey = v - 0.14;
        boolean hole = switch (eyes) {
            case 0 -> ex * ex + ey * ey < 0.036;                                    // rund
            case 1 -> ex * ex / 0.05 + ey * ey / 0.045 < 1 && ey < ex * 0.7 + 0.07;  // böse schräg
            case 2 -> Math.abs(ex) < 0.2 && Math.abs(ey) < 0.2
                    && Math.min(Math.abs(ex - ey), Math.abs(ex + ey)) < 0.09;       // X
            default -> Math.abs(ex) < 0.17 && Math.abs(ey) < 0.15;                  // eckig
        };
        if (hole) return false;
        if (v < -0.08 && v > -0.28 && a < (-0.08 - v) * 0.6) return false;            // Nase
        if (v < -0.5 && v > -0.74 && ((u / jaw + 1) * teeth / 2) % 1 < 0.28) return false; // Zahnlücken
        if (Math.abs(v + 0.47) < 0.03 && a < jaw) return false;                      // Mund
        return !(crack && v > 0.4 && Math.abs(u - 0.12 - 0.08 * Math.sin(v * 22)) < 0.045);
    }

    /** Halbe Größe des Bildes in Blöcken. */
    static int size(int count) { return (int) Math.round(Math.min(160, 6.5 * Math.sqrt(count))); }

    /** Genau {@code count} Punkte (u, v), gleichmäßig über den Kopf verteilt. */
    static List<double[]> points(int count, Random random) {
        Skull skull = new Skull(random);
        List<double[]> grid = new ArrayList<>();
        for (double step = 2.2 / Math.sqrt(count); grid.size() < count; step *= 0.97) {
            grid.clear();
            for (double v = 1; v >= -1; v -= step) {
                for (double u = -1 + step / 2; u <= 1; u += step) {
                    if (skull.filled(u, v)) grid.add(new double[] {u, v});
                }
            }
        }
        List<double[]> chosen = new ArrayList<>(count);
        for (int i = 0; i < count; i++) chosen.add(grid.get((int) ((long) i * grid.size() / count)));
        return chosen;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Totenkopf aus Einschlagpunkten, jedes Mal anders
 */
