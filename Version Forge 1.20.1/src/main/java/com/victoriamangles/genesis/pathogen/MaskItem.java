package com.victoriamangles.genesis.pathogen;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Schutzmaske (2.2): wird auf dem Kopf getragen, Corona −80 %, 30 Min. Tragezeit als Haltbarkeitsbalken.
 * Der Masken-Tick prüft ausschließlich dieses Item (nie BioSeal-Helm oder fremde Helme).
 */
public class MaskItem extends Item implements Equipable {

    /** 30 Minuten in Sekunden. */
    public static final int WEAR_SECONDS = 1800;

    public MaskItem(Properties props) {
        super(props.durability(WEAR_SECONDS));
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return false; // Tragezeit, kein Schaden: nicht reparierbar
    }

    public static boolean isMask(ItemStack stack) {
        return stack.getItem() instanceof MaskItem;
    }

    public static boolean wearsMask(Player player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        return isMask(head) || head.is(com.victoriamangles.genesislib.GenesisTags.MASKS);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Schutzmaske mit Tragezeit (1.20.1)
 */
