package com.victoriamangles.genesisbio;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/** Gepresstes Schießpulver: jede Stufe fasst neunmal so viel wie die vorige. */
public final class Powder {

    public static final String[] NAMES = {"compressed_powder", "dense_powder", "ultra_powder", "mega_powder"};
    static final List<RegistryObject<Item>> PACKS = new ArrayList<>();

    private Powder() {}

    /** Wie viel Schießpulver ein Stück enthält, 0 = kein Pulver. */
    public static int value(ItemStack stack) {
        if (stack.is(Items.GUNPOWDER)) return 1;
        for (int i = 0, v = 9; i < PACKS.size(); i++, v *= 9) if (stack.is(PACKS.get(i).get())) return v;
        return 0;
    }

    /** Die Menge als möglichst große Pakete. */
    public static List<ItemStack> stacks(int amount) {
        List<ItemStack> list = new ArrayList<>();
        for (int i = PACKS.size() - 1, v = 6561; i >= -1; i--, v /= 9) {
            Item item = i < 0 ? Items.GUNPOWDER : PACKS.get(i).get();
            for (int n = amount / v; n > 0; n -= 64) list.add(new ItemStack(item, Math.min(64, n)));
            amount %= v;
        }
        return list;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Gepresstes Schiesspulver
 */
