package com.victoriamangles.genesisbio;

/**
 * Wirkung einer Salve. Punkt: alle auf eine Stelle, der Radius wächst mit der Wurzel der Raketenzahl.
 * Streuen: gleichmäßig um das Ziel verteilt, die Fläche wächst mit der Raketenzahl, jede etwas stärker.
 */
public final class Salvo {

    /** Ab so vielen Raketen auf einen Punkt (15 × 15) erscheint der Atompilz. */
    public static final int MUSHROOM_COUNT = 225;

    public static final int POINT = 0, SPREAD = 1, SKULL = 2;
    /** Ab so vielen Anlagen (15 × 15) gibt es den Totenkopf. */
    public static final int SKULL_COUNT = 225;

    private Salvo() {}

    /** Kleine Einschläge, damit das Bild erkennbar bleibt: Radius passend zum Abstand der Punkte. */
    public static float skullPower(int count) {
        double spacing = Skull.size(count) * 1.7 / Math.sqrt(Math.max(1, count));
        return (float) (Math.max(4, spacing * 0.55) / baseRadius());
    }

    /** Radius einer einzelnen, normalen Rakete in Blöcken. */
    public static double baseRadius() { return BioweaponsConfig.STRENGTH.get() * 2; }

    /** Faktor auf Spreng- und Seuchenradius jeder Rakete. */
    public static float power(boolean spread, int count) {
        if (count <= 1) return 1f;
        if (spread) return (float) (1 + 0.05 * Math.log(count) / Math.log(2));
        return (float) Math.max(1, Math.min(Math.sqrt(count), BioweaponsConfig.POINT_MAX.get() / baseRadius()));
    }

    /** Wie weit die Einschläge beim Streuen höchstens vom Ziel liegen. */
    public static double scatter(int count) {
        return count <= 1 ? 0 : Math.min(baseRadius() * 0.8 * Math.sqrt(count), BioweaponsConfig.SPREAD_MAX.get());
    }

    /** Abweichung der Rakete {@code i} von {@code count}: Sonnenblumen-Muster, deckt den Kreis ohne Lücken. */
    public static int[] offset(int i, int count) {
        double r = scatter(count) * Math.sqrt((i + 0.5) / count), a = i * 2.399963;
        return new int[] {(int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r)};
    }

    /** Ungefährer Wirkradius der ganzen Salve um das Ziel. */
    public static int reach(int mode, int count) {
        if (count <= 0) return 0;
        if (mode == SKULL) return Skull.size(count);
        boolean spread = mode == SPREAD;
        return (int) Math.round(baseRadius() * power(spread, count) + (spread ? scatter(count) : 0));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Salvenwirkung: Punktziel oder Streuung
 */
