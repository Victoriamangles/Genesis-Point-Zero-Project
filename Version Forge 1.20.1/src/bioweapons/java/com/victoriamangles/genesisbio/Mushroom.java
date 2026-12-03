package com.victoriamangles.genesisbio;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Animierter Atompilz: Blitz, Druckwelle, aufsteigender Feuerball, Stiel und Hut. Dauert 15 Sekunden. */
final class Mushroom {

    private static final int DURATION = 300;
    private static final double HEIGHT = 80;
    private static final DustParticleOptions GLOW = new DustParticleOptions(new Vector3f(1f, 0.55f, 0.1f), 4f);

    private final Vec3 ground;
    private final double size;
    private int age;

    Mushroom(Vec3 ground, double size) {
        this.ground = ground;
        this.size = size;
    }

    /** @return false, sobald die Animation vorbei ist */
    boolean tick(ServerLevel level) {
        if (age == 0) {
            send(level, ParticleTypes.FLASH, ground.add(0, 6, 0), 40, 8, 0);
            sound(level, 0.5f);
        }
        if (age == 8 || age == 30) sound(level, 0.35f);
        // Druckwelle: Ring, der am Boden nach außen läuft
        if (age < 50) {
            double r = (6 + age * 2.4) * size;
            for (int i = 0; i < 72; i++) {
                double a = i * Math.PI / 36 + age * 0.03;
                send(level, i % 6 == 0 ? ParticleTypes.EXPLOSION : ParticleTypes.CLOUD,
                        ground.add(Math.cos(a) * r, 1.5, Math.sin(a) * r), 3, 1.2, 0.05);
            }
        }
        if (age % 2 == 0) {
            double rise = Math.min(1, age / 110.0);
            double top = HEIGHT * size * (1 - (1 - rise) * (1 - rise));
            double fade = 1 - (double) age / DURATION;
            boolean hot = age < 150;
            // Stiel
            for (int i = 0; i < 26 * fade + 4; i++) {
                double h = level.random.nextDouble() * top;
                double w = (3.5 + 5 * Math.pow(Math.max(0, 1 - h / (HEIGHT * size)), 3)) * size;
                Vec3 p = ground.add(level.random.nextGaussian() * w * 0.5, h, level.random.nextGaussian() * w * 0.5);
                send(level, hot && i % 3 == 0 ? ParticleTypes.FLAME : ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, p, 2, 0.8 * size, 0.01);
            }
            // Hut: dicker Ring um einen glühenden Kern
            double ring = (8 + 20 * rise) * size, tube = (5 + 6 * rise) * size;
            for (int i = 0; i < 56 * fade + 8; i++) {
                double a = level.random.nextDouble() * Math.PI * 2, b = level.random.nextDouble() * Math.PI * 2;
                double d = ring + Math.cos(b) * tube;
                Vec3 p = ground.add(Math.cos(a) * d, top + Math.sin(b) * tube * 0.7, Math.sin(a) * d);
                send(level, hot && Math.sin(b) < -0.2 ? (i % 2 == 0 ? ParticleTypes.FLAME : GLOW)
                        : ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, p, 2, size, 0.005);
            }
            if (age < 120) {
                send(level, ParticleTypes.EXPLOSION_EMITTER, ground.add(0, top, 0), 2, ring * 0.3, 0);
                send(level, ParticleTypes.LAVA, ground.add(0, top, 0), 12, ring * 0.4, 0);
                send(level, GLOW, ground.add(0, top + 2, 0), 30, ring * 0.4, 0);
            }
        }
        return ++age < DURATION;
    }

    private void sound(ServerLevel level, float pitch) {
        level.playSound(null, ground.x, ground.y, ground.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 24f, pitch);
        level.playSound(null, ground.x, ground.y, ground.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 24f, pitch);
    }

    private static void send(ServerLevel level, ParticleOptions type, Vec3 p, int count, double spread, double speed) {
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, type, true, p.x, p.y, p.z, count, spread, spread, spread, speed);
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Atompilz-Animation fuer grosse Punktsalven
 */
