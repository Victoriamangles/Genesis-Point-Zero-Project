package com.victoriamangles.genesis.pathogen;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Lädt die Daten-Erreger (eingebaut: genesis_pathogens.json; eigene: config/genesis/pathogens/*.json, eine
 * Datei je Erreger, Neustart nötig) und löst die Ansteckung aus der Welt aus.
 */
public final class DataPathogens {

    private DataPathogens() {}

    /** Beim Mod-Start, bevor die Registry eingefroren wird. */
    public static void register() {
        try (Reader r = new InputStreamReader(DataPathogens.class.getResourceAsStream("/genesis_pathogens.json"), StandardCharsets.UTF_8)) {
            for (JsonElement e : JsonParser.parseReader(r).getAsJsonArray()) add(e, "eingebaut");
        } catch (Exception ex) {
            throw new IllegalStateException("genesis_pathogens.json", ex);
        }
        Path folder = FMLPaths.CONFIGDIR.get().resolve("genesis/pathogens");
        try {
            Files.createDirectories(folder);
            try (Stream<Path> files = Files.list(folder)) {
                for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                    try (Reader r = Files.newBufferedReader(file)) {
                        add(JsonParser.parseReader(r), file.getFileName().toString());
                    } catch (Exception ex) {
                        GenesisMod.LOGGER.warn("Erreger-Datei {} nicht lesbar: {}", file.getFileName(), ex.toString());
                    }
                }
            }
        } catch (Exception ex) {
            GenesisMod.LOGGER.warn("Ordner {} nicht lesbar: {}", folder, ex.toString());
        }
    }

    private static void add(JsonElement e, String origin) {
        DataPathogen p = DataPathogen.parse(e.getAsJsonObject());
        if (GenesisRegistries.pathogen(p.getId()) != null) {
            GenesisMod.LOGGER.warn("Erreger {} aus {} gibt es schon", p.getId(), origin);
            return;
        }
        GenesisRegistries.registerPathogen(p);
    }

    private static void expose(ServerPlayer player, String type, String id, Entity source) {
        for (IPathogen p : GenesisRegistries.PATHOGENS.values()) {
            if (!(p instanceof DataPathogen d)) continue;
            for (DataPathogen.Source s : d.sources) {
                if (s.type().equals(type) && s.ids().stream().anyMatch(id::contains)) d.expose(player, s.chance(), source);
            }
        }
    }

    /** Biss, Kratzer oder Wunde: Angreifer-Typ bzw. Schadensart. */
    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getAmount() <= 0) return;
        Entity attacker = event.getSource().getDirectEntity();
        if (attacker != null) {
            ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(attacker.getType());
            if (type != null) expose(p, "mob", type.toString(), attacker);
        }
        if (!PreventionItem.disinfected(p)) expose(p, "wound", event.getSource().getMsgId(), null);
    }

    @SubscribeEvent
    public static void eat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !event.getItem().isEdible()) return;
        ResourceLocation item = ForgeRegistries.ITEMS.getKey(event.getItem().getItem());
        if (item != null) expose(p, "eat", item.toString(), null);
    }

    private static boolean inUndergrowth(ServerPlayer p) {
        var state = p.level().getBlockState(p.blockPosition());
        var block = state.getBlock();
        return block instanceof net.minecraft.world.level.block.TallGrassBlock || block instanceof net.minecraft.world.level.block.DoublePlantBlock
                || block instanceof net.minecraft.world.level.block.SweetBerryBushBlock;
    }

    /** Wasser, Biome, Höhlen und Überträger; Chancen gelten je Minute. */
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 200 != 0) return;
        String biome = p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse("");
        boolean cave = p.getY() < 50 && p.level().getBrightness(LightLayer.SKY, p.blockPosition()) == 0;
        for (IPathogen ip : GenesisRegistries.PATHOGENS.values()) {
            if (!(ip instanceof DataPathogen d)) continue;
            for (DataPathogen.Source s : d.sources) {
                boolean here = switch (s.type()) {
                    case "water" -> p.isInWater() && !PreventionItem.filtered(p) && s.ids().stream().anyMatch(biome::contains);
                    case "biome" -> s.ids().stream().anyMatch(biome::contains);
                    case "cave" -> cave;
                    // Mücken: feuchte Gebiete unter freiem Himmel, vor allem nachts oder bei Regen
                    case "mosquito" -> s.ids().stream().anyMatch(biome::contains) && !PreventionItem.repelled(p)
                            && p.level().canSeeSky(p.blockPosition()) && (p.level().isNight() || p.level().isRaining() || p.isInWater());
                    // Zecken: nur wer durch Gras, Farn oder Büsche läuft
                    case "tick" -> s.ids().stream().anyMatch(biome::contains) && !PreventionItem.repelled(p) && inUndergrowth(p);
                    default -> false;
                };
                if (!here) continue;
                float chance = s.chance() * 200f / 1200f;
                // lange Hosen und Stiefel halten Zecken weitgehend ab
                if (s.type().equals("tick")) {
                    if (!p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).isEmpty()) chance *= 0.5f;
                    if (!p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).isEmpty()) chance *= 0.5f;
                }
                d.expose(p, chance, null);
            }
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Laden und Ansteckungsquellen der Daten-Erreger (1.20.1)
 */
