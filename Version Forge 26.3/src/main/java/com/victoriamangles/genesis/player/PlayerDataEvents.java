package com.victoriamangles.genesis.player;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.GeneticsEnums.RemoveReason;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IGene;
import com.victoriamangles.genesislib.event.GeneRemoveEvent;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Hängt {@link GenesisPlayerData} an jeden Spieler und kopiert sie beim Respawn (26.3).
 * Capability-Typen werden in Forge 66 automatisch registriert (kein RegisterCapabilitiesEvent mehr).
 */
public final class PlayerDataEvents {

    public static final Capability<GenesisPlayerData> CAP = CapabilityManager.get(new CapabilityToken<>() {});
    private static final Identifier KEY = Identifier.fromNamespaceAndPath(GenesisIds.MODID, "player_data");

    private PlayerDataEvents() {}

    /** Meldet die Listener am Forge-Bus an (EventBus 7: je Event ein eigener BUS). */
    public static void register() {
        AttachCapabilitiesEvent.Entities.BUS.addListener(PlayerDataEvents::attach);
        PlayerEvent.Clone.BUS.addListener(PlayerDataEvents::clone);
    }

    /** Liefert die Daten eines Spielers (oder null, falls nicht angehängt). */
    public static GenesisPlayerData get(Player player) {
        return player.getCapability(CAP).orElse(null);
    }

    private static void attach(AttachCapabilitiesEvent.Entities event) {
        if (!(event.getObject() instanceof Player)) return;
        GenesisPlayerData data = new GenesisPlayerData();
        LazyOptional<GenesisPlayerData> opt = LazyOptional.of(() -> data);
        event.addCapability(KEY, new ICapabilitySerializable<CompoundTag>() {
            @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) { return CAP.orEmpty(cap, opt); }
            @Override public CompoundTag serializeNBT(HolderLookup.Provider registries) { return data.save(); }
            @Override public void deserializeNBT(HolderLookup.Provider registries, CompoundTag nbt) { data.load(nbt); }
        });
    }

    /** Beim Tod nur persistente Felder übernehmen, beim Dimensionswechsel alles. */
    private static void clone(PlayerEvent.Clone event) {
        Player oldP = event.getOriginal();
        oldP.reviveCaps();
        GenesisPlayerData oldD = get(oldP);
        GenesisPlayerData newD = get(event.getEntity());
        if (oldD != null && newD != null) {
            if (event.isWasDeath()) {
                boolean keep = GenesisConfig.GENES_KEPT_ON_DEATH.get();
                newD.copyOnDeath(oldD, keep);
                if (GenesisConfig.HERPES_CLEARED_ON_DEATH.get()) newD.herpesPresent = false;
                // Gene, die beim Tod verloren gehen, melden (GeneRemoveEvent mit Grund DEATH)
                if (!keep && event.getEntity() instanceof ServerPlayer sp) {
                    for (String id : oldD.activeGenes) {
                        IGene g = GenesisRegistries.gene(id);
                        if (g != null) GeneRemoveEvent.BUS.post(new GeneRemoveEvent(sp, g, RemoveReason.DEATH));
                    }
                }
            } else newD.load(oldD.save());
        }
        oldP.invalidateCaps();
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Capability-Anbindung und PlayerEvent.Clone-Handler für Spieler-Daten (26.3)
 */
