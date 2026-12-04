package com.victoriamangles.genesislib;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/**
 * Anschlussstellen für andere Mods und Modpacks: Wer seine Dinge in diese Tags einträgt, wird von Genesis erkannt.
 * Keine Abhängigkeit in beide Richtungen, alles läuft über Datenpakete.
 */
public final class GenesisTags {

    private GenesisTags() {}

    /** Kopfteile, die wie eine Atemmaske gegen Tröpfchen schützen. */
    public static final TagKey<Item> MASKS = item("masks");
    /** Schutzkleidung je Körperteil; ein komplett getragener Satz schützt wie ein heiler BioSeal-Anzug. */
    public static final TagKey<Item> HAZMAT_HEAD = item("hazmat/head");
    public static final TagKey<Item> HAZMAT_CHEST = item("hazmat/chest");
    public static final TagKey<Item> HAZMAT_LEGS = item("hazmat/legs");
    public static final TagKey<Item> HAZMAT_FEET = item("hazmat/feet");
    /** Wesen, die sich nie anstecken (Maschinen, Geister, NPCs). */
    public static final TagKey<EntityType<?>> INFECTION_IMMUNE =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("genesis", "infection_immune"));

    private static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("genesis", path));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Tags als Anschlussstellen fuer andere Mods (GLibs)
 */
