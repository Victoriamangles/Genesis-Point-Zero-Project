package com.victoriamangles.genesis;

import com.victoriamangles.genesis.core.GeneDefinitions;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.gene.LaunchGene;
import com.victoriamangles.genesis.pathogen.LaunchPathogen;
import com.victoriamangles.genesislib.GenesisRegistries;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;

/**
 * Trägt die Launch-Gene und -Erreger in die GLibs-Registries ein und friert sie nach dem Laden ein.
 */
public final class GenesisContent {

    private GenesisContent() {}

    /** Im Mod-Konstruktor: eigene Inhalte vor allen Addons (die in FMLCommonSetupEvent folgen). */
    public static void registerLaunchContent() {
        for (PathogenDefinitions.Def d : PathogenDefinitions.LAUNCH) GenesisRegistries.registerPathogen(new LaunchPathogen(d));
        com.victoriamangles.genesis.pathogen.DataPathogens.register();
        for (GeneDefinitions.Def d : GeneDefinitions.LAUNCH) GenesisRegistries.registerGene(new LaunchGene(d));
    }

    /** Mod-Bus: nach allen Setup-Phasen einfrieren. */
    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        GenesisRegistries.freeze();
        GenesisMod.LOGGER.info("Genesis-Registries eingefroren: {} Gene, {} Erreger",
                GenesisRegistries.GENES.size(), GenesisRegistries.PATHOGENS.size());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Registrierung der Launch-Gene/-Erreger und Einfrieren der Registries (1.20.1)
 */
