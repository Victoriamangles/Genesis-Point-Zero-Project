package com.victoriamangles.genesis.core;

/**
 * Gemeinsame Aufzählungen des Gen- und Erreger-Systems (Teil der späteren GLibs-API).
 * Reines Java, damit beide Minecraft-Versionen dieselben Werte nutzen.
 */
public final class GeneticsEnums {

    private GeneticsEnums() {}

    /** Gen-Kategorie (Designdokument 5.2). */
    public enum GeneCategory { IMMUNITY, ABILITY, MODIFIER, SPECIAL }

    /**
     * Seltenheit eines Gens. EPIC ergänzt, weil der DNA Breeder (2.4) sie benutzt.
     * Werte = benötigte DNA-Menge und Standard-Erfolgsrate im DNA Breeder (Config überschreibt).
     */
    public enum GeneRarity {
        COMMON(16, 1.00f), UNCOMMON(16, 0.80f), RARE(8, 0.40f), EPIC(4, 0.10f), LEGENDARY(4, 0.02f);

        /** Benötigte Menge Rohes Gen-Material. */
        public final int dnaAmount;
        /** Standard-Erfolgsrate 0.0–1.0. */
        public final float defaultSuccess;

        GeneRarity(int dnaAmount, float defaultSuccess) {
            this.dnaAmount = dnaAmount;
            this.defaultSuccess = defaultSuccess;
        }
    }

    /** Übertragungsweg eines Erregers (6.1). */
    public enum TransmissionType { DROPLET, CONTACT, BIOLOGICAL_WEAPON }

    /** Grund für die Entfernung eines Gens (6.2). REPLACED für gene_overlimit_behavior=REPLACE_OLDEST. */
    public enum RemoveReason { DEATH, DNA_CLEANSE, INCOMPATIBLE, REPLACED, ADMIN }

    /** Verhalten bei Erreichen des Gen-Limits (2.7.5). */
    public enum OverlimitBehavior { REJECT, REPLACE_OLDEST }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Aufzählungen für Gene und Erreger (gemeinsamer Kern)
 */
