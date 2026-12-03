package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.BioagentRules;
import com.victoriamangles.genesis.core.PathogenDefinitions;
import com.victoriamangles.genesis.gene.GeneManager;
import com.victoriamangles.genesis.lab.SampleData;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Biologische Kampfstoffe (2.5, 3.9) mit Vanilla-Entities: Pfeil (Arrow), Granate (Schneeball-Geschoss mit eigenem
 * Item-Bild), Wolke (AreaEffectCloud ohne Trank). Der Erreger steht als Markierung in den Persistent Data.
 * Spieler werden nur mit allow_pvp_bioweapons infiziert; BioSeal schützt mit Superviren-Restrisiko.
 */
public final class Bioagents {

    private Bioagents() {}

    private static final Random RANDOM = new Random();
    private static final String RPG = "genesis_rpg";
    /** Aktive Wolken (beim Laden über EntityJoinLevelEvent wieder eingetragen). */
    private static final Set<AreaEffectCloud> CLOUDS = Collections.newSetFromMap(new WeakHashMap<>());

    public static String pathogen(Entity e) {
        return e.getPersistentData().getStringOr(BioagentRules.TAG, "");
    }

    public static void mark(Entity e, String pathogen) {
        e.getPersistentData().putString(BioagentRules.TAG, pathogen);
    }

    // ---------------------------------------------------------------- Items

    /** Kampfstoff-Pfeil: Vanilla-Bogen/-Armbrust (Tag minecraft:arrows); nicht wieder aufhebbar. */
    public static class ArrowAgent extends ArrowItem {
        public ArrowAgent(Properties props) { super(props); }

        @Override
        public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter, ItemStack weapon) {
            Arrow a = new Arrow(level, shooter, stack.copyWithCount(1), weapon);
            a.pickup = AbstractArrow.Pickup.DISALLOWED;
            BioagentRules.Bioagent b = BioagentRules.parse(SampleData.path(stack));
            if (b != null) mark(a, b.pathogen());
            return a;
        }

        @Override
        public boolean isInfinite(ItemStack stack, ItemStack bow, LivingEntity player) {
            return false;
        }
    }

    /** Kampfstoff-Granate: werfen wie ein Schneeball, Aufprall = Wolke. */
    public static class GrenadeAgent extends Item {
        public GrenadeAgent(Properties props) { super(props); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5f, 0.4f);
            if (!level.isClientSide()) {
                BioagentRules.Bioagent b = BioagentRules.parse(SampleData.path(stack));
                Snowball s = new Snowball(level, player, stack.copyWithCount(1));
                s.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 1.5f, 1f);
                if (b != null) mark(s, b.pathogen());
                level.addFreshEntity(s);
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResult.SUCCESS;
        }
    }

    /** Launcher for RPG ammo: fast, flat shot with a larger cloud. */
    public static class Launcher extends Item {
        public Launcher(Properties props) { super(props); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack gun = player.getItemInHand(hand);
            ItemStack ammo = ItemStack.EMPTY;
            for (int i = 0; i < player.getInventory().getContainerSize() && ammo.isEmpty(); i++) {
                String path = SampleData.path(player.getInventory().getItem(i));
                if (path != null && path.startsWith("bioagent_rpg_")) ammo = player.getInventory().getItem(i);
            }
            if (ammo.isEmpty()) return InteractionResult.FAIL;
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1f, 0.7f);
            if (!level.isClientSide()) {
                BioagentRules.Bioagent b = BioagentRules.parse(SampleData.path(ammo));
                Snowball s = new Snowball(level, player, ammo.copyWithCount(1));
                s.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 3.5f, 0.2f);
                if (b != null) mark(s, b.pathogen());
                s.getPersistentData().putBoolean(RPG, true);
                level.addFreshEntity(s);
                gun.hurtAndBreak(1, player, hand);
            }
            if (!player.getAbilities().instabuild) ammo.shrink(1);
            player.getCooldowns().addCooldown(gun, 60);
            return InteractionResult.SUCCESS;
        }
    }

    // ---------------------------------------------------------------- Wolke

    public static void spawnCloud(Level level, Vec3 pos, String pathogen, Entity owner) {
        spawnCloud(level, pos, pathogen, owner, 1f);
    }

    public static void spawnCloud(Level level, Vec3 pos, String pathogen, Entity owner, float scale) {
        AreaEffectCloud c = new AreaEffectCloud(level, pos.x, pos.y, pos.z);
        c.setRadius(GenesisConfig.BIOAGENT_CLOUD_RADIUS.get().floatValue() * scale);
        c.setDuration(BioagentRules.cloudTicks(RANDOM));
        c.setWaitTime(0);
        c.setRadiusPerTick(0f);
        c.setCustomParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | BioagentRules.color(pathogen)));
        if (owner instanceof LivingEntity le) c.setOwner(le);
        mark(c, pathogen);
        level.addFreshEntity(c);
    }

    /** Ansteckung durch einen Kampfstoff (Superviren-Regel des BioSeal-Anzugs). */
    public static void infect(LivingEntity target, String pathogen, Entity source, float chance) {
        IPathogen p = GenesisRegistries.pathogen(MobInfection.id(pathogen));
        if (!(p instanceof LaunchPathogen lp)) return;
        if (target instanceof ServerPlayer sp) {
            if (!GenesisConfig.ALLOW_PVP_BIOWEAPONS.get() || sp.isCreative() || sp.isSpectator()) return;
            if (pathogen.equals(PathogenDefinitions.INFECTED) && ZombieManager.zombified(sp)) return;
            if (PathogenManager.stage(sp, p.getId().toString()) >= 0) return;
            if (pathogen.equals(PathogenDefinitions.CORONA) && PathogenManager.vaccinated(sp)) return;
            chance *= lp.geneMultiplier(GeneManager.genes(sp)) * BioSeal.factor(sp, true);
            if (pathogen.equals(PathogenDefinitions.CORONA) && MaskItem.wearsMask(sp)) chance *= 1f - GenesisConfig.MASK_REDUCTION.get().floatValue();
            if (sp.getRandom().nextFloat() < chance) PathogenManager.infect(sp, p, source);
        } else if (target.getRandom().nextFloat() < chance) {
            MobInfection.infect(target, p, source);
        }
    }

    // ---------------------------------------------------------------- Events

    static void impact(ProjectileImpactEvent event) {
        Projectile pr = event.getProjectile();
        if (pr.level().isClientSide()) return;
        String pathogen = pathogen(pr);
        if (pathogen.isEmpty()) return;
        HitResult hit = event.getRayTraceResult();
        pr.getPersistentData().remove(BioagentRules.TAG); // nur einmal auslösen
        if (pr instanceof AbstractArrow) {
            if (hit instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity le && le != pr.getOwner())
                infect(le, pathogen, pr.getOwner(), 1f);
            else if (hit instanceof BlockHitResult && BioagentRules.arrowCloudOnBlock(pathogen))
                spawnCloud(pr.level(), hit.getLocation(), pathogen, pr.getOwner());
        } else {
            spawnCloud(pr.level(), hit.getLocation(), pathogen, pr.getOwner(), pr.getPersistentData().getBooleanOr(RPG, false) ? 2.5f : 1f);
        }
    }

    static void join(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof AreaEffectCloud c && !pathogen(c).isEmpty()) CLOUDS.add(c);
    }

    /** Jede Sekunde: 30 % Ansteckung für jedes Lebewesen in der Wolken-Kugel (3.9). */
    static void levelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel level) || level.getGameTime() % 20 != 0) return;
        for (AreaEffectCloud c : new ArrayList<>(CLOUDS)) {
            if (c.isRemoved()) {
                CLOUDS.remove(c);
                continue;
            }
            if (c.level() != level) continue;
            float r = c.getRadius();
            String pathogen = pathogen(c);
            AABB box = new AABB(c.getX() - r, c.getY() - r, c.getZ() - r, c.getX() + r, c.getY() + r, c.getZ() + r);
            for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.distanceToSqr(c.position()) <= r * r))
                infect(le, pathogen, c.getOwner(), BioagentRules.CLOUD_CHANCE_PER_SECOND);
        }
    }

    /** Listener auf den 26.3-Bussen anmelden. */
    public static void register() {
        ProjectileImpactEvent.BUS.addListener(Bioagents::impact);
        EntityJoinLevelEvent.BUS.addListener((java.util.function.Predicate<EntityJoinLevelEvent>) e -> { join(e); return false; });
        TickEvent.LevelTickEvent.Post.BUS.addListener(Bioagents::levelTick);
        LivingEvent.LivingTickEvent.BUS.addListener((java.util.function.Predicate<LivingEvent.LivingTickEvent>) e -> { MobInfection.tick(e.getEntity()); return false; });
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Biologische Kampfstoffe: Pfeil, Granate, Wolke, Ansteckung (26.3)
 */
