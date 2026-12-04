package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.SampleInfo;
import com.victoriamangles.genesis.lab.SampleData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Probentisch: Blutspritze (Haupthand) + Objektträger oder Agarplatte (Zweithand) ergibt Ausstrich bzw. Blutkultur. */
final class PrepTable {

    private PrepTable() {}

    static void prepare(ServerPlayer p) {
        ItemStack blood = p.getMainHandItem(), carrier = p.getOffhandItem();
        String b = SampleData.path(blood), c = SampleData.path(carrier);
        String result = "glass_slide".equals(c) ? "blood_smear" : "petri_dish".equals(c) ? "blood_culture" : null;
        if (b == null || !b.startsWith("blood_sample") || result == null) {
            p.sendSystemMessage(Component.translatable("message.genesis.prep.need"));
            return;
        }
        SampleInfo s = SampleData.read(blood).copy();
        s.time = p.level().getGameTime();
        ItemStack out = new ItemStack(GenesisMod.ITEM_MAP.get(result).get());
        SampleData.write(out, s);
        if (!p.isCreative()) {
            blood.shrink(1);   // Einwegmaterial
            carrier.shrink(1);
        }
        if (!p.getInventory().add(out)) p.drop(out, false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.7f, 1.5f);
        p.sendSystemMessage(Component.translatable("message.genesis.prep." + result));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Probentisch (1.20.1)
 */
