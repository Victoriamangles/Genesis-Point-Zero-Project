package com.victoriamangles.genesis.pathogen;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import com.victoriamangles.genesis.GenesisConfig;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;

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
        return !(e instanceof Player) && e.isAlive() && e.getMobType() != MobType.UNDEAD && !(e instanceof AbstractGolem)
                && !e.getType().is(com.victoriamangles.genesislib.GenesisTags.INFECTION_IMMUNE);
    }

    private static CompoundTag root(LivingEntity e) {
        return e.getPersistentData().getCompound(ROOT);
    }

    public static boolean has(LivingEntity e, String pathogenId) {
        return e.getPersistentData().contains(ROOT) && root(e).contains(pathogenId);
    }

    /** Erster Erreger (für die Blutprobe) oder leer. */
    public static String firstPathogen(LivingEntity e) {
        if (!e.getPersistentData().contains(ROOT)) return "";
        for (String k : root(e).getAllKeys()) return k.contains(":") ? k.substring(k.indexOf(':') + 1) : k;
        return "";
    }

    /** Stufe des ersten Erregers (0 = Inkubation oder gesund). */
    public static int firstStage(LivingEntity e) {
        if (!e.getPersistentData().contains(ROOT)) return 0;
        for (String k : root(e).getAllKeys()) return PathogenManager.read(root(e).getCompound(k)).stage;
        return 0;
    }

    public static boolean infect(LivingEntity e, IPathogen p, Entity source) {
        String id = p.getId().toString();
        if (!infectable(e) || has(e, id)) return false;
        if (MinecraftForge.EVENT_BUS.post(new PathogenInfectEvent(e, p, source))) return false;
        CompoundTag r = root(e);
        r.put(id, PathogenManager.write(PathogenState.infect(p.rollIncubationTicks(e.getRandom()))));
        e.getPersistentData().put(ROOT, r);
        Records.contact(e, source);
        return true;
    }

    /** Alle 20 Ticks aus dem LivingTickEvent (nur für Entities mit Erreger-Daten). */
    public static void tick(LivingEntity e) {
        if (e.level().isClientSide || e.tickCount % 20 != 0 || !e.getPersistentData().contains(ROOT)) return;
        CompoundTag r = root(e);
        long now = e.level().getGameTime();
        for (String id : new ArrayList<>(r.getAllKeys())) {
            IPathogen p = GenesisRegistries.pathogen(id);
            if (!(p instanceof LaunchPathogen lp)) continue;
            PathogenState s = PathogenManager.read(r.getCompound(id));
            PathogenState.Change c = s.advance(lp.def(), 20);
            r.put(id, PathogenManager.write(s));
            String path = lp.def().path();
            if (path.equals(PathogenDefinitions.INFECTED)) {
                if (c == PathogenState.Change.FINAL_EXPIRED) {
                    turn(e);
                    return;
                }
                DiseaseRules.Damage dm = DiseaseRules.infectedDamage(s.stage);
                if (dm != null && DiseaseRules.due(now, dm.period(), 20)) e.hurt(ZombieManager.source(e, ZombieManager.INFECTION), dm.amount());
                if (s.stage >= 1) attack(e);
            } else if (path.equals(PathogenDefinitions.CORONA)) {
                if (c == PathogenState.Change.FINAL_EXPIRED) {
                    e.hurt(ZombieManager.source(e, FeverManager.FEVER), Float.MAX_VALUE);
                    return;
                }
                if (s.stage >= 3) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 0, true, false));
            } else if (lp instanceof DataPathogen data) {
                if (c == PathogenState.Change.FINAL_EXPIRED && "recover".equals(data.ending())) {
                    r.remove(id);
                    Records.recovered(e, id);
                    continue;
                }
                if (c == PathogenState.Change.FINAL_EXPIRED && "lethal".equals(data.ending())) {
                    e.hurt(ZombieManager.source(e, ZombieManager.INFECTION), Float.MAX_VALUE);
                    return;
                }
                if (s.stage >= 1) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 0, true, false));
                    if (e instanceof Villager) cough(e, data);
                }
            }
        }
        e.getPersistentData().put(ROOT, r);
    }

    /** Dorfbewohner stecken einander über die Luft an; Spieler holen sich die Krankheit ebenfalls. */
    private static void cough(LivingEntity sick, DataPathogen disease) {
        if (sick.getPersistentData().getBoolean(IsolationItem.KEY)) return;
        for (LivingEntity other : sick.level().getEntitiesOfClass(LivingEntity.class, sick.getBoundingBox().inflate(4), o -> o != sick)) {
            float chance = disease.getInfectionChance(Math.sqrt(sick.distanceToSqr(other)), java.util.List.of()) * 0.1f;
            if (chance <= 0) continue;
            if (other instanceof ServerPlayer p) {
                if (MaskItem.wearsMask(p)) chance *= 1f - GenesisConfig.MASK_REDUCTION.get().floatValue();
                disease.expose(p, chance, sick);
            } else if (other instanceof Villager && sick.getRandom().nextFloat() < chance) infect(other, disease, sick);
        }
    }

    /** AI extension (4.5): infected mobs hunt and bite healthy beings. Custom NPCs never infect on their own. */
    private static void attack(LivingEntity e) {
        if (!(e instanceof Mob m) || e instanceof Villager || EntityType.getKey(e.getType()).getNamespace().equals("customnpcs")) return;
        LivingEntity t = null;
        for (LivingEntity c : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(8), c -> c != e && healthy(c)))
            if (t == null || c.distanceToSqr(e) < t.distanceToSqr(e)) t = c;
        if (t == null) return;
        m.getNavigation().moveTo(t, 1.2);
        double reach = e.getBbWidth() + t.getBbWidth() + 0.5;
        if (e.distanceToSqr(t) > reach * reach || !t.hurt(e.damageSources().mobAttack(m), 2f)) return;
        if (t instanceof ServerPlayer p) ZombieManager.tryInfect(p, GenesisConfig.ZOMBIE_BITE_CHANCE.get().floatValue(), e);
        else if (e.getRandom().nextFloat() < GenesisConfig.ZOMBIE_BITE_CHANCE.get()) {
            IPathogen p = ZombieManager.infected();
            if (p != null) infect(t, p, e);
        }
    }

    private static boolean healthy(LivingEntity c) {
        if (c instanceof ServerPlayer p) return !p.isCreative() && !p.isSpectator() && !ZombieManager.carrier(p);
        return infectable(c) && !has(c, ZombieManager.INFECTED_ID);
    }

    /** Ende „Infiziert“: Dorfbewohner werden Zombie-Dorfbewohner, andere Mobs sterben. */
    private static void turn(LivingEntity e) {
        e.getPersistentData().remove(ROOT);
        if (e instanceof Villager v && v.convertTo(EntityType.ZOMBIE_VILLAGER, true) != null) return;
        e.hurt(ZombieManager.source(e, ZombieManager.ZOMBIFICATION), Float.MAX_VALUE);
    }

    public static String id(String path) {
        return GenesisIds.MODID + ":" + path;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Erreger an Mobs, Tieren und Dorfbewohnern (1.20.1)
 */
