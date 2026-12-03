package com.victoriamangles.genesis.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.GeneSources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lädt Tier-Quellen aus data/<ns>/gene_sources/*.json (Server-Start und /reload). */
public final class GeneSourceLoader extends SimpleJsonResourceReloadListener<JsonElement> {

    public GeneSourceLoader() {
        super(ExtraCodecs.JSON, FileToIdConverter.json("gene_sources"));
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, List<String>> sources = new HashMap<>();
        Set<String> mammals = new HashSet<>();
        files.forEach((id, json) -> {
            try {
                JsonObject o = GsonHelper.convertToJsonObject(json, "gene_sources");
                for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(o, "sources", new JsonObject()).entrySet()) {
                    List<String> genes = sources.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                    for (JsonElement g : e.getValue().getAsJsonArray()) genes.add(g.getAsString().replaceFirst("^genesis:", ""));
                }
                for (JsonElement m : GsonHelper.getAsJsonArray(o, "mammals", new com.google.gson.JsonArray())) mammals.add(m.getAsString());
            } catch (RuntimeException ex) {
                GenesisMod.LOGGER.warn("Gen-Quellen {} fehlerhaft: {}", id, ex.getMessage());
            }
        });
        GeneSources.replaceExtra(sources, mammals);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Datapack-Lader der Tier-Quellen (26.3)
 */
