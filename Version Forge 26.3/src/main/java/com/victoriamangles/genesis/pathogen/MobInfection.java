package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.core.DiseaseRules;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.core.PathogenState;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IPathogen;
import com.victoriamangles.genesislib.event.PathogenInfectEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;

/**
 * Erreger an Mobs, Tieren und Dorfbewohnern (Entscheidung 66): nur wenn wirklich infiziert, als Persistent Data
 * am Entity (spart Speicher). Ansteckung über Kampfstoffe und kontaminierte Waffen. Verlauf wie beim Spieler;
 * Ende „Infiziert“: Dorfbewohner → Zombie-Dorfbewohner, andere sterben; Ende Corona: Tod; Herpes bleibt latent.
 */
public final class MobInfection {

    private MobInfection() {}

    private static final String ROOT = "genesis_pathogens";

    /** Untote und Golems sind nicht infizierbar. */
    public static boolean infectable(LivingEntity e) {
        return !(e instanceof Player) && e.isAlive() && !e.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD) && !(e instanceof AbstractGolem);
    }

    private static CompoundTag root(LivingEntity e) {
        return e.getPersistentData().getCompoundOrEmpty(ROOT);
    }

    public static boolean has(LivingEntity e, String pathogenId) {
        return e.getPersistentData().contains(ROOT) && root(e).contains(pathogenId);
    }

    /** Erster Erreger (für die Blutprobe) oder leer. */
    public static String firstPathogen(LivingEntity e) {
        if (!e.getPersistentData().contains(ROOT)) return "";
        for (String k : root(e).keySet()) return k.contains(":") ? k.substring(k.indexOf(':') + 1) : k;
        return "";
    }

    public static boolean infect(LivingEntity e, IPathogen p, Entity source) {
        String id = p.getId().toString();
        if (!infectable(e) || has(e, id)) return false;
        if (PathogenInfectEvent.BUS.post(new PathogenInfectEvent(e, p, source))) return false;
        CompoundTag r = root(e);
        r.put(id, PathogenManager.write(PathogenState.infect(p.rollIncubationTicks(e.getRandom()))));
        e.getPersistentData().put(ROOT, r);
        return true;
    }

    /** Alle 20 Ticks aus dem LivingTickEvent (nur für Entities mit Erreger-Daten). */
    public static void tick(LivingEntity e) {
        if (!(e.level() instanceof ServerLevel level) || e.tickCount % 20 != 0 || !e.getPersistentData().contains(ROOT)) return;
        CompoundTag r = root(e);
        long now = e.level().getGameTime();
        for (String id : new ArrayList<>(r.keySet())) {
            IPathogen p = GenesisRegistries.pathogen(id);
            if (!(p instanceof LaunchPathogen lp)) continue;
            PathogenState s = PathogenManager.read(r.getCompoundOrEmpty(id));
            PathogenState.Change c = s.advance(lp.def(), 20);
            r.put(id, PathogenManager.write(s));
            String path = lp.def().path();
            if (path.equals(PathogenDefinitions.INFECTED)) {
                if (c == PathogenState.Change.FINAL_EXPIRED) {
                    turn(level, e);
                    return;
                }
                DiseaseRules.Damage dm = DiseaseRules.infectedDamage(s.stage);
                if (dm != null && DiseaseRules.due(now, dm.period(), 20)) e.hurtServer(level, ZombieManager.source(e, ZombieManager.INFECTION), dm.amount());
            } else if (path.equals(PathogenDefinitions.CORONA)) {
                if (c == PathogenState.Change.FINAL_EXPIRED) {
                    e.hurtServer(level, ZombieManager.source(e, FeverManager.FEVER), Float.MAX_VALUE);
                    return;
                }
                if (s.stage >= 3) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 0, true, false));
            }
        }
        e.getPersistentData().put(ROOT, r);
    }

    /** Ende „Infiziert“: Dorfbewohner werden Zombie-Dorfbewohner, andere Mobs sterben. */
    private static void turn(ServerLevel level, LivingEntity e) {
        e.getPersistentData().remove(ROOT);
        if (e instanceof Villager v && v.convertTo(EntityTypes.ZOMBIE_VILLAGER, ConversionParams.single(v, true, true), z -> {}) != null) return;
        e.hurtServer(level, ZombieManager.source(e, ZombieManager.ZOMBIFICATION), Float.MAX_VALUE);
    }

    public static String id(String path) {
        return GenesisIds.MODID + ":" + path;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Erreger an Mobs, Tieren und Dorfbewohnern (26.3)
 */
