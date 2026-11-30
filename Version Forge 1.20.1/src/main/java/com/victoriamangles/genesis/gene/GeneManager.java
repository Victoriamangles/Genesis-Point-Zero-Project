package com.victoriamangles.genesis.gene;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.GeneticsEnums.OverlimitBehavior;
import com.victoriamangles.genesis.core.GeneticsEnums.RemoveReason;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IGene;
import com.victoriamangles.genesislib.event.GeneApplyEvent;
import com.victoriamangles.genesislib.event.GeneRemoveEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;

import java.util.ArrayList;
import java.util.List;

/**
 * Injizieren, Entfernen und Ticken von Genen (Spezifikation 5).
 * Einzige Stelle, die {@link GenesisPlayerData#activeGenes} verändert.
 */
public final class GeneManager {

    private GeneManager() {}

    /** Ergebnis einer Injektion. */
    public enum Result { SUCCESS, ALREADY_ACTIVE, INCOMPATIBLE, LIMIT_REACHED, CANCELLED, NO_DATA }

    /**
     * Injiziert ein Gen: Kompatibilität → GeneApplyEvent → Gen-Limit (REJECT oder REPLACE_OLDEST) → onApply.
     * Einmal-Gene (countsToLimit = false) wirken sofort und werden nicht gespeichert.
     */
    public static Result apply(ServerPlayer player, IGene gene) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null) return Result.NO_DATA;
        String id = gene.getId().toString();
        boolean stored = !(gene instanceof LaunchGene lg) || lg.def().countsToLimit();
        if (stored && d.activeGenes.contains(id)) return Result.ALREADY_ACTIVE;
        for (IGene other : genes(player)) {
            if (!gene.isCompatibleWith(other) || !other.isCompatibleWith(gene)) {
                player.sendSystemMessage(Component.translatable("message.genesis.gene.incompatible", gene.getDisplayName(), other.getDisplayName()));
                return Result.INCOMPATIBLE;
            }
        }
        if (MinecraftForge.EVENT_BUS.post(new GeneApplyEvent(player, gene))) return Result.CANCELLED;
        if (stored && d.activeGenes.size() >= GenesisConfig.GENE_LIMIT.get()) {
            if (GenesisConfig.GENE_OVERLIMIT.get() == OverlimitBehavior.REJECT) {
                player.sendSystemMessage(Component.translatable("message.genesis.gene.limit", GenesisConfig.GENE_LIMIT.get()));
                return Result.LIMIT_REACHED;
            }
            remove(player, d.activeGenes.get(0), RemoveReason.REPLACED);
        }
        if (stored) d.activeGenes.add(id);
        gene.onApply(player);
        player.sendSystemMessage(Component.translatable("message.genesis.gene.applied", gene.getDisplayName()));
        return Result.SUCCESS;
    }

    /** Entfernt ein Gen (volle ID). Liefert false, wenn es nicht aktiv war. */
    public static boolean remove(ServerPlayer player, String geneId, RemoveReason reason) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null || !d.activeGenes.remove(geneId)) return false;
        IGene gene = GenesisRegistries.gene(geneId);
        if (gene != null) {
            gene.onRemove(player, reason);
            MinecraftForge.EVENT_BUS.post(new GeneRemoveEvent(player, gene, reason));
        }
        return true;
    }

    /** Entfernt das zuletzt injizierte Gen (Gen-Löscher). Liefert das entfernte Gen oder null. */
    public static IGene removeLatest(ServerPlayer player, RemoveReason reason) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null || d.activeGenes.isEmpty()) return null;
        String id = d.activeGenes.get(d.activeGenes.size() - 1);
        IGene gene = GenesisRegistries.gene(id);
        remove(player, id, reason);
        return gene;
    }

    /** Entfernt alle Gene. Liefert die Anzahl. */
    public static int clear(ServerPlayer player, RemoveReason reason) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null) return 0;
        int n = 0;
        for (String id : new ArrayList<>(d.activeGenes)) if (remove(player, id, reason)) n++;
        return n;
    }

    /** Aktive Gene, die in der Registry bekannt sind (Gene entfernter Addons werden übersprungen). */
    public static List<IGene> genes(Player player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        List<IGene> out = new ArrayList<>();
        if (d == null) return out;
        for (String id : d.activeGenes) {
            IGene g = GenesisRegistries.gene(id);
            if (g != null) out.add(g);
        }
        return out;
    }

    /** Hat der Spieler das Gen? (Pfad im Namespace genesis oder volle ID) */
    public static boolean has(Player player, String gene) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        return d != null && d.activeGenes.contains(gene.contains(":") ? gene : "genesis:" + gene);
    }

    /** Wird im Prüfintervall aus dem Spieler-Tick aufgerufen. */
    public static void tick(ServerPlayer player) {
        for (IGene g : genes(player)) g.onTick(player);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Gen-Verwaltung: Injektion, Limit, Entfernen, Tick (1.20.1)
 */
