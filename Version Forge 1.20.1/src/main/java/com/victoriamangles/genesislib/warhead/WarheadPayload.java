package com.victoriamangles.genesislib.warhead;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/**
 * Eine Sprengkopf-Nutzlast (GLibs-API): welcher Erreger, welche Farbe, welche Gegenstände.
 *
 * @param id       eindeutige ID der Nutzlast, z. B. meinemod:milzbrand
 * @param pathogen ID eines in {@code GenesisRegistries.PATHOGENS} registrierten Erregers
 * @param colour   Farbe als 0xRRGGBB (Schwaden, Anzeige)
 * @param card     Erreger-Karte für den Montagetisch
 * @param rocket   fertige Rakete
 * @param grenade  fertige Granate
 */
public record WarheadPayload(ResourceLocation id, ResourceLocation pathogen, int colour,
                             Supplier<Item> card, Supplier<Item> rocket, Supplier<Item> grenade) {

    /** Kurzschreibweise des Erregers: bei Genesis nur der Pfad, sonst „namespace:pfad“. */
    public String key() {
        return pathogen.getNamespace().equals("genesis") ? pathogen.getPath() : pathogen.toString();
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: GLibs-API: Sprengkopf-Nutzlast (1.20.1)
 */
