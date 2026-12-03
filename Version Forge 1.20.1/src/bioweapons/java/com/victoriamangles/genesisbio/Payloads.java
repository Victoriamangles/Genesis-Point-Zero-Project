package com.victoriamangles.genesisbio;

import com.victoriamangles.genesis.core.PathogenDefinitions;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.item.Item;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Welche Karte zu welchem Erreger gehört. Ein neuer Erreger braucht hier genau einen Eintrag. */
public final class Payloads {

    public record Payload(String pathogen, int colour, RegistryObject<Item> card) {}

    private static final List<Payload> ALL = new ArrayList<>();

    private Payloads() {}

    public static void register(String pathogen, int colour, RegistryObject<Item> card) {
        ALL.add(new Payload(pathogen, colour, card));
    }

    public static List<Payload> all() { return ALL; }

    @Nullable
    public static Payload byCard(ItemStack stack) {
        for (Payload p : ALL) if (stack.is(p.card().get())) return p;
        return null;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Nutzlasten: Erreger, Karte, Farbe (hier kommen neue Erreger dazu)
 */
