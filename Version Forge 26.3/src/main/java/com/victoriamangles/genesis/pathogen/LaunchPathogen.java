package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.GenesisMath;
import com.victoriamangles.genesis.core.GeneticsEnums.TransmissionType;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.core.PathogenDefinitions.Def;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IGene;
import com.victoriamangles.genesislib.IPathogen;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Ein Launch-Erreger aus {@link PathogenDefinitions} (26.3).
 * Stufen-Effekte (Symptome, Schaden) folgen in Roadmap-Schritt 5 (Corona) und 8 (Infiziert, Herpes).
 */
public class LaunchPathogen implements IPathogen {

    private final Def def;
    private final Identifier id;
    private final Identifier all = Identifier.fromNamespaceAndPath(GenesisIds.MODID, "all");

    public LaunchPathogen(Def def) {
        this.def = def;
        this.id = Identifier.fromNamespaceAndPath(GenesisIds.MODID, def.path());
    }

    public Def def() { return def; }

    @Override public Identifier getId() { return id; }
    @Override public int getMaxStage() { return def.maxStage(); }
    @Override public TransmissionType getTransmissionType() { return def.transmission(); }
    @Override public boolean isContagiousDuringIncubation() { return def.contagiousInIncubation(); }

    /**
     * Corona nach Abstandsstufen aus der Config, alle anderen Erreger als Kontakt (100 % im Kontaktradius).
     * Masken-Reduktion rechnet der Aufrufer ein, weil sie vom getragenen Item abhängt.
     */
    @Override
    public float getInfectionChance(double distance, List<IGene> genes) {
        float base;
        if (def.path().equals(PathogenDefinitions.CORONA)) {
            base = GenesisMath.coronaChance(distance, GenesisConfig.CORONA_CLOSE.get().floatValue(),
                    GenesisConfig.CORONA_MEDIUM.get().floatValue(), GenesisConfig.CORONA_FAR.get().floatValue(), 0f, 0f);
        } else {
            base = distance <= GenesisConfig.ZOMBIE_CONTACT_RADIUS.get() ? 1f : 0f;
        }
        return base * geneMultiplier(genes);
    }

    /** Produkt aller Gen-Multiplikatoren für diesen Erreger, höchstens −95 % (4.2). */
    public float geneMultiplier(List<IGene> genes) {
        float m = 1f;
        for (IGene g : genes) {
            Float own = g.getPathogenInteractions().get(id);
            if (own != null) m *= own;
            Float a = g.getPathogenInteractions().get(all);
            if (a != null) m *= a;
        }
        return Math.max(0.05f, m);
    }

    /**
     * Symptome im Prüfintervall. Corona (4.2/4.3): ab Stufe 2 Husten, ab 3 Atemnot (Langsamkeit) und Müdigkeit
     * (Abbaulähmung), ab 4 zusätzlich Schwäche und Hunger. Das Medi Kit unterdrückt alles für 5 Min.
     * Infiziert: Schaden je Stufe (4.1). Herpes-Symptome im HerpesManager.
     */
    @Override
    public void onTick(LivingEntity entity, int stage) {
        if (def.path().equals(PathogenDefinitions.INFECTED) && entity instanceof ServerPlayer ip) {
            // 4.1: Schaden je Stufe (Medi Kit unterdrückt nur Symptome, nicht den Schaden)
            com.victoriamangles.genesis.core.DiseaseRules.Damage dm = com.victoriamangles.genesis.core.DiseaseRules.infectedDamage(stage);
            if (dm != null && !ip.isCreative() && com.victoriamangles.genesis.core.DiseaseRules.due(ip.level().getGameTime(), dm.period(),
                    GenesisConfig.INFECTION_CHECK_INTERVAL.get()))
                ip.hurtServer(ip.level(), ZombieManager.source(ip, ZombieManager.INFECTION), dm.amount() * (com.victoriamangles.genesis.gene.GeneManager.has(ip, "gene_regeneration") ? 0.5f : 1f));
            return;
        }
        if (!def.path().equals(PathogenDefinitions.CORONA) || !(entity instanceof ServerPlayer p)) return;
        GenesisPlayerData d = PlayerDataEvents.get(p);
        if (d != null && d.symptomsSuppressedExpiry > p.level().getGameTime()) return;
        if (stage >= 2 && p.getRandom().nextFloat() < (stage >= 3 ? 0.10f : 0.05f))
            p.level().playSound(null, p.blockPosition(), GenesisMod.CORONA_COUGH.get(), SoundSource.PLAYERS, 1f, 0.9f + p.getRandom().nextFloat() * 0.2f);
        int dur = GenesisConfig.INFECTION_CHECK_INTERVAL.get() * 3 + 20;
        if (stage >= 3) {
            symptom(p, MobEffects.SLOWNESS, dur);
            symptom(p, MobEffects.MINING_FATIGUE, dur);
        }
        if (stage >= 4) {
            symptom(p, MobEffects.WEAKNESS, dur);
            symptom(p, MobEffects.HUNGER, dur);
        }
    }

    private static void symptom(ServerPlayer p, Holder<MobEffect> effect, int duration) {
        p.addEffect(new MobEffectInstance(effect, duration, 0, true, false, true));
    }

    /**
     * Heilmittel aus 4.1/4.2: normales Mittel auf Stufe 1 bis max−1, Spezial-Heilmittel nur auf der letzten Stufe.
     * Die 30-%-Chance des Spezial-Heilmittels würfelt der Aufrufer ({@link Def#finalCureChance()}).
     */
    @Override
    public boolean canHeal(LivingEntity entity, int stage, ItemStack stack) {
        String path = itemPath(stack);
        if (path == null) return false;
        if (stage >= def.maxStage()) return path.equals(def.finalCureItem());
        return path.equals(def.healItem());
    }

    @Override
    public int rollIncubationTicks(RandomSource random) {
        if (def.incubationMax() <= def.incubationMin()) return def.incubationMin();
        return def.incubationMin() + random.nextInt(def.incubationMax() - def.incubationMin() + 1);
    }

    private static String itemPath(ItemStack stack) {
        if (stack.isEmpty()) return null;
        Identifier key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.getNamespace().equals(GenesisIds.MODID) ? key.getPath() : null;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Umsetzung der Launch-Erreger Corona, Infiziert, Herpes (26.3)
 */
