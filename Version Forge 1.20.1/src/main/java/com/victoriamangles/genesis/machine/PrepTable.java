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
        if ("culture_grown".equals(b) && ("gram_stain".equals(c) || "antibiotic_discs".equals(c))) {
            fromColonies(p, blood, carrier, c);
            return;
        }
        String result = "glass_slide".equals(c) ? "blood_smear" : "petri_dish".equals(c) ? "blood_culture" : null;
        if ("stool_sample".equals(b) && "glass_slide".equals(c)) result = "stool_slide";
        else if (b == null || !b.startsWith("blood_sample")) result = null;
        if (result == null) {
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

    /** Von der bewachsenen Platte werden nur ein paar Kolonien entnommen; die Platte bleibt erhalten. */
    private static void fromColonies(ServerPlayer p, ItemStack plate, ItemStack carrier, String c) {
        SampleInfo s = SampleData.read(plate).copy();
        var culture = com.victoriamangles.genesis.core.Diagnostics.culture(s.pathogen);
        boolean gram = c.equals("gram_stain");
        if (culture == null) {
            p.sendSystemMessage(Component.translatable("message.genesis.prep.no_colonies"));
            return;
        }
        if (!gram && culture.zones().isEmpty()) {
            p.sendSystemMessage(Component.translatable("message.genesis.prep.fungus"));
            return;
        }
        String result = gram ? "gram_slide" : "antibiogram_plate";
        ItemStack out = new ItemStack(GenesisMod.ITEM_MAP.get(result).get());
        SampleData.write(out, s);
        if (!p.isCreative()) carrier.shrink(1);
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
