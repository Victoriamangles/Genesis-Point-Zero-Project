package com.victoriamangles.genesis.world;

import com.victoriamangles.genesis.core.Diagnostics;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;

/** Meldestelle: sammelt im Labor bestätigte Nachweise je Welt, wie ein kleines Gesundheitsamt. */
public class Surveillance extends SavedData {

    private ListTag cases = new ListTag();

    private static Surveillance get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(t -> {
            Surveillance s = new Surveillance();
            s.cases = t.getList("cases", Tag.TAG_COMPOUND);
            return s;
        }, Surveillance::new, "genesis_surveillance");
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("cases", cases);
        return tag;
    }

    /** Ein Fall zählt je Patient und Erreger nur einmal pro Tag. */
    public static void report(ServerLevel level, String pathogen, String patient, BlockPos where) {
        Surveillance s = get(level);
        String path = Diagnostics.bare(pathogen);
        long day = level.getDayTime() / 24000;
        for (int i = 0; i < s.cases.size(); i++) {
            CompoundTag c = s.cases.getCompound(i);
            if (c.getString("pathogen").equals(path) && c.getString("patient").equals(patient) && c.getLong("day") == day) return;
        }
        CompoundTag c = new CompoundTag();
        c.putString("pathogen", path);
        c.putString("patient", patient);
        c.putLong("day", day);
        c.putLong("pos", where.asLong());
        s.cases.add(c);
        while (s.cases.size() > 200) s.cases.remove(0);
        s.setDirty();
    }

    public static int count(ServerLevel level) {
        return get(level).cases.size();
    }

    /** Lagebericht: Fälle je Erreger gesamt und aus den letzten 7 Tagen. */
    public static void show(ServerPlayer p) {
        Surveillance s = get(p.serverLevel());
        long day = p.serverLevel().getDayTime() / 24000;
        Map<String, int[]> sums = new LinkedHashMap<>();
        for (int i = 0; i < s.cases.size(); i++) {
            CompoundTag c = s.cases.getCompound(i);
            int[] n = sums.computeIfAbsent(c.getString("pathogen"), k -> new int[2]);
            n[0]++;
            if (day - c.getLong("day") < 7) n[1]++;
        }
        p.sendSystemMessage(Component.translatable("message.genesis.office.head", s.cases.size()).withStyle(ChatFormatting.AQUA));
        if (sums.isEmpty()) p.sendSystemMessage(Component.translatable("message.genesis.office.empty"));
        sums.forEach((path, n) -> {
            var line = Component.translatable("message.genesis.office.line", Component.translatable("pathogen.genesis." + path), n[0], n[1]);
            if (Diagnostics.NOTIFIABLE.contains(path)) line.append(" ").append(Component.translatable("message.genesis.office.notifiable").withStyle(ChatFormatting.GOLD));
            if (n[1] >= 3) line.append(" ").append(Component.translatable("message.genesis.office.cluster").withStyle(ChatFormatting.RED));
            p.sendSystemMessage(line);
        });
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Meldestelle für bestätigte Fälle (1.20.1)
 */
