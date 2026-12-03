package com.victoriamangles.genesis.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Rezepte des Galenica Table (3.6). Sie kommen als Datapack-JSON aus data/&lt;ns&gt;/galenica/ (Entscheidung 70);
 * jede Version lädt sie beim Server-Reload und setzt sie hier ein. Zutaten mit voller ID, Reihenfolge der Slots egal.
 */
public final class GalenicaRecipes {

    private GalenicaRecipes() {}

    public record Ingredient(String item, int count) {}

    /** @param result Item-Pfad im Namespace genesis */
    public record Recipe(String id, List<Ingredient> ingredients, String result, int count) {}

    private static volatile List<Recipe> recipes = List.of();

    public static void replace(List<Recipe> list) {
        List<Recipe> sorted = new ArrayList<>(list);
        // mehr Zutaten zuerst, damit speziellere Rezepte gewinnen
        sorted.sort((a, b) -> a.ingredients().size() != b.ingredients().size()
                ? b.ingredients().size() - a.ingredients().size() : a.id().compareTo(b.id()));
        recipes = List.copyOf(sorted);
    }

    public static Recipe find(LabRecipes.Stack[] in) {
        for (Recipe r : recipes) if (consume(r, in) != null) return r;
        return null;
    }

    /** Verbrauch je Slot oder null, wenn das Rezept nicht passt (fremde Items in Slots stören). */
    public static int[] consume(Recipe r, LabRecipes.Stack[] in) {
        int[] use = new int[in.length];
        for (Ingredient i : r.ingredients()) {
            int slot = -1;
            for (int s = 0; s < in.length; s++)
                if (use[s] == 0 && in[s].is(i.item()) && in[s].count() >= i.count()) { slot = s; break; }
            if (slot < 0) return null;
            use[slot] = i.count();
        }
        for (int s = 0; s < in.length; s++) if (use[s] == 0 && in[s].item() != null) return null;
        return use;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Rezepte des Galenica Table (gemeinsamer Kern)
 */
