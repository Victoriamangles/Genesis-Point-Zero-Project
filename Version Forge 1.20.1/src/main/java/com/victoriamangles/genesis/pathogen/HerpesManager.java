package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.DiseaseRules;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.gene.GeneManager;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.event.HerpesOutbreakEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;

/**
 * Herpes (4.4): lebenslang latent. Ausbruch per Tagesprüfung (15 %) oder Zusatz-Auslöser (Kampf, Hunger &lt; 3,
 * Fieber &gt; 39 °C). Während des Ausbruchs Betäubung + Kratzen, Abbau −20 %, Speed-Gen aus. Silent Spread 5 %/s.
 */
public final class HerpesManager {

    private HerpesManager() {}

    public static final String ID = GenesisIds.MODID + ":" + PathogenDefinitions.HERPES;

    private static LaunchPathogen herpes() {
        return GenesisRegistries.pathogen(ID) instanceof LaunchPathogen lp ? lp : null;
    }

    public static boolean outbreak(Player player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        return d != null && d.herpesOutbreakStage > 0;
    }

    public static void tick(ServerPlayer player, int interval) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null || !d.herpesPresent) return;
        long now = player.level().getGameTime();
        if (d.herpesOutbreakStage > 0 && now >= d.herpesOutbreakEnd) {
            d.herpesOutbreakStage = 0;
            player.sendSystemMessage(Component.translatable("message.genesis.herpes.outbreak_end"));
        }
        long day = now / DiseaseRules.DAY;
        if (day != d.herpesLastDay) {
            d.herpesLastDay = day;
            roll(player, d);
        }
        if (d.herpesOutbreakStage == 0 && (player.getFoodData().getFoodLevel() < DiseaseRules.HUNGER_TRIGGER
                || d.bodyTemperature > DiseaseRules.FEVER_TRIGGER)) trigger(player);
        if (d.herpesOutbreakStage > 0 && d.symptomsSuppressedExpiry <= now
                && DiseaseRules.due(now, DiseaseRules.stunPeriod(d.herpesOutbreakStage), interval)) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DiseaseRules.STUN_TICKS, 4, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DiseaseRules.STUN_TICKS, 1, true, false, true));
            player.level().playSound(null, player.blockPosition(), GenesisMod.HERPES_SCRATCH.get(), SoundSource.PLAYERS, 0.8f, 1f);
        }
        if (d.herpesOutbreakStage > 0)
            player.addEffect(new MobEffectInstance(GenesisMod.HERPES_OUTBREAK.get(), interval + 40, 0, true, false, true));
        spread(player, interval);
    }

    /** Zusatz-Auslöser (Kampf, Hunger, Fieber): würfelt höchstens alle 10 Min. */
    public static void trigger(ServerPlayer player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null || !d.herpesPresent || d.herpesOutbreakStage > 0) return;
        long now = player.level().getGameTime();
        if (now < d.herpesTriggerNext) return;
        d.herpesTriggerNext = now + DiseaseRules.TRIGGER_COOLDOWN;
        roll(player, d);
    }

    private static void roll(ServerPlayer player, GenesisPlayerData d) {
        if (d.herpesOutbreakStage > 0) return;
        LaunchPathogen h = herpes();
        float chance = DiseaseRules.OUTBREAK_DAILY_CHANCE * (h == null ? 1f : h.geneMultiplier(GeneManager.genes(player)));
        if (player.getRandom().nextFloat() >= chance) return;
        int stage = DiseaseRules.outbreakStage(d.herpesOutbreaks + 1);
        if (MinecraftForge.EVENT_BUS.post(new HerpesOutbreakEvent(player, stage))) return;
        d.herpesOutbreaks++;
        d.herpesOutbreakStage = stage;
        d.herpesOutbreakEnd = player.level().getGameTime() + DiseaseRules.OUTBREAK_TICKS;
        player.sendSystemMessage(Component.translatable("message.genesis.herpes.outbreak" + stage));
    }

    /** Silent Spread: 5 %/s bei Nahkontakt, auch ohne Ausbruch; Desinfektion halbiert. */
    private static void spread(ServerPlayer source, int interval) {
        LaunchPathogen h = herpes();
        if (h == null || source.isSpectator()) return;
        double r = GenesisConfig.ZOMBIE_CONTACT_RADIUS.get();
        float base = DiseaseRules.perCheck(DiseaseRules.SILENT_SPREAD_PER_SECOND, interval);
        for (ServerPlayer t : source.serverLevel().getPlayers(p -> p != source && !p.isSpectator() && !p.isCreative()
                && p.distanceToSqr(source) <= r * r)) {
            GenesisPlayerData td = PlayerDataEvents.get(t);
            if (td == null || td.herpesPresent) continue;
            float chance = base * h.geneMultiplier(GeneManager.genes(t)) * ZombieManager.disinfection(t) * BioSeal.factor(t, false);
            if (t.getRandom().nextFloat() < chance) PathogenManager.infect(t, h, source);
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Herpes: Ausbrüche, Symptome, Silent Spread (1.20.1)
 */
