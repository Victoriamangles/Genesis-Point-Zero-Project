package com.victoriamangles.genesisbio;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/** Ein dicker Ballen von mehreren Blöcken: quillt langsam, selbstleuchtend genug, um auch nachts sichtbar zu sein. */
@OnlyIn(Dist.CLIENT)
final class MushroomCloudParticle extends TextureSheetParticle {

    private final boolean fire;

    private MushroomCloudParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, boolean fire) {
        super(level, x, y, z);
        this.fire = fire;
        pickSprite(sprites);
        hasPhysics = false;
        quadSize = 3.5f + random.nextFloat() * 2f;
        lifetime = fire ? 30 + random.nextInt(20) : 80 + random.nextInt(40);
        xd = random.nextGaussian() * 0.02;
        yd = 0.03 + random.nextDouble() * 0.04;
        zd = random.nextGaussian() * 0.02;
        float shade = random.nextFloat();
        if (fire) setColor(1f, 0.35f + shade * 0.45f, 0.05f);
        else setColor(0.32f + shade * 0.3f, 0.28f + shade * 0.28f, 0.26f + shade * 0.26f);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        move(xd, yd, zd);
        quadSize *= 1.004f;
        float left = 1f - (float) age / lifetime;
        alpha = Math.min(1f, left * 3f);
    }

    @Override
    public int getLightColor(float partial) { return fire ? 0xF000F0 : 0xB000B0; }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(MushroomParticles.SMOKE.get(), sprites -> provider(sprites, false));
        event.registerSpriteSet(MushroomParticles.FIRE.get(), sprites -> provider(sprites, true));
    }

    private static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites, boolean fire) {
        return (type, level, x, y, z, dx, dy, dz) -> (Particle) new MushroomCloudParticle(level, x, y, z, sprites, fire);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Darstellung der Atompilz-Ballen (Client)
 */
