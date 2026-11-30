package com.victoriamangles.genesis.lab;

import com.victoriamangles.genesis.core.SampleInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Labor-Item mit Proben-Daten (Blutproben, Plasma, Gen-Material); zeigt die Daten im Tooltip. */
public class LabItem extends Item {

    public LabItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        lines(stack).forEach(tooltip);
    }

    /** Tooltip-Zeilen aus den Proben-Daten (auch für die Zentrifugen-GUI). */
    public static List<Component> lines(ItemStack stack) {
        SampleInfo s = SampleData.read(stack);
        List<Component> out = new ArrayList<>();
        ChatFormatting g = ChatFormatting.GRAY;
        if (!s.pathogen.isEmpty()) {
            Component p = Component.translatable("pathogen.genesis." + s.pathogen);
            out.add((s.stage > 0 ? Component.translatable("tooltip.genesis.pathogen_stage", p, s.stage)
                    : Component.translatable("tooltip.genesis.pathogen", p)).withStyle(ChatFormatting.RED));
        } else if ("blood_sample_player".equals(SampleData.path(stack)) && !s.source.isEmpty()) {
            out.add(Component.translatable("tooltip.genesis.healthy").withStyle(ChatFormatting.GREEN));
        }
        if (!s.mob.isEmpty()) {
            String[] id = s.mob.split(":", 2);
            out.add(Component.translatable("tooltip.genesis.mob", Component.translatable("entity." + id[0] + "." + (id.length > 1 ? id[1] : id[0]))).withStyle(g));
        } else if (!s.source.isEmpty()) {
            out.add(Component.translatable("tooltip.genesis.donor", s.source).withStyle(g));
        }
        for (String gene : com.victoriamangles.genesis.core.LabRecipes.genes(s))
            out.add(Component.translatable("tooltip.genesis.gene", Component.translatable("gene.genesis." + gene)).withStyle(ChatFormatting.AQUA));
        if (s.purity >= 0) out.add(Component.translatable("tooltip.genesis.purity", s.purity).withStyle(s.purity >= 90 ? ChatFormatting.GOLD : g));
        if (s.cryo) out.add(Component.translatable("tooltip.genesis.cryo").withStyle(ChatFormatting.BLUE));
        return out;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Labor-Item mit Daten-Tooltip (26.3)
 */
