package com.victoriamangles.genesis.player;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.GeneticsEnums.RemoveReason;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IGene;
import com.victoriamangles.genesislib.event.GeneRemoveEvent;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Hängt {@link GenesisPlayerData} an jeden Spieler und kopiert sie beim Respawn.
 * WICHTIG (Designdokument 11.3): Ohne den Clone-Handler gehen beim Tod alle Daten verloren.
 */
public final class PlayerDataEvents {

    public static final Capability<GenesisPlayerData> CAP = CapabilityManager.get(new CapabilityToken<>() {});
    private static final ResourceLocation KEY = ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "player_data");

    private PlayerDataEvents() {}

    /** Mod-Bus: Capability-Typ anmelden. */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(GenesisPlayerData.class);
    }

    /** Liefert die Daten eines Spielers (oder null, falls nicht angehängt). */
    public static GenesisPlayerData get(Player player) {
        return player.getCapability(CAP).orElse(null);
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player)) return;
        GenesisPlayerData data = new GenesisPlayerData();
        LazyOptional<GenesisPlayerData> opt = LazyOptional.of(() -> data);
        event.addCapability(KEY, new ICapabilitySerializable<CompoundTag>() {
            @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) { return CAP.orEmpty(cap, opt); }
            @Override public CompoundTag serializeNBT() { return data.save(); }
            @Override public void deserializeNBT(CompoundTag nbt) { data.load(nbt); }
        });
    }

    /**
     * Respawn/Dimensionswechsel: Beim Dimensionswechsel alles kopieren, beim Tod nur die
     * persistenten Felder (Herpes, Anti-Exploit, Gene laut Config).
     */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        Player oldP = event.getOriginal();
        oldP.reviveCaps(); // alte Caps sind nach dem Tod ungültig – kurz wiederbeleben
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
                        if (g != null) MinecraftForge.EVENT_BUS.post(new GeneRemoveEvent(sp, g, RemoveReason.DEATH));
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
 * description: Capability-Anbindung und PlayerEvent.Clone-Handler für Spieler-Daten (1.20.1)
 */
