package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.lab.SampleData;
import net.minecraft.world.entity.player.Player;

/** Was PCR-Gerät und ELISA-Lesegerät brauchen: Probe in der Haupthand, Reagenzien in der Zweithand. */
public final class Assays {

    private Assays() {}

    public static boolean handles(String device) {
        return device.equals("pcr_cycler") || device.equals("elisa_reader") || device.equals("sequencer");
    }

    public static String kit(String device) {
        return device.equals("pcr_cycler") ? "pcr_kit" : device.equals("sequencer") ? "sequencing_kit" : "elisa_kit";
    }

    /** blood, swab, stool oder null (für das Gerät ungeeignet). */
    public static String material(String device, String item) {
        if (item == null) return null;
        if (item.startsWith("blood_sample")) return "blood";
        if (device.equals("elisa_reader")) return null;
        return item.equals("swab_sample") ? "swab" : item.equals("stool_sample") ? "stool" : null;
    }

    public static boolean ready(String device, Player p) {
        return material(device, SampleData.path(p.getMainHandItem())) != null && kit(device).equals(SampleData.path(p.getOffhandItem()));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Voraussetzungen für PCR und Antikörpertest (1.20.1)
 */
