package com.victoriamangles.genesis.core;

import java.util.List;

/**
 * Zentrale Liste aller Registrierungs-IDs von Genesis Point Zero.
 * Beide Minecraft-Versionen (1.20.1 und 26.3) registrieren ihre Items und Blöcke
 * aus genau dieser Liste – so bleiben IDs, Texturnamen und Übersetzungsschlüssel
 * in beiden Versionen identisch.
 * NICHT hier rein: Minecraft-Klassen. Dieses Paket ist reines Java (Java 17).
 */
public final class GenesisIds {

    /** Mod-ID / Namespace für alle IDs, Texturen und Übersetzungen. */
    public static final String MODID = "genesis";

    private GenesisIds() {}

    /** Thematische Gruppe im Creative Tab (Reihenfolge = Anzeige-Reihenfolge). */
    public enum Group { MEDICAL, PROTECTION, PLASMA, DNA, GENE, BIOAGENT, COMPONENT, MACHINE }

    /**
     * Ein Eintrag der Registry.
     *
     * @param id        Pfad der ID (ohne Namespace), zugleich Textur- und Modellname
     * @param group     Gruppe im Creative Tab
     * @param maxStack  maximale Stapelgröße (1 = nicht stapelbar)
     * @param nameDe    Anzeigename Deutsch
     * @param nameEn    Anzeigename Englisch
     */
    public record Entry(String id, Group group, int maxStack, String nameDe, String nameEn) {}

    /** Alle reinen Items (ohne Block-Items). */
    public static final List<Entry> ITEMS = List.of(
        // --- Medizin ---
        new Entry("syringe_empty", Group.MEDICAL, 16, "Leere Spritze", "Empty Syringe"),
        new Entry("blood_sample_player", Group.MEDICAL, 1, "Spieler-Blutprobe", "Player Blood Sample"),
        new Entry("blood_sample_mob", Group.MEDICAL, 1, "Tier-/Mob-Probe", "Mob Blood Sample"),
        new Entry("vaccine", Group.MEDICAL, 16, "Impfung (Spritze)", "Vaccine Syringe"),
        new Entry("medkit_normal", Group.MEDICAL, 16, "Normales Medi Kit", "Medkit"),
        new Entry("cure_special", Group.MEDICAL, 16, "Spezial-Heilmittel", "Special Cure"),
        new Entry("cure_corona", Group.MEDICAL, 16, "Corona-Medikament", "Corona Medication"),
        new Entry("antipyretic", Group.MEDICAL, 16, "Fiebersenker", "Antipyretic"),
        new Entry("thermometer", Group.MEDICAL, 1, "Fiebermessgerät", "Thermometer"),
        new Entry("pill_capsule", Group.MEDICAL, 64, "Pillenhülle", "Pill Capsule"),
        new Entry("soap", Group.MEDICAL, 16, "Desinfektionsseife", "Disinfectant Soap"),
        new Entry("kelp_shell_raw", Group.MEDICAL, 64, "Kelp Shell (Roh)", "Raw Kelp Shell"),
        new Entry("kelp_shell_dried", Group.MEDICAL, 64, "Kelp Shell (Getrocknet)", "Dried Kelp Shell"),
        new Entry("sterile_fabric", Group.MEDICAL, 64, "Sterile Fabric", "Sterile Fabric"),
        new Entry("genesis_kodex_pathogen", Group.MEDICAL, 1, "Genesis Kodex: Erreger", "Genesis Codex: Pathogens"),
        new Entry("genesis_kodex_dna", Group.DNA, 1, "Genesis Kodex: DNA", "Genesis Codex: DNA"),
        new Entry("lab_steel_plate", Group.COMPONENT, 64, "Laborstahlplatte", "Lab Steel Plate"),
        new Entry("sterile_glass", Group.COMPONENT, 64, "Sterilglas", "Sterile Glass"),
        new Entry("circuit_board", Group.COMPONENT, 64, "Steuerplatine", "Control Board"),
        new Entry("micro_pump", Group.COMPONENT, 64, "Mikropumpe", "Micro Pump"),
        new Entry("hepa_filter", Group.COMPONENT, 64, "HEPA-Filter", "HEPA Filter"),
        new Entry("sensor_module", Group.COMPONENT, 64, "Sensormodul", "Sensor Module"),
        new Entry("rapid_test", Group.MEDICAL, 16, "Schnelltest", "Rapid Test"),
        new Entry("diagnostic_scanner", Group.MEDICAL, 1, "Diagnose-Scanner", "Diagnostic Scanner"),
        new Entry("insect_repellent", Group.MEDICAL, 16, "Insektenschutzmittel", "Insect Repellent"),
        new Entry("vaccine_viral", Group.MEDICAL, 16, "Virus-Impfstoff (Mehrfach)", "Combined Viral Vaccine"),
        new Entry("vaccine_bacterial", Group.MEDICAL, 16, "Bakterien-Impfstoff (Mehrfach)", "Combined Bacterial Vaccine"),
        new Entry("oral_rehydration", Group.MEDICAL, 16, "Elektrolytlösung", "Oral Rehydration Salts"),
        new Entry("wound_antiseptic", Group.MEDICAL, 16, "Wunddesinfektion", "Wound Antiseptic"),
        new Entry("water_filter", Group.MEDICAL, 16, "Wasserfilter-Tabletten", "Water Purification Tablets"),
        new Entry("glass_slide", Group.COMPONENT, 64, "Objektträger", "Glass Slide"),
        new Entry("petri_dish", Group.COMPONENT, 64, "Agarplatte", "Agar Plate"),
        new Entry("blood_smear", Group.MEDICAL, 16, "Blutausstrich", "Blood Smear"),
        new Entry("blood_culture", Group.MEDICAL, 16, "Blutkultur", "Blood Culture"),
        new Entry("gram_stain", Group.COMPONENT, 64, "Gramfärbe-Set", "Gram Stain Kit"),
        new Entry("antibiotic_discs", Group.COMPONENT, 64, "Antibiotika-Testplättchen", "Antibiotic Test Discs"),
        new Entry("culture_grown", Group.MEDICAL, 16, "Bewachsene Blutkultur", "Grown Blood Culture"),
        new Entry("gram_slide", Group.MEDICAL, 16, "Gram-Präparat", "Gram Slide"),
        new Entry("antibiogram_plate", Group.MEDICAL, 16, "Angesetztes Antibiogramm", "Prepared Antibiogram"),
        new Entry("antibiogram_result", Group.MEDICAL, 16, "Antibiogramm", "Antibiogram"),
        new Entry("swab", Group.COMPONENT, 64, "Abstrichtupfer", "Swab"),
        new Entry("stool_cup", Group.COMPONENT, 64, "Probenbecher (Stuhl)", "Stool Cup"),
        new Entry("swab_sample", Group.MEDICAL, 16, "Abstrichprobe", "Swab Sample"),
        new Entry("stool_sample", Group.MEDICAL, 16, "Stuhlprobe", "Stool Sample"),
        new Entry("stool_slide", Group.MEDICAL, 16, "Stuhlpräparat", "Stool Slide"),
        new Entry("pcr_kit", Group.COMPONENT, 64, "PCR-Reagenzien", "PCR Reagents"),
        new Entry("elisa_kit", Group.COMPONENT, 64, "ELISA-Testplatte", "ELISA Plate"),
        new Entry("patient_file", Group.MEDICAL, 1, "Patientenakte", "Patient File"),
        new Entry("sequencing_kit", Group.COMPONENT, 64, "Sequenzier-Reagenzien", "Sequencing Reagents"),
        new Entry("isolation_sign", Group.MEDICAL, 1, "Isolationsschild", "Isolation Sign"),
        // --- Schutzausrüstung (Rüstungsverhalten folgt in Phase 2, jetzt als Platzhalter-Items) ---
        new Entry("mask", Group.PROTECTION, 1, "Schutzmaske", "Face Mask"),
        new Entry("bioseal_helmet", Group.PROTECTION, 1, "BioSeal Helm", "BioSeal Helmet"),
        new Entry("bioseal_chest", Group.PROTECTION, 1, "BioSeal Torso", "BioSeal Chestplate"),
        new Entry("bioseal_legs", Group.PROTECTION, 1, "BioSeal Hose", "BioSeal Leggings"),
        new Entry("bioseal_boots", Group.PROTECTION, 1, "BioSeal Stiefel", "BioSeal Boots"),
        new Entry("bioseal_gloves", Group.PROTECTION, 1, "BioSeal Handschuhe", "BioSeal Gloves"),
        new Entry("bioseal_filter", Group.PROTECTION, 1, "BioSeal Atemfilter", "BioSeal Breathing Filter"),
        // --- Plasma, Seren, Proben ---
        new Entry("plasma_clean", Group.PLASMA, 16, "Reines Blutplasma", "Clean Blood Plasma"),
        new Entry("plasma_infected", Group.PLASMA, 16, "Infiziertes Plasma", "Infected Plasma"),
        new Entry("plasma_viral_high", Group.PLASMA, 16, "Hochvirales Plasma", "Highly Viral Plasma"),
        new Entry("plasma_concentrate", Group.PLASMA, 16, "Plasma-Konzentrat", "Plasma Concentrate"),
        new Entry("serum_base", Group.PLASMA, 16, "Basis-Serum", "Base Serum"),
        new Entry("cerebrospinal_fluid", Group.PLASMA, 16, "Rückenmarksflüssigkeit", "Cerebrospinal Fluid"),
        new Entry("lymph_fluid", Group.PLASMA, 16, "Lymphflüssigkeit", "Lymph Fluid"),
        new Entry("cell_medium_clean", Group.PLASMA, 16, "Zellmedium (Rein)", "Clean Cell Medium"),
        new Entry("pathogen_sample_bacterial", Group.PLASMA, 16, "Bakterien-Probe", "Bacterial Sample"),
        new Entry("pathogen_sample_viral", Group.PLASMA, 16, "Viren-Probe", "Viral Sample"),
        new Entry("pathogen_concentrate", Group.PLASMA, 16, "Erreger-Konzentrat", "Pathogen Concentrate"),
        // --- DNA ---
        new Entry("gene_material_raw", Group.DNA, 16, "Rohes Gen-Material", "Raw Gene Material"),
        new Entry("plasmid_carrier", Group.DNA, 16, "Plasmid-Träger", "Plasmid Carrier"),
        new Entry("plasmid_syringe_empty", Group.DNA, 16, "Plasmid-Spritze (leer)", "Empty Plasmid Syringe"),
        new Entry("plasmid_syringe_filled", Group.DNA, 1, "Plasmid-Spritze (gefüllt)", "Filled Plasmid Syringe"),
        new Entry("plasmid_syringe_purge", Group.DNA, 1, "Gen-Löscher", "Gene Purge Syringe"),
        new Entry("pathogen_profile", Group.DNA, 16, "Erregerprofil", "Pathogen Profile"),
        // --- 14 Launch-Gene als Plasmid-Spritzen ---
        new Entry("gene_corona_immunity", Group.GENE, 1, "Gen: Corona-Immunität", "Gene: Corona Immunity"),
        new Entry("gene_herpes_suppression", Group.GENE, 1, "Gen: Herpes-Unterdrückung", "Gene: Herpes Suppression"),
        new Entry("gene_zombie_resistance", Group.GENE, 1, "Gen: Zombie-Resistenz", "Gene: Zombie Resistance"),
        new Entry("gene_fever_tolerance", Group.GENE, 1, "Gen: Fieber-Toleranz", "Gene: Fever Tolerance"),
        new Entry("gene_broad_immunity", Group.GENE, 1, "Gen: Breit-Immunität", "Gene: Broad Immunity"),
        new Entry("gene_night_vision", Group.GENE, 1, "Gen: Nachtsicht", "Gene: Night Vision"),
        new Entry("gene_speed_boost", Group.GENE, 1, "Gen: Geschwindigkeit", "Gene: Speed"),
        new Entry("gene_water_breath", Group.GENE, 1, "Gen: Wasserlunge", "Gene: Water Breathing"),
        new Entry("gene_jump_boost", Group.GENE, 1, "Gen: Sprungkraft", "Gene: Jump Boost"),
        new Entry("gene_mining_speed", Group.GENE, 1, "Gen: Abbaugeschwindigkeit", "Gene: Mining Speed"),
        new Entry("gene_strength", Group.GENE, 1, "Gen: Stärke", "Gene: Strength"),
        new Entry("gene_regeneration", Group.GENE, 1, "Gen: Regeneration", "Gene: Regeneration"),
        new Entry("gene_fall_damage", Group.GENE, 1, "Gen: Kein Fallschaden", "Gene: No Fall Damage"),
        new Entry("gene_dna_cleanse_herpes", Group.GENE, 1, "Gen: DNA-Reinigung (Herpes)", "Gene: DNA Cleanse (Herpes)"),
        new Entry("gene_pathogen_detect", Group.GENE, 1, "Gen: Erreger-Erkennung", "Gene: Pathogen Detection"),
        new Entry("gene_temperature_adapt", Group.GENE, 1, "Gen: Temperatur-Anpassung", "Gene: Temperature Adaptation"),
        // --- Kampfstoffe ---
        new Entry("bioagent_arrow_herpes", Group.BIOAGENT, 16, "Kampfstoff-Pfeil (Herpes)", "Bioagent Arrow (Herpes)"),
        new Entry("bioagent_grenade_herpes", Group.BIOAGENT, 16, "Kampfstoff-Granate (Herpes)", "Bioagent Grenade (Herpes)"),
        new Entry("bioagent_rpg_herpes", Group.BIOAGENT, 16, "Kampfstoff-RPG (Herpes)", "Bioagent RPG (Herpes)"),
        new Entry("bioagent_arrow_zombie", Group.BIOAGENT, 16, "Kampfstoff-Pfeil (Zombie)", "Bioagent Arrow (Zombie)"),
        new Entry("bioagent_grenade_zombie", Group.BIOAGENT, 16, "Kampfstoff-Granate (Zombie)", "Bioagent Grenade (Zombie)"),
        new Entry("bioagent_rpg_zombie", Group.BIOAGENT, 16, "Kampfstoff-RPG (Zombie)", "Bioagent RPG (Zombie)"),
        new Entry("bioagent_arrow_corona", Group.BIOAGENT, 16, "Kampfstoff-Pfeil (Corona)", "Bioagent Arrow (Corona)"),
        new Entry("bioagent_grenade_corona", Group.BIOAGENT, 16, "Kampfstoff-Granate (Corona)", "Bioagent Grenade (Corona)"),
        new Entry("bioagent_rpg_corona", Group.BIOAGENT, 16, "Kampfstoff-RPG (Corona)", "Bioagent RPG (Corona)"),
        new Entry("bioagent_grenade_spore", Group.BIOAGENT, 16, "Kampfstoff-Granate (Sporenfieber)", "Bioagent Grenade (Spore Fever)"),
        new Entry("bioagent_rpg_spore", Group.BIOAGENT, 16, "Kampfstoff-RPG (Sporenfieber)", "Bioagent RPG (Spore Fever)"),
        new Entry("bioagent_grenade_frost", Group.BIOAGENT, 16, "Kampfstoff-Granate (Frostfäule)", "Bioagent Grenade (Frost Blight)"),
        new Entry("bioagent_rpg_frost", Group.BIOAGENT, 16, "Kampfstoff-RPG (Frostfäule)", "Bioagent RPG (Frost Blight)"),
        new Entry("bioagent_grenade_ender", Group.BIOAGENT, 16, "Kampfstoff-Granate (Ender-Resonanz)", "Bioagent Grenade (Ender Resonance)"),
        new Entry("bioagent_rpg_ender", Group.BIOAGENT, 16, "Kampfstoff-RPG (Ender-Resonanz)", "Bioagent RPG (Ender Resonance)"),
        new Entry("bioagent_casing_arrow", Group.BIOAGENT, 64, "Pfeil-Hülle (leer)", "Empty Arrow Casing"),
        new Entry("bioagent_casing_grenade", Group.BIOAGENT, 64, "Granaten-Hülle (leer)", "Empty Grenade Casing"),
        new Entry("bioagent_casing_rpg", Group.BIOAGENT, 16, "RPG-Munition (leer)", "Empty RPG Casing"),
        new Entry("bioagent_launcher", Group.BIOAGENT, 1, "Kampfstoff-Werfer", "Bioagent Launcher")
    );

    /** Alle Blöcke (je ein Block-Item mit gleicher ID). */
    public static final List<Entry> BLOCKS = List.of(
        new Entry("centrifuge", Group.MACHINE, 64, "Zentrifuge", "Centrifuge"),
        new Entry("incubator", Group.MACHINE, 64, "Inkubator", "Incubator"),
        new Entry("dna_analyser", Group.MACHINE, 64, "DNA Analyser", "DNA Analyser"),
        new Entry("dna_breeder", Group.MACHINE, 64, "DNA Breeder", "DNA Breeder"),
        new Entry("desinfector", Group.MACHINE, 64, "Desinfector", "Desinfector"),
        new Entry("galenica_table", Group.MACHINE, 64, "Galenica Table", "Galenica Table"),
        new Entry("microscope", Group.MACHINE, 64, "Mikroskop", "Microscope"),
        new Entry("hospital_bed", Group.MACHINE, 64, "Krankenbett", "Hospital Bed"),
        new Entry("vaccine_fridge", Group.MACHINE, 64, "Impfstoff-Kühlschrank", "Vaccine Fridge"),
        new Entry("prep_table", Group.MACHINE, 64, "Probentisch", "Preparation Table"),
        new Entry("electron_microscope", Group.MACHINE, 64, "Elektronenmikroskop", "Electron Microscope"),
        new Entry("pcr_cycler", Group.MACHINE, 64, "PCR-Gerät", "PCR Cycler"),
        new Entry("elisa_reader", Group.MACHINE, 64, "ELISA-Lesegerät", "ELISA Reader"),
        new Entry("sequencer", Group.MACHINE, 64, "DNA-Sequenzierer", "DNA Sequencer"),
        new Entry("health_office", Group.MACHINE, 64, "Meldestelle", "Health Office Terminal"),
        new Entry("military_warheads_table", Group.MACHINE, 64, "Military Warheads Table", "Military Warheads Table"),
        new Entry("bioagent_dispenser", Group.MACHINE, 64, "Bioagent Dispenser", "Bioagent Dispenser")
    );
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Zentrale Item-/Block-Liste für beide Minecraft-Versionen (gemeinsamer Kern)
 */
