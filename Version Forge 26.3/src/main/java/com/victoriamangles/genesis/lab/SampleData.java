package com.victoriamangles.genesis.lab;

import com.victoriamangles.genesis.core.SampleInfo;
import com.victoriamangles.genesis.core.GenesisIds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.resources.Identifier;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * Liest und schreibt {@link SampleInfo} am ItemStack (1.20.1: CustomData-Component, Unterknoten "genesis").
 */
public final class SampleData {

    private SampleData() {}

    private static final String ROOT = "genesis";

    /** Item-Pfad im Namespace genesis oder null (fremde Items). */
    public static String path(ItemStack stack) {
        if (stack.isEmpty()) return null;
        Identifier key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.getNamespace().equals(GenesisIds.MODID) ? key.getPath() : null;
    }

    public static SampleInfo read(ItemStack stack) {
        SampleInfo s = new SampleInfo();
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return s;
        CompoundTag t = cd.copyTag().getCompoundOrEmpty(ROOT);
        if (t.isEmpty()) return s;
        s.pathogen = t.getStringOr(SampleInfo.K_PATHOGEN, "");
        s.stage = t.getIntOr(SampleInfo.K_STAGE, 0);
        s.source = t.getStringOr(SampleInfo.K_SOURCE, "");
        s.mob = t.getStringOr(SampleInfo.K_MOB, "");
        s.gene = t.getStringOr(SampleInfo.K_GENE, "");
        s.purity = t.getIntOr(SampleInfo.K_PURITY, -1);
        s.cryo = t.getBooleanOr(SampleInfo.K_CRYO, false);
        s.time = t.getLongOr(SampleInfo.K_TIME, 0L);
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
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            if (t.isEmpty()) root.remove(ROOT);
            else root.put(ROOT, t);
        });
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Proben-Daten am ItemStack (NBT, 1.20.1)
 */
