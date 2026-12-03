package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Der Flug wird nicht als Entity simuliert (sie bliebe in ungeladenen Chunks stehen), sondern als Zeitschaltung.
 * Zum Schluss wird der Zielort kurz geladen und die Rakete stürzt dort sichtbar herab.
 */
public class Flights extends SavedData {

    private record Flight(int x, int z, String pathogen, UUID owner, int ticks, float power) {}

    private final List<Flight> flights = new ArrayList<>();

    public static Flights get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Flights::load, Flights::new, "gpz_bioweapons_flights");
    }

    public void add(int x, int z, String pathogen, UUID owner, int ticks, float power) {
        flights.add(new Flight(x, z, pathogen, owner, ticks, power));
        setDirty();
    }

    private static Flights load(CompoundTag tag) {
        Flights data = new Flights();
        for (Tag t : tag.getList("flights", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            data.flights.add(new Flight(c.getInt("x"), c.getInt("z"), c.getString("pathogen"),
                    c.hasUUID("owner") ? c.getUUID("owner") : null, c.getInt("ticks"),
                    c.contains("power") ? c.getFloat("power") : 1f));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Flight f : flights) {
            CompoundTag c = new CompoundTag();
            c.putInt("x", f.x);
            c.putInt("z", f.z);
            c.putString("pathogen", f.pathogen);
            if (f.owner != null) c.putUUID("owner", f.owner);
            c.putInt("ticks", f.ticks);
            c.putFloat("power", f.power);
            list.add(c);
        }
        tag.put("flights", list);
        return tag;
    }

    private void advance(ServerLevel level) {
        if (flights.isEmpty()) return;
        for (int i = flights.size() - 1; i >= 0; i--) {
            Flight f = flights.get(i);
            // die letzten 5 Sekunden und beim Einschlag: Zielgebiet geladen halten
            if (f.ticks <= 100 && f.ticks % 20 == 0) keepLoaded(level, f.x, f.z);
            if (f.ticks > 0) {
                flights.set(i, new Flight(f.x, f.z, f.pathogen, f.owner, f.ticks - 1, f.power));
                continue;
            }
            level.getChunk(f.x >> 4, f.z >> 4);
            // erst abwerfen, wenn der Chunk wirklich Entities berechnet
            if (!level.isPositionEntityTicking(new BlockPos(f.x, 64, f.z))) continue;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, f.x, f.z);
            level.addFreshEntity(BioRocket.falling(level, f.x + 0.5, ground + 48, f.z + 0.5, f.pathogen, f.owner).power(f.power)
                    .fat(f.power >= 8 ? 3 : f.power >= 5 ? 2 : f.power >= 2 ? 1 : 0));
            flights.remove(i);
        }
        setDirty();
    }

    private static void keepLoaded(ServerLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, 64, z);
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pos), 3, pos);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) get(level).advance(level);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Laufende Raketenfluege, gespeichert mit der Welt
 */
