package com.victoriamangles.genesisbio;

import com.victoriamangles.genesis.core.BioagentRules;
import com.victoriamangles.genesis.pathogen.Bioagents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Krater und verseuchte Zonen, mit der Welt gespeichert. Der Krater ist eine Kugel und wird über mehrere Ticks
 * Schicht für Schicht abgetragen, damit der Server nicht stockt. Die Zone ist ebenfalls eine Kugel.
 */
public class Strikes extends SavedData {

    private static final int BLOCKS_PER_TICK = 12000;
    /** Ab diesem Radius: flache Mulde statt Kugel, sonst wären es Milliarden Blöcke. */
    private static final int BOWL = 64;
    private static final int MIN_ZONE_TICKS = 20 * 60;
    /** Härtere Blöcke (Obsidian, Grundgestein ...) halten stand. */
    private static final float RESIST_LIMIT = 600f;

    private static final class Crater {
        BlockPos centre;
        int radius, layer;
    }

    private static final class Zone {
        Vec3 centre;
        double radius;
        String pathogen;
        UUID owner;
        int ticks;
    }

    private final List<Crater> craters = new ArrayList<>();
    private final List<Zone> zones = new ArrayList<>();
    private long lastEffects, lastBlast;
    private BlockPos blastAt;
    private int blastRadius;
    /** Angekündigte Atompilze (Zielpunkt und Verfallszeit) und die laufenden Animationen. */
    private final List<int[]> expected = new ArrayList<>();
    private final List<Mushroom> mushrooms = new ArrayList<>();

    /** Der erste Einschlag an diesem Punkt zündet den Pilz. */
    public void expectMushroom(int x, int z) {
        expected.removeIf(e -> e[0] == x && e[1] == z);
        expected.add(new int[] {x, z, 20 * 180});
        setDirty();
    }

    public static Strikes get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Strikes::load, Strikes::new, "gpz_bioweapons_strikes");
    }

    /** Härtester Deckel, auch für Salven: größer als die volle Einzelladung wird nichts. */
    private static int maxRadius() {
        return (int) Math.min(BioweaponsConfig.MAX_BLAST.get(), Math.round(Salvo.baseRadius() * Yield.radiusFactor(Yield.MAX)));
    }

    public static void impact(ServerLevel level, Vec3 pos, String pathogen, @Nullable UUID owner, @Nullable Entity rocket, float power) {
        double strength = BioweaponsConfig.STRENGTH.get();
        int radius = (int) Math.min(maxRadius(), Math.round(Salvo.baseRadius() * power));
        Strikes data = get(level);

        BlockPos hit = BlockPos.containing(pos);
        if (data.expected.removeIf(e -> Math.abs(e[0] - hit.getX()) <= 4 && Math.abs(e[1] - hit.getZ()) <= 4)) {
            if (data.mushrooms.size() < 3) data.mushrooms.add(new Mushroom(pos, Math.max(1.5, Math.min(2.7, radius / 45.0))));
        }
        // dicht beieinander liegende Einschläge einer Salve: ein Krater und eine Zone je Erreger genügen
        double near = Math.max(9, radius * radius * 0.16);
        if (BioweaponsConfig.DESTROY_BLOCKS.get()
                && data.craters.stream().noneMatch(o -> o.radius >= radius && o.centre.distSqr(hit) <= near)) {
            Crater c = new Crater();
            c.centre = BlockPos.containing(pos);
            c.radius = radius;
            c.layer = radius > BOWL ? 0 : radius;
            data.craters.add(c);
        }

        Zone zone = new Zone();
        zone.centre = pos;
        zone.radius = radius * 1.25;
        zone.pathogen = pathogen;
        zone.owner = owner;
        zone.ticks = Math.max(MIN_ZONE_TICKS, BioagentRules.cloudTicks(new java.util.Random()));
        if (data.zones.stream().noneMatch(o -> o.pathogen.equals(pathogen) && o.ticks > zone.ticks - 100
                && o.radius >= zone.radius && o.centre.distanceToSqr(pos) <= near)) {
            data.zones.add(zone);
        }
        data.setDirty();

        // eine Salve auf dieselbe Stelle ist eine Explosion: Schaden und Druckwelle nur einmal
        long now = level.getGameTime();
        if (data.blastAt == null || now - data.lastBlast > 40 || radius > data.blastRadius || data.blastAt.distSqr(hit) > near) {
            data.blastAt = hit;
            data.blastRadius = radius;
            data.lastBlast = now;
            // Monsterladungen schleudern zehnmal so weit, wie sie Schaden anrichten
            hurt(level, pos, radius * 1.5, radius * (radius > BOWL ? 15.0 : 1.5), (float) (strength * 14 * power), rocket);
        } else {
            data.lastBlast = now; // Nachzügler derselben Salve verlängern das Fenster
        }
        // viele Einschläge kurz nacheinander: Effekte nur für die ersten
        if (level.getGameTime() - data.lastEffects >= 3) {
            data.lastEffects = level.getGameTime();
            effects(level, pos, radius);
        }
    }

    private static void hurt(ServerLevel level, Vec3 pos, double reach, double push, float damage, @Nullable Entity rocket) {
        // große Reichweiten: alle geladenen Wesen durchgehen statt einen riesigen Kasten abzusuchen
        List<Entity> found = new ArrayList<>();
        if (push > 256) level.getAllEntities().forEach(found::add);
        else found.addAll(level.getEntities(rocket, new AABB(pos, pos).inflate(push), e -> true));
        for (Entity e : found) {
            if (e == rocket || e.isSpectator() || e instanceof BioRocket) continue;
            Vec3 away = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(pos);
            double distance = away.length();
            if (distance >= push) continue;
            if (distance < reach) e.hurt(level.damageSources().explosion(rocket, null), (float) (damage * (1 - distance / reach)));
            double near = 1 - distance / push;
            double force = push > 256 ? 1.5 + near * 6 : near * 2.5;
            Vec3 flat = new Vec3(away.x, 0, away.z).normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(flat.scale(force)).add(0, Math.min(3, 0.3 + force * 0.35), 0));
            e.hurtMarked = true;
        }
    }

    private static void effects(ServerLevel level, Vec3 pos, int radius) {
        burst(level, ParticleTypes.FLASH, pos, 12, radius * 0.3, 0);
        burst(level, ParticleTypes.EXPLOSION_EMITTER, pos, 24, radius * 0.45, 0);
        burst(level, ParticleTypes.FLAME, pos, 900, radius * 0.35, 0.35);
        burst(level, ParticleTypes.LAVA, pos, 150, radius * 0.3, 0);
        burst(level, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, pos.add(0, radius * 0.3, 0), 350, radius * 0.4, 0.06);
        RocketSounds.play(level, pos, RocketSounds.BLAST, 12f, 14);
    }

    /** Partikel auch für weit entfernte Spieler. */
    private static void burst(ServerLevel level, ParticleOptions type, Vec3 pos, int count, double spread, double speed) {
        for (ServerPlayer p : level.players()) {
            level.sendParticles(p, type, true, pos.x, pos.y, pos.z, count, spread, spread, spread, speed);
        }
    }

    private void tickCraters(ServerLevel level) {
        int budget = BLOCKS_PER_TICK;
        // höchstens so viel Zeit je Tick, damit auch Monsterkrater spielbar bleiben
        long deadline = System.nanoTime() + 30_000_000L;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        while (budget > 0 && System.nanoTime() < deadline && !craters.isEmpty()) {
            Crater c = craters.get(0);
            if (c.radius > BOWL) {
                budget = tickBowl(level, c, budget * 4, deadline);
                setDirty();
                continue;
            }
            int r = c.radius, y = c.layer;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    // leicht ausgefranster Rand
                    if (d > r - level.random.nextFloat() * 1.8f) continue;
                    at.setWithOffset(c.centre, x, y, z);
                    budget--;
                    if (level.isOutsideBuildHeight(at)) continue;
                    BlockState state = level.getBlockState(at);
                    if (state.isAir() || state.getDestroySpeed(level, at) < 0 || state.getBlock().getExplosionResistance() >= RESIST_LIMIT
                            && state.getFluidState().isEmpty()) continue;
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
            if (--c.layer < -r) craters.remove(0);
            setDirty();
        }
    }

    /** Spaltenweise von innen nach außen (Spirale): nur vorhandene Blöcke kosten Zeit. */
    private int tickBowl(ServerLevel level, Crater c, int budget, long deadline) {
        int r = c.radius, side = 2 * r + 1;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        while (budget > 0 && c.layer < side * side && System.nanoTime() < deadline) {
            int n = c.layer++;
            int k = (int) Math.ceil((Math.sqrt(n + 1.0) - 1) / 2), t = 2 * k, m = (t + 1) * (t + 1) - 1;
            int x, z;
            if (k == 0) {
                x = 0;
                z = 0;
            } else if (n >= m - t) {
                x = k - (m - n);
                z = -k;
            } else if (n >= m - 2 * t) {
                x = -k;
                z = -k + (m - t - n);
            } else if (n >= m - 3 * t) {
                x = -k + (m - 2 * t - n);
                z = k;
            } else {
                x = k;
                z = k - (m - 3 * t - n);
            }
            double d = Math.sqrt((double) x * x + (double) z * z) + level.random.nextDouble() * 4;
            budget -= 1;
            if (d >= r) continue;
            int wx = c.centre.getX() + x, wz = c.centre.getZ() + z;
            if (!level.hasChunk(wx >> 4, wz >> 4)) budget -= 1500;
            double round = Math.sqrt(1 - d * d / ((double) r * r));
            int bottom = Math.max(level.getMinBuildHeight() + 5, c.centre.getY() - (int) (Math.min(r * 0.3, 56) * round));
            int top = Math.min(level.getChunk(wx >> 4, wz >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, wx & 15, wz & 15),
                    c.centre.getY() + (int) (r * 0.45 * round));
            for (int y = top; y > bottom; y--) {
                at.set(wx, y, wz);
                BlockState state = level.getBlockState(at);
                if (state.isAir() || state.getDestroySpeed(level, at) < 0
                        || state.getBlock().getExplosionResistance() >= RESIST_LIMIT && state.getFluidState().isEmpty()) continue;
                level.setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16);
                budget--;
            }
            // verbrannter Grund
            at.set(wx, bottom, wz);
            BlockState ground = level.getBlockState(at);
            if (!ground.isAir() && ground.getDestroySpeed(level, at) >= 0 && ground.getBlock().getExplosionResistance() < RESIST_LIMIT) {
                int roll = level.random.nextInt(20);
                level.setBlock(at, (roll == 0 ? Blocks.MAGMA_BLOCK : roll < 9 ? Blocks.BLACKSTONE : Blocks.BASALT).defaultBlockState(), 2 | 16);
            }
        }
        if (c.layer >= side * side) craters.remove(c);
        return budget;
    }

    private void tickZones(ServerLevel level) {
        for (int i = zones.size() - 1; i >= 0; i--) {
            Zone z = zones.get(i);
            if (--z.ticks <= 0) {
                zones.remove(i);
                setDirty();
                continue;
            }
            if (z.ticks % 5 == 0) haze(level, z, Math.max(2, 160 / Math.max(4, zones.size())));
            if (z.ticks % 20 != 0) continue;
            setDirty();
            Entity source = z.owner == null ? null : level.getServer().getPlayerList().getPlayer(z.owner);
            AABB box = new AABB(z.centre, z.centre).inflate(z.radius);
            for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e.position().distanceToSqr(z.centre) <= z.radius * z.radius)) {
                Bioagents.infect(le, z.pathogen, source, BioagentRules.CLOUD_CHANCE_PER_SECOND);
            }
        }
    }

    /** Farbige Schwaden, in der ganzen Kugel verteilt. */
    private static void haze(ServerLevel level, Zone z, int puffs) {
        var payload = com.victoriamangles.genesislib.GenesisRegistries.payloadByKey(z.pathogen);
        int rgb = payload != null ? payload.colour() : BioagentRules.color(z.pathogen);
        DustParticleOptions dust = new DustParticleOptions(
                new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), 4f);
        for (int i = 0; i < puffs; i++) {
            Vec3 dir = new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian()).normalize();
            Vec3 p = z.centre.add(dir.scale(z.radius * Math.cbrt(level.random.nextDouble())));
            for (ServerPlayer player : level.players()) {
                level.sendParticles(player, dust, true, p.x, p.y, p.z, 3, 0.8, 0.8, 0.8, 0);
            }
        }
    }

    private static Strikes load(CompoundTag tag) {
        Strikes data = new Strikes();
        for (Tag t : tag.getList("craters", Tag.TAG_COMPOUND)) {
            CompoundTag n = (CompoundTag) t;
            Crater c = new Crater();
            c.centre = BlockPos.of(n.getLong("pos"));
            c.radius = n.getInt("radius");
            c.layer = n.getInt("layer");
            // übergroße Krater aus älteren Versionen werden nicht weiter abgetragen
            if (c.radius <= maxRadius()) data.craters.add(c);
        }
        for (Tag t : tag.getList("zones", Tag.TAG_COMPOUND)) {
            CompoundTag n = (CompoundTag) t;
            Zone z = new Zone();
            z.centre = new Vec3(n.getDouble("x"), n.getDouble("y"), n.getDouble("z"));
            z.radius = Math.min(n.getDouble("radius"), maxRadius() * 1.25);
            z.pathogen = n.getString("pathogen");
            z.owner = n.hasUUID("owner") ? n.getUUID("owner") : null;
            z.ticks = n.getInt("ticks");
            data.zones.add(z);
        }
        int[] saved = tag.getIntArray("mushrooms");
        for (int i = 0; i + 2 < saved.length; i += 3) data.expected.add(new int[] {saved[i], saved[i + 1], saved[i + 2]});
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag craterList = new ListTag();
        for (Crater c : craters) {
            CompoundTag n = new CompoundTag();
            n.putLong("pos", c.centre.asLong());
            n.putInt("radius", c.radius);
            n.putInt("layer", c.layer);
            craterList.add(n);
        }
        tag.put("craters", craterList);
        ListTag zoneList = new ListTag();
        for (Zone z : zones) {
            CompoundTag n = new CompoundTag();
            n.putDouble("x", z.centre.x);
            n.putDouble("y", z.centre.y);
            n.putDouble("z", z.centre.z);
            n.putDouble("radius", z.radius);
            n.putString("pathogen", z.pathogen);
            if (z.owner != null) n.putUUID("owner", z.owner);
            n.putInt("ticks", z.ticks);
            zoneList.add(n);
        }
        tag.put("zones", zoneList);
        tag.putIntArray("mushrooms", expected.stream().flatMapToInt(java.util.Arrays::stream).toArray());
        return tag;
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        Strikes data = get(level);
        data.mushrooms.removeIf(m -> !m.tick(level));
        if (data.expected.removeIf(e -> --e[2] <= 0)) data.setDirty();
        data.tickCraters(level);
        data.tickZones(level);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Einschlag: Kugelkrater, Schaden, Verseuchung
 */
