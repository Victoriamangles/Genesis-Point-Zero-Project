package com.victoriamangles.genesis.pathogen;

import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.DiseaseRules;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.gene.GeneManager;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.event.ZombificationEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.MinecraftForge;

/**
 * „Infiziert“ und Zombifizierung (4.1, 4.5): Stufe 5 abgelaufen → zombifiziert für 1 h, dann Tod.
 * Zombifizierte: Stärke + Hunger + Sonnenbrand, 100 % Ansteckung im Kontaktradius, Eisengolems greifen an,
 * Vanilla-Zombies nicht. Anti-Exploit: nach 5 Zombie-Toden 60 Min. Zuschauer-Modus.
 */
public final class ZombieManager {

    private ZombieManager() {}

    public static final String INFECTED_ID = GenesisIds.MODID + ":" + PathogenDefinitions.INFECTED;
    public static final ResourceKey<DamageType> INFECTION = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "infection"));
    public static final ResourceKey<DamageType> ZOMBIFICATION = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "zombification"));

    public static LaunchPathogen infected() {
        return GenesisRegistries.pathogen(INFECTED_ID) instanceof LaunchPathogen lp ? lp : null;
    }

    public static DamageSource source(net.minecraft.world.entity.LivingEntity player, ResourceKey<DamageType> key) {
        return new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    public static boolean zombified(Player player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        return d != null && d.zombifiedEnd > 0;
    }

    /** Händedesinfektion (Seife) halbiert Kontakt-Ansteckungen (Entscheidung 53). */
    public static float disinfection(Player player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        return d != null && d.disinfectionExpiry > player.level().getGameTime() ? 0.5f : 1f;
    }

    /** Ist der Spieler Träger von „Infiziert“ oder zombifiziert (für Waffen-Kontamination beim Schlagen)? */
    public static boolean carrier(Player player) {
        return zombified(player) || PathogenManager.stage(player, INFECTED_ID) >= 0;
    }

    /** Infiziert mit „Infiziert“ (Biss, Waffe, Kontakt). Chance × Gene × Desinfektion. */
    public static boolean tryInfect(ServerPlayer target, float chance, net.minecraft.world.entity.Entity source) {
        LaunchPathogen p = infected();
        if (p == null || target.isCreative() || target.isSpectator() || zombified(target)) return false;
        if (PathogenManager.stage(target, INFECTED_ID) >= 0) return false;
        chance *= p.geneMultiplier(GeneManager.genes(target)) * disinfection(target) * BioSeal.factor(target, false);
        return target.getRandom().nextFloat() < chance && PathogenManager.infect(target, p, source);
    }

    /** Stufe 5 abgelaufen: zombifizieren (ZombificationEvent kann abbrechen). */
    public static boolean zombify(ServerPlayer player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null || d.zombifiedEnd > 0) return false;
        if (MinecraftForge.EVENT_BUS.post(new ZombificationEvent(player))) return false;
        d.activePathogens.remove(INFECTED_ID);
        d.zombifiedEnd = player.level().getGameTime() + DiseaseRules.ZOMBIFIED_TICKS;
        player.sendSystemMessage(Component.translatable("message.genesis.zombified.self"));
        if (GenesisConfig.ZOMBIE_BROADCAST.get() && player.getServer() != null)
            player.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("message.genesis.zombified.broadcast", player.getDisplayName()), false);
        return true;
    }

    public static void tick(ServerPlayer player, int interval) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null) return;
        tickPause(player, d);
        if (d.zombifiedEnd <= 0 || !player.isAlive()) return;
        long now = player.level().getGameTime();
        if (now >= d.zombifiedEnd) {
            if (!player.isCreative()) player.hurt(source(player, ZOMBIFICATION), Float.MAX_VALUE);
            return;
        }
        int dur = interval * 3 + 20;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, 0, true, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, dur, 0, true, false, true));
        if (player.level().isDay() && !player.level().isRaining() && player.level().canSeeSky(player.blockPosition())
                && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) player.setSecondsOnFire(8);
        double r = GenesisConfig.ZOMBIE_CONTACT_RADIUS.get();
        for (ServerPlayer t : player.serverLevel().getPlayers(p -> p != player && p.distanceToSqr(player) <= r * r))
            tryInfect(t, 1f, player);
        if (!player.isCreative() && !player.isSpectator())
            for (Villager v : player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(10))) {
                Vec3 away = DefaultRandomPos.getPosAway(v, 16, 7, player.position());
                if (away != null) v.getNavigation().moveTo(away.x, away.y, away.z, 0.8);
            }
        if (!player.isCreative() && !player.isSpectator())
            for (IronGolem g : player.level().getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(DiseaseRules.GOLEM_RANGE),
                    g -> g.getTarget() == null)) g.setTarget(player);
    }

    /** Tod eines Zombifizierten: Zähler erhöhen, ab dem 6. die Zwangspause setzen (wird nach dem Respawn aktiv). */
    public static void onDeath(ServerPlayer player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null || d.zombifiedEnd <= 0) return;
        d.zombifiedEnd = 0;
        d.zombificationDeathCount++;
        if (DiseaseRules.pauseAfter(d.zombificationDeathCount))
            d.zombificationCooldownEnd = player.level().getGameTime() + DiseaseRules.PAUSE_TICKS;
    }

    /** Zwangspause: Zuschauer-Modus bis Ablauf, danach vorheriger Modus und Zähler auf 0. */
    private static void tickPause(ServerPlayer player, GenesisPlayerData d) {
        if (d.zombificationCooldownEnd <= 0 || !player.isAlive()) return;
        long now = player.level().getGameTime();
        if (now < d.zombificationCooldownEnd) {
            if (player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
                if (d.prevGameMode.isEmpty()) d.prevGameMode = player.gameMode.getGameModeForPlayer().getName();
                player.setGameMode(GameType.SPECTATOR);
                player.sendSystemMessage(Component.translatable("message.genesis.zombified.pause", (d.zombificationCooldownEnd - now + 1199) / 1200));
            }
            return;
        }
        player.setGameMode(GameType.byName(d.prevGameMode, GameType.SURVIVAL));
        d.prevGameMode = "";
        d.zombificationCooldownEnd = 0;
        d.zombificationDeathCount = 0;
        player.sendSystemMessage(Component.translatable("message.genesis.zombified.pause_end"));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Infiziert/Zombifizierung: Ablauf, Kontakt-Ansteckung, Anti-Exploit-Pause (1.20.1)
 */
