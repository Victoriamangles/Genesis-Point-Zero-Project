package com.victoriamangles.genesislib;

import com.victoriamangles.genesis.core.GenesisRegistry;
import com.victoriamangles.genesislib.warhead.WarheadPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Zentrale Registries für Gene und Erreger (GLibs-API, Spezifikation 5 und 6).
 * Addons registrieren in FMLCommonSetupEvent, danach (FMLLoadCompleteEvent) wird eingefroren.
 */
public final class GenesisRegistries {

    private GenesisRegistries() {}

    public static final GenesisRegistry<IGene> GENES = new GenesisRegistry<>("gene");
    public static final GenesisRegistry<IPathogen> PATHOGENS = new GenesisRegistry<>("pathogen");

    public static final GenesisRegistry<WarheadPayload> PAYLOADS = new GenesisRegistry<>("warhead_payload");

    /** In FMLCommonSetupEvent (über enqueueWork) aufrufen. */
    public static WarheadPayload registerPayload(WarheadPayload payload) {
        return PAYLOADS.register(payload.id().toString(), payload);
    }

    /** Nutzlast zur Erreger-Karte oder null. */
    public static WarheadPayload payloadByCard(ItemStack stack) {
        if (!stack.isEmpty()) for (WarheadPayload p : PAYLOADS.values()) if (stack.is(p.card().get())) return p;
        return null;
    }

    /** Nutzlast zur Rakete oder null. */
    public static WarheadPayload payloadByRocket(ItemStack stack) {
        if (!stack.isEmpty()) for (WarheadPayload p : PAYLOADS.values()) if (stack.is(p.rocket().get())) return p;
        return null;
    }

    /** Nutzlast zum Erreger-Schlüssel ({@link WarheadPayload#key()}) oder null. */
    public static WarheadPayload payloadByKey(String key) {
        for (WarheadPayload p : PAYLOADS.values()) if (p.key().equals(key)) return p;
        return null;
    }

    /**
     * Platzhalter-ID in {@link IGene#getPathogenInteractions()}: Der Multiplikator gilt für alle Erreger
     * (z. B. gene_broad_immunity −25 %). Er wird zusätzlich zum erregereigenen Wert angewendet.
     */
    public static final String ALL_PATHOGENS = "genesis:all";

    public static IGene registerGene(IGene gene) {
        return GENES.register(gene.getId().toString(), gene);
    }

    public static IPathogen registerPathogen(IPathogen pathogen) {
        return PATHOGENS.register(pathogen.getId().toString(), pathogen);
    }

    /** Gen zur ID oder null. */
    public static IGene gene(ResourceLocation id) {
        return GENES.get(id.toString());
    }

    /** Gen zur Text-ID ("genesis:gene_x" oder kurz "gene_x") oder null. */
    public static IGene gene(String id) {
        return GENES.get(id.contains(":") ? id : "genesis:" + id);
    }

    /** Erreger zur ID oder null. */
    public static IPathogen pathogen(ResourceLocation id) {
        return PATHOGENS.get(id.toString());
    }

    /** Erreger zur Text-ID ("genesis:corona" oder kurz "corona") oder null. */
    public static IPathogen pathogen(String id) {
        return PATHOGENS.get(id.contains(":") ? id : "genesis:" + id);
    }

    /** Friert beide Registries ein (ruft Genesis Point Zero selbst in FMLLoadCompleteEvent auf). */
    public static void freeze() {
        GENES.freeze();
        PATHOGENS.freeze();
        PAYLOADS.freeze();
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Gen- und Erreger-Registries der GLibs-API (1.20.1)
 */
