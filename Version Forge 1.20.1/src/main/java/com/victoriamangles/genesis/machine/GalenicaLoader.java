package com.victoriamangles.genesis.machine;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.GalenicaRecipes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Lädt die Galenica-Rezepte aus data/<ns>/galenica/*.json (Server-Start und /reload). */
public final class GalenicaLoader extends SimpleJsonResourceReloadListener {

    public GalenicaLoader() {
        super(new Gson(), "galenica");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<GalenicaRecipes.Recipe> list = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                JsonObject o = GsonHelper.convertToJsonObject(json, "recipe");
                List<GalenicaRecipes.Ingredient> in = new ArrayList<>();
                for (JsonElement e : GsonHelper.getAsJsonArray(o, "ingredients")) {
                    JsonObject i = e.getAsJsonObject();
                    in.add(new GalenicaRecipes.Ingredient(GsonHelper.getAsString(i, "item"), GsonHelper.getAsInt(i, "count", 1)));
                }
                String result = GsonHelper.getAsString(o, "result").replaceFirst("^genesis:", "");
                if (in.isEmpty() || in.size() > 3 || !GenesisMod.ITEM_MAP.containsKey(result))
                    throw new IllegalArgumentException("1-3 Zutaten und ein genesis-Item als Ergebnis nötig");
                list.add(new GalenicaRecipes.Recipe(id.toString(), in, result, GsonHelper.getAsInt(o, "count", 1)));
            } catch (RuntimeException ex) {
                GenesisMod.LOGGER.warn("Galenica-Rezept {} fehlerhaft: {}", id, ex.getMessage());
            }
        });
        GalenicaRecipes.replace(list);
        GenesisMod.LOGGER.info("{} Galenica-Rezepte geladen", list.size());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Datapack-Lader der Galenica-Rezepte (1.20.1)
 */
