package com.victoriamangles.genesislib;

import com.victoriamangles.genesis.core.GeneticsEnums.GeneCategory;
import com.victoriamangles.genesis.core.GeneticsEnums.GeneRarity;
import com.victoriamangles.genesis.core.GeneticsEnums.RemoveReason;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

/**
 * Ein injizierbares Gen (GLibs-API, Designdokument 6.2).
 * Wer implementiert: Genesis Point Zero selbst und Addons.
 * NICHT hier rein: Items, Rezepte, Maschinenlogik.
 */
public interface IGene {

    /** Eindeutige ID, z. B. genesis:gene_night_vision. */
    ResourceLocation getId();

    GeneCategory getCategory();

    GeneRarity getRarity();

    /** Übersetzungsschlüssel der Tier-Quelle (für Buch und Tooltip). */
    String getSourceKey();

    /** Wird beim Injizieren aufgerufen (Attribute setzen, Effekte starten). */
    void onApply(ServerPlayer player);

    /** Wird beim Entfernen aufgerufen. */
    void onRemove(ServerPlayer player, RemoveReason reason);

    /** Dauer-Effekt; wird im Spieler-Tick im Prüfintervall aufgerufen, nicht jeden Tick. */
    default void onTick(ServerPlayer player) {}

    /** Wechselwirkungen: Erreger-ID → Multiplikator auf die Ansteckungschance (0.3 = −70 %). */
    default Map<ResourceLocation, Float> getPathogenInteractions() { return Map.of(); }

    /** Standard: alle Gene sind kombinierbar (Designentscheidung). Addons dürfen einschränken. */
    default boolean isCompatibleWith(IGene other) { return true; }

    default Component getDisplayName() {
        return Component.translatable("gene." + getId().getNamespace() + "." + getId().getPath());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-Schnittstelle für Gene (1.20.1)
 */
