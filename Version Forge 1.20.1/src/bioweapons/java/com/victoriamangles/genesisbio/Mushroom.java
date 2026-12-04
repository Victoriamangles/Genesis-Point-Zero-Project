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

/** Animierter Atompilz: Blitz, Druckwelle, aufsteigender Feuerball, Stiel und Hut. Dauert 30 Sekunden. */
final class Mushroom {

    private static final int DURATION = 600;
    /** Schall: Blöcke je Tick. */
    private static final double SOUND_SPEED = 17;
    private static final double HEIGHT = 60;
    private static final DustParticleOptions GLOW = new DustParticleOptions(new Vector3f(1f, 0.55f, 0.1f), 4f);

    private final Vec3 ground;
    private final double size;
    private int age;

    /** Windrichtung, in die Stiel und Hut abdriften. */
    private final Vec3 wind;

    Mushroom(Vec3 ground, double size) {
        double angle = (ground.x * 0.013 + ground.z * 0.029) % (Math.PI * 2);
        this.wind = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        this.ground = ground;
        this.size = size;
    }

    /** @return false, sobald die Animation vorbei ist */
    boolean tick(ServerLevel level) {
        if (age == 0) {
            send(level, ParticleTypes.FLASH, ground.add(0, 6, 0), 40, 8, 0);
        }
        boom(level);
        // Druckwelle: Ring, der am Boden nach außen läuft
        if (age < 50) {
            double r = (6 + age * 2.4) * size;
            for (int i = 0; i < 72; i++) {
                double a = i * Math.PI / 36 + age * 0.03;
                send(level, i % 6 == 0 ? ParticleTypes.EXPLOSION : ParticleTypes.CLOUD,
                        ground.add(Math.cos(a) * r, 1.5, Math.sin(a) * r), 3, 1.2, 0.05);
                if (i % 4 == 0 && age % 3 == 0) send(level, MushroomParticles.SMOKE.get(),
                        ground.add(Math.cos(a) * r * 0.92, 2 + level.random.nextDouble() * 6, Math.sin(a) * r * 0.92), 1, 2, 0);
            }
        }
        if (age % 2 == 0) {
            double rise = Math.min(1, age / 110.0);
            double top = HEIGHT * size * (1 - (1 - rise) * (1 - rise));
            // am Ende dünnt der Pilz aus
            double fade = Math.min(1, (DURATION - age) / 150.0);
            boolean hot = age < 170;
            // Stiel: breiter Fuß, dichte Säule
            for (int i = 0; i < 12 * fade; i++) {
                double h = level.random.nextDouble() * top;
                double w = (5 + 8 * Math.pow(Math.max(0, 1 - h / (HEIGHT * size)), 3)) * size;
                Vec3 p = ground.add(level.random.nextGaussian() * w * 0.4, h, level.random.nextGaussian() * w * 0.4).add(lean(h));
                send(level, hot && i % 4 == 0 ? MushroomParticles.FIRE.get() : MushroomParticles.SMOKE.get(), p, 3, 1.5 * size, 0);
            }
            // Hut: dicker, breiter Ring, glühende Unterseite
            double ring = (8 + 16 * rise) * size, tube = (6 + 7 * rise) * size;
            for (int i = 0; i < 32 * fade; i++) {
                double a = level.random.nextDouble() * Math.PI * 2, b = level.random.nextDouble() * Math.PI * 2;
                double d = ring + Math.cos(b) * tube;
                Vec3 p = ground.add(Math.cos(a) * d, top + Math.sin(b) * tube * 0.65, Math.sin(a) * d).add(lean(top));
                send(level, hot && Math.sin(b) < -0.2 ? MushroomParticles.FIRE.get() : MushroomParticles.SMOKE.get(), p, 4, 1.2 * size, 0);
            }
            // Kuppel über der Mitte, damit der Hut geschlossen wirkt
            for (int i = 0; i < 10 * fade; i++) {
                double a = level.random.nextDouble() * Math.PI * 2, d = Math.sqrt(level.random.nextDouble()) * ring;
                Vec3 p = ground.add(Math.cos(a) * d, top + tube * 0.5 * (1 - d / ring * 0.5), Math.sin(a) * d).add(lean(top));
                send(level, MushroomParticles.SMOKE.get(), p, 4, 1.5 * size, 0);
            }
            if (age < 120) {
                send(level, ParticleTypes.EXPLOSION_EMITTER, ground.add(0, top, 0), 2, ring * 0.3, 0);
                send(level, ParticleTypes.LAVA, ground.add(0, top, 0), 12, ring * 0.4, 0);
                send(level, GLOW, ground.add(0, top + 2, 0), 30, ring * 0.4, 0);
            }
        }
        // Nachwirkung: Glut steigt auf, Asche rieselt
        if (age > 100 && age % 4 == 0) {
            for (int i = 0; i < 6; i++) {
                double a = level.random.nextDouble() * Math.PI * 2, d = Math.sqrt(level.random.nextDouble()) * 30 * size;
                Vec3 p = ground.add(Math.cos(a) * d, 1, Math.sin(a) * d);
                send(level, ParticleTypes.LAVA, p, 1, 1, 0);
                send(level, ParticleTypes.LARGE_SMOKE, p, 3, 2, 0.02);
                send(level, ParticleTypes.WHITE_ASH, p.add(0, 8, 0), 25, 6, 0);
            }
        }
        return ++age < DURATION;
    }

    private Vec3 lean(double height) {
        double part = height / (HEIGHT * size);
        return wind.scale(part * part * 14 * size);
    }

    /** Erst der Blitz, dann der Knall: jeder hört ihn je nach Entfernung später. */
    private void boom(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            double distance = player.position().distanceTo(ground);
            if (distance > 1500 || age != (int) (distance / SOUND_SPEED)) continue;
            float volume = (float) Math.max(0.25, 1 - distance / 1500);
            RocketSounds.rumble(player, volume);
        }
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
