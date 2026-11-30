package com.victoriamangles.genesis.pathogen;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Schutzmaske (2.2): wird auf dem Kopf getragen, Corona -80 %, 30 Min. Tragezeit als Haltbarkeitsbalken.
 * In 26.3 macht die Data Component "equippable" das Anziehen (Rechtsklick, Dispenser, Inventar).
 * Der Masken-Tick prüft ausschließlich dieses Item (nie BioSeal-Helm oder fremde Helme).
 */
public class MaskItem extends Item {

    /** 30 Minuten in Sekunden. */
    public static final int WEAR_SECONDS = 1800;

    public MaskItem(Properties props) {
        super(props.durability(WEAR_SECONDS).equippable(EquipmentSlot.HEAD));
    }

    public static boolean isMask(ItemStack stack) {
        return stack.getItem() instanceof MaskItem;
    }

    public static boolean wearsMask(Player player) {
        return isMask(player.getItemBySlot(EquipmentSlot.HEAD));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Schutzmaske mit Tragezeit (26.3)
 */
