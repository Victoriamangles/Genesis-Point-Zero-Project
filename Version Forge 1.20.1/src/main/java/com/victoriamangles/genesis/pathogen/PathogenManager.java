package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.GeneticsEnums.TransmissionType;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.core.PathogenState;
import com.victoriamangles.genesis.gene.GeneManager;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IPathogen;
import com.victoriamangles.genesislib.event.PathogenInfectEvent;
import com.victoriamangles.genesislib.event.PathogenStageChangeEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import java.util.ArrayList;
import java.util.Map;

/**
 * Erreger an Spielern (Spezifikation 4): Infizieren, Heilen, Stufenverlauf, Tröpfchen-Ansteckung, Masken-Tragezeit.
 * Alles läuft im Prüfintervall, die Nähe-Suche nur um infizierte Spieler herum.
 * Kontakt-Übertragung: HerpesManager, ZombieManager, InfectionEvents. Tiere/NPCs folgen mit den Kampfstoffen.
 */
public final class PathogenManager {

    private PathogenManager() {}

    public static final String CORONA_ID = GenesisIds.MODID + ":" + PathogenDefinitions.CORONA;

    // ---------------------------------------------------------------- Zustand lesen/schreiben

    public static PathogenState read(CompoundTag t) {
        return new PathogenState(t.getInt("stage"), t.getInt("timer"), t.getInt("incubation"), t.getBoolean("expired"));
    }

    public static CompoundTag write(PathogenState s) {
        CompoundTag t = new CompoundTag();
        t.putInt("stage", s.stage);
        t.putInt("timer", s.timer);
        t.putInt("incubation", s.incubation);
        t.putBoolean("expired", s.expired);
        return t;
    }

    /** Zustand eines Erregers oder null, wenn nicht infiziert. */
    public static PathogenState state(Player player, String pathogenId) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        CompoundTag t = d == null ? null : d.activePathogens.get(full(pathogenId));
        return t == null ? null : read(t);
    }

    /** Stufe: −1 = nicht infiziert, 0 = Inkubation, sonst 1 … max. */
    public static int stage(Player player, String pathogenId) {
        PathogenState s = state(player, pathogenId);
        return s == null ? -1 : s.stage;
    }

    public static boolean vaccinated(Player player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        return d != null && d.vaccineExpiry > player.level().getGameTime();
    }

    // ---------------------------------------------------------------- Infizieren / Heilen

    /**
     * Infiziert einen Spieler (PathogenInfectEvent kann abbrechen). Impfung prüft der Aufrufer,
     * damit Admin-Befehle auch Geimpfte infizieren können.
     */
    public static boolean infect(ServerPlayer target, IPathogen pathogen, Entity source) {
        GenesisPlayerData d = PlayerDataEvents.get(target);
        String id = pathogen.getId().toString();
        if (target instanceof net.minecraftforge.common.util.FakePlayer) return false; // Automaten anderer Mods
        if (d == null || d.activePathogens.containsKey(id)) return false;
        if (pathogen instanceof DataPathogen data && data.immune(target)) return false;
        if (MinecraftForge.EVENT_BUS.post(new PathogenInfectEvent(target, pathogen, source))) return false;
        PathogenState s = PathogenState.infect(pathogen.rollIncubationTicks(target.getRandom()));
        d.activePathogens.put(id, write(s));
        if (id.equals(GenesisIds.MODID + ":" + PathogenDefinitions.HERPES)) d.herpesPresent = true;
        Records.contact(target, source);
        // der Stamm des Überträgers geht mit und kann dabei mutieren
        if (source instanceof ServerPlayer from) {
            GenesisPlayerData fd = PlayerDataEvents.get(from);
            CompoundTag tag = fd == null ? null : fd.activePathogens.get(id);
            if (tag != null) Strains.write(d.activePathogens.get(id),
                    Strains.read(tag).pass(new java.util.Random(target.getRandom().nextLong())));
        }
        if (s.stage > 0) stageMessage(target, pathogen, s.stage);
        return true;
    }

    /** Entfernt einen Erreger vollständig. */
    public static boolean cure(ServerPlayer target, String pathogenId) {
        GenesisPlayerData d = PlayerDataEvents.get(target);
        String id = full(pathogenId);
        if (d == null || d.activePathogens.remove(id) == null) return false;
        Records.recovered(target, id);
        if (GenesisRegistries.pathogen(id) instanceof DataPathogen data && data.lastingImmunity) PreventionItem.remember(target, id);
        if (id.equals(GenesisIds.MODID + ":" + PathogenDefinitions.HERPES)) {
            d.herpesPresent = false;
            d.herpesOutbreakStage = 0;
        }
        return true;
    }

    /** Setzt die Stufe direkt (Admin-Befehl). Stufe 0 = zurück in die Inkubation. */
    public static boolean setStage(ServerPlayer target, IPathogen pathogen, int stage) {
        GenesisPlayerData d = PlayerDataEvents.get(target);
        if (d == null) return false;
        int st = Math.max(0, Math.min(stage, pathogen.getMaxStage()));
        PathogenState s = st == 0 ? new PathogenState(0, 0, Math.max(20, pathogen.rollIncubationTicks(target.getRandom())), false)
                : new PathogenState(st, 0, 0, false);
        String key = pathogen.getId().toString();
        d.activePathogens.put(key, Strains.write(write(s), Strains.read(d.activePathogens.get(key))));
        if (st > 0) stageMessage(target, pathogen, st);
        return true;
    }

    /**
     * Wendet ein Heilmittel auf alle passenden Erreger an (IPathogen#canHeal).
     * Auf der letzten Stufe würfelt das Spezial-Heilmittel die Erfolgschance.
     *
     * @return −1 = Mittel passt zu keinem Erreger (nicht verbrauchen), 0 = verbraucht ohne Heilung, sonst Anzahl geheilter Erreger
     */
    public static int applyCure(ServerPlayer target, ItemStack stack) {
        GenesisPlayerData d = PlayerDataEvents.get(target);
        if (d == null) return -1;
        int matched = 0, healed = 0;
        for (String id : new ArrayList<>(d.activePathogens.keySet())) {
            IPathogen p = GenesisRegistries.pathogen(id);
            if (p == null) continue;
            PathogenState s = read(d.activePathogens.get(id));
            if (!p.canHeal(target, s.stage, stack)) continue;
            matched++;
            float chance = s.stage >= p.getMaxStage() && p instanceof LaunchPathogen lp ? lp.def().finalCureChance() : 1f;
            if ("antibiotic".equals(com.victoriamangles.genesis.lab.SampleData.path(stack))) chance *= 1f - 0.15f * PreventionItem.resistance(target);
            if (target.getRandom().nextFloat() < chance) {
                cure(target, id);
                healed++;
            }
        }
        return matched == 0 ? -1 : healed;
    }

    // ---------------------------------------------------------------- Tick

    /** Im Prüfintervall: Verlauf, Symptome, Ansteckung anderer, Masken-Tragezeit, Fieber. */
    public static void tick(ServerPlayer player, int interval) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null) return;
        for (Map.Entry<String, CompoundTag> e : new ArrayList<>(d.activePathogens.entrySet())) {
            IPathogen p = GenesisRegistries.pathogen(e.getKey());
            if (p == null) continue; // Erreger eines entfernten Addons: Daten behalten, nichts tun
            if (!(p instanceof LaunchPathogen lp)) {
                p.onTick(player, e.getValue().getInt("stage")); // Addon-Erreger verwalten ihren Verlauf selbst
                continue;
            }
            PathogenState s = read(e.getValue());
            int old = s.stage;
            com.victoriamangles.genesis.core.Strain strain = Strains.read(e.getValue());
            PathogenState.Change c = s.advance(lp.def(), Math.max(1, Math.round(interval * strain.speed())));
            if (c == PathogenState.Change.STAGE_UP) {
                if (MinecraftForge.EVENT_BUS.post(new PathogenStageChangeEvent(player, p, old, s.stage))) {
                    s.stage = old;
                    s.timer = 0;
                } else {
                    stageMessage(player, p, s.stage);
                    if (e.getKey().equals(ZombieManager.INFECTED_ID) && s.stage == p.getMaxStage())
                        com.victoriamangles.genesis.compat.Horror.finalStage(player);
                }
            }
            // FINAL_EXPIRED: Corona → Fiebertod über FeverManager; Infiziert → Zombifizierung
            if (c == PathogenState.Change.FINAL_EXPIRED && e.getKey().equals(ZombieManager.INFECTED_ID)
                    && !player.isCreative() && ZombieManager.zombify(player)) continue;
            if (c == PathogenState.Change.FINAL_EXPIRED && p instanceof DataPathogen data && "recover".equals(data.ending())) {
                cure(player, e.getKey());
                player.sendSystemMessage(Component.translatable("message.genesis.data.recovered", p.getDisplayName()));
                continue;
            }
            d.activePathogens.put(e.getKey(), Strains.write(write(s), strain));
            if (s.stage > 0) p.onTick(player, s.stage);
        }
        spreadDroplets(player);
        tickMask(player, interval);
        FeverManager.tick(player, interval);
        HerpesManager.tick(player, interval);
        ZombieManager.tick(player, interval);
        if (player.tickCount % com.victoriamangles.genesis.core.DiseaseRules.CONTAMINATION_SCAN_TICKS < interval) Contamination.scan(player);
        tickViralPlasma(player, d, interval);
    }

    /** Tröpfchen-Erreger (Corona) springen auf Spieler in der Nähe über (4.2). */
    private static void spreadDroplets(ServerPlayer source) {
        GenesisPlayerData d = PlayerDataEvents.get(source);
        if (d == null || d.activePathogens.isEmpty() || source.isSpectator()) return;
        double max = GenesisConfig.CORONA_MAX_DISTANCE.get();
        for (Map.Entry<String, CompoundTag> e : new ArrayList<>(d.activePathogens.entrySet())) {
            IPathogen p = GenesisRegistries.pathogen(e.getKey());
            if (!(p instanceof LaunchPathogen lp) || (p.getTransmissionType() != TransmissionType.DROPLET && !(p instanceof DataPathogen))) continue;
            if (!read(e.getValue()).contagious(lp.def())) continue;
            for (ServerPlayer t : source.serverLevel().getPlayers(pl -> pl != source && !pl.isSpectator() && !pl.isCreative()
                    && pl.distanceToSqr(source) <= max * max)) {
                if (stage(t, e.getKey()) >= 0) continue;
                if (e.getKey().equals(CORONA_ID) && vaccinated(t)) continue;
                float chance = p.getInfectionChance(Math.sqrt(t.distanceToSqr(source)), GeneManager.genes(t))
                        * Strains.read(e.getValue()).contagion();
                if (p.getTransmissionType() == TransmissionType.DROPLET && MaskItem.wearsMask(t)) chance *= 1f - GenesisConfig.MASK_REDUCTION.get().floatValue();
                chance *= BioSeal.factor(t, false);
                if (t.getRandom().nextFloat() < chance) infect(t, p, source);
            }
        }
    }

    /** Hochvirales Plasma 30 Min. am Stück im Inventar → „Infiziert“ (2.3). */
    private static void tickViralPlasma(ServerPlayer player, GenesisPlayerData d, int interval) {
        boolean has = false;
        for (int i = 0; i < player.getInventory().getContainerSize() && !has; i++)
            has = "plasma_viral_high".equals(com.victoriamangles.genesis.lab.SampleData.path(player.getInventory().getItem(i)));
        if (!has) {
            d.viralCarryTicks = 0;
            return;
        }
        d.viralCarryTicks += interval;
        if (d.viralCarryTicks >= com.victoriamangles.genesis.core.DiseaseRules.VIRAL_CARRY_TICKS) {
            d.viralCarryTicks = 0;
            ZombieManager.tryInfect(player, 1f, null);
        }
    }

    /** Maske: 30 Min. Tragezeit als Haltbarkeit, 1 Punkt je Sekunde auf dem Kopf (2.2). */
    private static void tickMask(ServerPlayer player, int interval) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!MaskItem.isMask(head) || player.isCreative()) return;
        int dmg = head.getDamageValue() + Math.max(1, interval / 20);
        if (dmg >= head.getMaxDamage()) {
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8f, 1.2f);
            player.sendSystemMessage(Component.translatable("message.genesis.mask.worn_out"));
        } else head.setDamageValue(dmg);
    }

    // ---------------------------------------------------------------- Hilfen

    private static void stageMessage(ServerPlayer player, IPathogen p, int stage) {
        if (!p.getId().getNamespace().equals(GenesisIds.MODID)) return;
        if (p instanceof DataPathogen) {
            player.sendSystemMessage(Component.translatable("message.genesis.data.stage", p.getDisplayName(), stage, p.getMaxStage()));
            return;
        }
        player.sendSystemMessage(Component.translatable("message.genesis." + p.getId().getPath() + ".stage" + stage));
    }

    private static String full(String id) {
        return id.contains(":") ? id : GenesisIds.MODID + ":" + id;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Erreger-Verwaltung: Infektion, Heilung, Verlauf, Tröpfchen-Ansteckung, Masken-Tragezeit (1.20.1)
 */
