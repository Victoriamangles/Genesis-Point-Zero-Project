package com.victoriamangles.genesis.lab;

import com.victoriamangles.genesis.core.SampleInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Labor-Item mit Proben-Daten (Blutproben, Plasma, Gen-Material); zeigt die Daten im Tooltip. */
public class LabItem extends Item {

    public LabItem(Properties props) {
        super(props);
    }

    /** Ein Antibiogramm liest man mit bloßem Auge ab. */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!"antibiogram_result".equals(SampleData.path(stack))) return super.use(level, player, hand);
        if (level.isClientSide) {
            ItemStack copy = stack.copy();
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.victoriamangles.genesis.client.MicroscopeScreen.openPlate(copy));
        }
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.addAll(lines(stack));
    }

    /** Tooltip-Zeilen aus den Proben-Daten (auch für die Zentrifugen-GUI). */
    public static List<Component> lines(ItemStack stack) {
        SampleInfo s = SampleData.read(stack);
        List<Component> out = new ArrayList<>();
        ChatFormatting g = ChatFormatting.GRAY;
        String path = SampleData.path(stack);
        boolean raw = path != null && (path.startsWith("blood_sample") || java.util.Set.of("blood_smear", "blood_culture", "culture_grown", "gram_slide", "antibiogram_plate", "antibiogram_result", "swab_sample", "stool_sample", "stool_slide").contains(path));
        if (raw) {
            // erst die Untersuchung zeigt, was in der Probe steckt
        } else if (!s.pathogen.isEmpty()) {
            Component p = Component.translatable("pathogen.genesis." + s.pathogen);
            out.add((s.stage > 0 ? Component.translatable("tooltip.genesis.pathogen_stage", p, s.stage)
                    : Component.translatable("tooltip.genesis.pathogen", p)).withStyle(ChatFormatting.RED));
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
 * description: Labor-Item mit Daten-Tooltip (1.20.1)
 */
