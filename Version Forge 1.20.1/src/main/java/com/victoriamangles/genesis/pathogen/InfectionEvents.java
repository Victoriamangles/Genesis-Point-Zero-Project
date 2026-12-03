package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.DiseaseRules;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Forge-Bus-Listener für Ansteckung im Kampf (1.20.1): Zombie-Biss, Treffer von Zombifizierten,
 * kontaminierte Waffen, Waffen-Kontamination, Herpes-Auslöser Kampf, Zombie-Tode, Tooltip, Abbau-Malus.
 */
public final class InfectionEvents {

    private InfectionEvents() {}

    private static boolean zombieMob(Entity e) {
        return e instanceof Zombie && !(e instanceof ZombifiedPiglin);
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        Entity src = event.getSource().getEntity();
        boolean melee = src != null && src == event.getSource().getDirectEntity();
        if (target instanceof ServerPlayer tp) {
            if (zombieMob(src)) ZombieManager.tryInfect(tp, GenesisConfig.ZOMBIE_BITE_CHANCE.get().floatValue(), src);
            else if (src instanceof ServerPlayer ap && ZombieManager.zombified(ap)) ZombieManager.tryInfect(tp, 1f, ap);
            if (melee && src instanceof LivingEntity le) weaponHit(tp, le);
            if (src != null) HerpesManager.trigger(tp);
        }
        if (melee && src instanceof LivingEntity le && !(target instanceof Player)) {
            DiseaseRules.Contamination c = Contamination.read(le.getMainHandItem());
            IPathogen p = c.active() ? GenesisRegistries.pathogen(c.pathogen) : null;
            if (p != null) MobInfection.infect(target, p, le);
        }
        if (melee && src instanceof ServerPlayer ap) {
            HerpesManager.trigger(ap);
            if (target instanceof Player tpl && ZombieManager.carrier(tpl)) {
                IPathogen p = ZombieManager.infected();
                if (p != null) Contamination.contaminate(ap, ap.getMainHandItem(), p);
            } else if (!(target instanceof Player)) {
                String mp = MobInfection.firstPathogen(target);
                IPathogen p = mp.isEmpty() ? null : GenesisRegistries.pathogen(MobInfection.id(mp));
                if (p != null) Contamination.contaminate(ap, ap.getMainHandItem(), p);
            }
        }
    }

    /** Treffer mit kontaminierter Waffe infiziert (gegen Spieler nur mit allow_pvp_bioweapons). */
    private static void weaponHit(ServerPlayer target, LivingEntity attacker) {
        ItemStack w = attacker.getMainHandItem();
        DiseaseRules.Contamination c = Contamination.read(w);
        if (!c.active() || (attacker instanceof Player && !GenesisConfig.ALLOW_PVP_BIOWEAPONS.get())) return;
        if (c.pathogen.equals(ZombieManager.INFECTED_ID)) {
            ZombieManager.tryInfect(target, 1f, attacker);
            return;
        }
        IPathogen p = GenesisRegistries.pathogen(c.pathogen);
        if (p instanceof LaunchPathogen lp && PathogenManager.stage(target, c.pathogen) < 0 && !target.isCreative()
                && target.getRandom().nextFloat() < lp.geneMultiplier(com.victoriamangles.genesis.gene.GeneManager.genes(target)) * ZombieManager.disinfection(target) * BioSeal.factor(target, false))
            PathogenManager.infect(target, p, attacker);
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide) return;
        if (dead instanceof ServerPlayer sp) ZombieManager.onDeath(sp);
        Entity src = event.getSource().getEntity();
        if (zombieMob(dead) && src instanceof ServerPlayer killer && src == event.getSource().getDirectEntity()
                && killer.getRandom().nextFloat() < DiseaseRules.KILL_ZOMBIE_CONTAMINATION) {
            IPathogen p = ZombieManager.infected();
            if (p != null) Contamination.contaminate(killer, killer.getMainHandItem(), p);
        }
    }

    /** Vanilla-Zombies greifen Zombifizierte nicht an (4.5). */
    @SubscribeEvent
    public static void target(LivingChangeTargetEvent event) {
        if (zombieMob(event.getEntity()) && event.getNewTarget() instanceof ServerPlayer sp && ZombieManager.zombified(sp))
            event.setCanceled(true);
    }

    /** Herpes-Ausbruch: Abbau −20 % (Marker-Effekt, wirkt auf Client und Server). */
    @SubscribeEvent
    public static void breakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getEntity().hasEffect(GenesisMod.HERPES_OUTBREAK.get()))
            event.setNewSpeed(event.getNewSpeed() * DiseaseRules.OUTBREAK_MINING_FACTOR);
    }

    /** BioSeal-Integrität neu berechnen (2.2: nur bei Ausrüstungswechsel, Login, Respawn). */
    @SubscribeEvent
    public static void equipment(net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) BioSeal.recalc(sp);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) BioSeal.recalc(sp);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) BioSeal.recalc(sp);
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        event.getToolTip().addAll(Contamination.tooltip(event.getItemStack()));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Ansteckung im Kampf, Waffen-Kontamination, Zombie-Tode, Tooltip (1.20.1)
 */
