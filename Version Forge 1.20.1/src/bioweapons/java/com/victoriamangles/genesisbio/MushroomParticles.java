package com.victoriamangles.genesisbio;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Große Wolkenballen für den Atompilz: wenige davon wirken dichter als tausende kleine Partikel. */
public final class MushroomParticles {

    private MushroomParticles() {}

    private static final DeferredRegister<ParticleType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, BioweaponsMod.MODID);

    public static final RegistryObject<SimpleParticleType> SMOKE = TYPES.register("mushroom_smoke", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> FIRE = TYPES.register("mushroom_fire", () -> new SimpleParticleType(true));

    static void register(IEventBus bus) { TYPES.register(bus); }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Partikeltypen des Atompilzes
 */
