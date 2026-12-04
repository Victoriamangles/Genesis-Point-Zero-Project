package com.victoriamangles.genesisbio;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.Map;

/** Eigene Raketen- und Explosionsklänge. Eine Salve soll nicht zu Lärmbrei werden: gleiche Klänge werden gebündelt. */
public final class RocketSounds {

    private RocketSounds() {}

    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, BioweaponsMod.MODID);

    public static final RegistryObject<SoundEvent> IGNITE = sound("rocket_ignite");
    public static final RegistryObject<SoundEvent> BOOST = sound("rocket_boost");
    public static final RegistryObject<SoundEvent> BLAST = sound("blast");
    public static final RegistryObject<SoundEvent> RUMBLE = sound("blast_rumble");

    /** Zuletzt gespielt je Klang und Gegend (32er-Raster). */
    private static final Map<String, Long> LAST = new HashMap<>();

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(BioweaponsMod.MODID, name)));
    }

    static void register(IEventBus bus) { SOUNDS.register(bus); }

    /** Fernes Grollen: je Spieler nur eines zur selben Zeit, auch wenn mehrere Pilze aufsteigen. */
    static void rumble(net.minecraft.server.level.ServerPlayer player, float volume) {
        long now = player.level().getGameTime();
        String key = "rumble/" + player.getUUID();
        Long last = LAST.get(key);
        if (last != null && now >= last && now - last < 80) return;
        LAST.put(key, now);
        player.playNotifySound(RUMBLE.get(), SoundSource.BLOCKS, volume, 1f);
    }

    /** Spielt den Klang höchstens einmal je {@code gap} Ticks in derselben Gegend, mit leicht wechselnder Tonhöhe. */
    static void play(ServerLevel level, Vec3 at, RegistryObject<SoundEvent> sound, float volume, int gap) {
        long now = level.getGameTime();
        String key = level.dimension().location() + "/" + sound.getId() + "/" + (Math.floorDiv((int) at.x, 32)) + "/" + (Math.floorDiv((int) at.z, 32));
        Long last = LAST.get(key);
        if (last != null && now >= last && now - last < gap) return;
        if (LAST.size() > 512) LAST.clear();
        LAST.put(key, now);
        level.playSound(null, at.x, at.y, at.z, sound.get(), SoundSource.BLOCKS, volume, 0.94f + level.random.nextFloat() * 0.12f);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Raketen- und Explosionsklaenge, gebuendelt abgespielt
 */
