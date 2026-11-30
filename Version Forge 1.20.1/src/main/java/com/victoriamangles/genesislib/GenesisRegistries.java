package com.victoriamangles.genesislib;

import com.victoriamangles.genesis.core.GenesisRegistry;
import net.minecraft.resources.ResourceLocation;

/**
 * Zentrale Registries für Gene und Erreger (GLibs-API, Spezifikation 5 und 6).
 * Addons registrieren in FMLCommonSetupEvent, danach (FMLLoadCompleteEvent) wird eingefroren.
 */
public final class GenesisRegistries {

    private GenesisRegistries() {}

    public static final GenesisRegistry<IGene> GENES = new GenesisRegistry<>("gene");
    public static final GenesisRegistry<IPathogen> PATHOGENS = new GenesisRegistry<>("pathogen");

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
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Gen- und Erreger-Registries der GLibs-API (1.20.1)
 */
