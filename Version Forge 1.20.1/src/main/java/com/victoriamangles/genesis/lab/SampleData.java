package com.victoriamangles.genesis.lab;

import com.victoriamangles.genesis.core.SampleInfo;
import com.victoriamangles.genesis.core.GenesisIds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * Liest und schreibt {@link SampleInfo} am ItemStack (1.20.1: NBT-Unterknoten "genesis").
 */
public final class SampleData {

    private SampleData() {}

    private static final String ROOT = "genesis";

    /** Item-Pfad im Namespace genesis oder null (fremde Items). */
    public static String path(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.getNamespace().equals(GenesisIds.MODID) ? key.getPath() : null;
    }

    public static SampleInfo read(ItemStack stack) {
        SampleInfo s = new SampleInfo();
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ROOT)) return s;
        CompoundTag t = tag.getCompound(ROOT);
        s.pathogen = t.getString(SampleInfo.K_PATHOGEN);
        s.stage = t.getInt(SampleInfo.K_STAGE);
        s.source = t.getString(SampleInfo.K_SOURCE);
        s.mob = t.getString(SampleInfo.K_MOB);
        s.gene = t.getString(SampleInfo.K_GENE);
        s.purity = t.contains(SampleInfo.K_PURITY) ? t.getInt(SampleInfo.K_PURITY) : -1;
        s.cryo = t.getBoolean(SampleInfo.K_CRYO);
        s.time = t.getLong(SampleInfo.K_TIME);
        s.history = t.getString(SampleInfo.K_HISTORY);
        s.strain = t.getString(SampleInfo.K_STRAIN);
        return s;
    }

    public static void write(ItemStack stack, SampleInfo s) {
        CompoundTag t = new CompoundTag();
        s.toMap().forEach((k, v) -> {
            if (v instanceof String str) t.putString(k, str);
            else if (v instanceof Integer i) t.putInt(k, i);
            else if (v instanceof Long l) t.putLong(k, l);
            else if (v instanceof Boolean b) t.putBoolean(k, b);
        });
        if (t.isEmpty()) {
            if (stack.getTag() != null) stack.getTag().remove(ROOT);
        } else stack.getOrCreateTag().put(ROOT, t);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Proben-Daten am ItemStack (NBT, 1.20.1)
 */
