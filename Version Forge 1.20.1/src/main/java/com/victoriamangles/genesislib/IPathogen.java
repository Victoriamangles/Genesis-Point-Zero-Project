package com.victoriamangles.genesislib;

import com.victoriamangles.genesis.core.GeneticsEnums.TransmissionType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Ein Erreger mit Stufensystem (GLibs-API, Designdokument 6.1).
 * Arbeitet mit LivingEntity statt nur ServerPlayer, weil Herpes und Zombievirus
 * auch Tiere und NPCs infizieren.
 */
public interface IPathogen {

    /** Eindeutige ID, z. B. genesis:corona. */
    ResourceLocation getId();

    /** Höchste Stufe (Standard 5). */
    default int getMaxStage() { return 5; }

    TransmissionType getTransmissionType();

    /**
     * Ansteckungswahrscheinlichkeit pro Prüfintervall.
     *
     * @param distance  Abstand zur Quelle in Blöcken
     * @param genes     aktive Gene des Ziels
     * @return 0.0–1.0
     */
    float getInfectionChance(double distance, List<IGene> genes);

    /** Stufen-Effekte; wird im Prüfintervall aufgerufen. */
    void onTick(LivingEntity entity, int stage);

    /** Kann dieser Gegenstand den Erreger auf der aktuellen Stufe heilen? */
    boolean canHeal(LivingEntity entity, int stage, ItemStack stack);

    /** Inkubationszeit in Ticks (zufällig zwischen Config-Min und -Max). */
    int rollIncubationTicks(net.minecraft.util.RandomSource random);

    /** true = schon während der Inkubation ansteckend. */
    boolean isContagiousDuringIncubation();

    /**
     * Ansteckung durch einen Sprengkopf oder eine Granate. Erreger aus anderen Mods überschreiben das und
     * infizieren das Ziel selbst; die Genesis-Erreger werden von der Hauptmod behandelt.
     *
     * @param source Verursacher oder null
     * @param chance 0.0–1.0
     */
    default void exposeByBioagent(LivingEntity target, net.minecraft.world.entity.Entity source, float chance) { }

    default Component getDisplayName() {
        return Component.translatable("pathogen." + getId().getNamespace() + "." + getId().getPath());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Schnittstelle für Erreger (1.20.1)
 */
