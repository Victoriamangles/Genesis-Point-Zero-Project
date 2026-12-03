package com.victoriamangles.genesis.gene;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import com.victoriamangles.genesis.pathogen.MobInfection;
import com.victoriamangles.genesis.core.GeneDefinitions;
import com.victoriamangles.genesis.core.GeneDefinitions.Def;
import com.victoriamangles.genesis.core.GeneticsEnums.GeneCategory;
import com.victoriamangles.genesis.core.GeneticsEnums.GeneRarity;
import com.victoriamangles.genesis.core.GeneticsEnums.RemoveReason;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IGene;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ein Launch-Gen aus {@link GeneDefinitions} (26.3).
 * Dauer-Effekte werden im Prüfintervall erneuert und fallen bei bestimmten Krankheiten aus (5.2).
 */
public class LaunchGene implements IGene {

    /** Effektdauer: lang genug, dass nichts flackert (Nachtsicht blinkt unter 10 s). */
    private static final int EFFECT_TICKS = 300;

    private static final int DETECT_RANGE = 15;

    private final Def def;
    private final Identifier id;
    private final Map<Identifier, Float> interactions = new LinkedHashMap<>();

    public LaunchGene(Def def) {
        this.def = def;
        this.id = Identifier.fromNamespaceAndPath(GenesisIds.MODID, def.path());
        def.interactions().forEach((path, m) -> interactions.put(path.equals(GeneDefinitions.ALL_PATHOGENS)
                ? Identifier.fromNamespaceAndPath(GenesisIds.MODID, "all")
                : Identifier.fromNamespaceAndPath(GenesisIds.MODID, path), m));
    }

    public Def def() { return def; }

    @Override public Identifier getId() { return id; }
    @Override public GeneCategory getCategory() { return def.category(); }
    @Override public GeneRarity getRarity() { return def.rarity(); }
    @Override public String getSourceKey() { return def.vanillaSource(); }
    @Override public Map<Identifier, Float> getPathogenInteractions() { return interactions; }

    @Override
    public void onApply(ServerPlayer player) {
        if (def.path().equals("gene_dna_cleanse_herpes")) {
            GenesisPlayerData d = PlayerDataEvents.get(player);
            if (d != null) {
                d.herpesPresent = false;
                d.herpesOutbreakStage = 0;
                d.activePathogens.remove(GenesisIds.MODID + ":" + PathogenDefinitions.HERPES);
            }
        }
        onTick(player);
    }

    @Override
    public void onRemove(ServerPlayer player, RemoveReason reason) {
        Holder<MobEffect> e = effect();
        if (e != null) player.removeEffect(e);
    }

    @Override
    public void onTick(ServerPlayer player) {
        if (def.path().equals("gene_pathogen_detect")) {
            if (player.tickCount % 40 < intervalGuess()) detect(player);
            return;
        }
        if (def.effect() == GeneDefinitions.EffectKind.REGENERATION) {
            if (player.tickCount % GeneDefinitions.REGEN_INTERVAL_TICKS < intervalGuess() && player.getHealth() < player.getMaxHealth())
                player.heal(GeneDefinitions.REGEN_AMOUNT);
            return;
        }
        Holder<MobEffect> e = effect();
        if (e == null) return;
        if (suppressed(player)) {
            player.removeEffect(e);
            return;
        }
        MobEffectInstance cur = player.getEffect(e);
        if (cur == null || cur.getDuration() < EFFECT_TICKS / 2)
            player.addEffect(new MobEffectInstance(e, EFFECT_TICKS, 0, true, false, true));
    }

    /** Infected beings within 15 blocks glimmer, visible only to the gene carrier. */
    private static void detect(ServerPlayer player) {
        for (LivingEntity t : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(DETECT_RANGE),
                t -> t != player && t.distanceToSqr(player) <= DETECT_RANGE * DETECT_RANGE && infected(t)))
            player.level().sendParticles(player, ParticleTypes.GLOW, true, true, t.getX(), t.getY() + t.getBbHeight() * 0.7, t.getZ(),
                    8, 0.3, 0.4, 0.3, 0);
    }

    private static boolean infected(LivingEntity t) {
        if (!(t instanceof ServerPlayer p)) return !MobInfection.firstPathogen(t).isEmpty();
        GenesisPlayerData d = PlayerDataEvents.get(p);
        return d != null && (!d.activePathogens.isEmpty() || d.herpesPresent || d.zombifiedEnd > 0);
    }

    /** Gen-Effekt fällt durch Krankheit aus (Wechselwirkungs-Matrix 5.3). */
    private boolean suppressed(ServerPlayer player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null) return false;
        return switch (def.effect()) {
            case SPEED -> d.herpesOutbreakStage > 0;
            case JUMP_BOOST -> stage(d, PathogenDefinitions.CORONA) >= GeneDefinitions.JUMP_OFF_CORONA_STAGE;
            case STRENGTH -> stage(d, PathogenDefinitions.INFECTED) >= GeneDefinitions.STRENGTH_OFF_INFECTED_STAGE;
            default -> false;
        };
    }

    private static int stage(GenesisPlayerData d, String pathogenPath) {
        CompoundTag t = d.activePathogens.get(GenesisIds.MODID + ":" + pathogenPath);
        return t == null ? 0 : t.getIntOr("stage", 0);
    }

    /** Tick-Fenster passend zum Prüfintervall, damit Regeneration genau einmal je 10 s greift. */
    private static int intervalGuess() {
        return com.victoriamangles.genesis.GenesisConfig.INFECTION_CHECK_INTERVAL.get();
    }

    private Holder<MobEffect> effect() {
        return switch (def.effect()) {
            case NIGHT_VISION -> MobEffects.NIGHT_VISION;
            case SPEED -> MobEffects.SPEED;
            case WATER_BREATHING -> MobEffects.WATER_BREATHING;
            case JUMP_BOOST -> MobEffects.JUMP_BOOST;
            case HASTE -> MobEffects.HASTE;
            case STRENGTH -> MobEffects.STRENGTH;
            default -> null;
        };
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Umsetzung der 16 Launch-Gene mit Dauer-Effekten und Krankheits-Wechselwirkung (26.3)
 */
