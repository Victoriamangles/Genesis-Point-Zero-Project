package com.victoriamangles.genesis.gene;

import com.victoriamangles.genesis.core.LabRecipes;
import com.victoriamangles.genesis.lab.LabItem;
import com.victoriamangles.genesis.lab.SampleData;
import com.victoriamangles.genesislib.IGene;
import com.victoriamangles.genesislib.GenesisRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Gen-Spritze (1.4): Launch-Gen-Items {@code gene_<name>} und die allgemeine {@code plasmid_syringe_filled}
 * (Gen-IDs in den Daten, Kombi-Spritzen mit mehreren Genen). Rechtsklick injiziert; verbraucht, wenn mindestens ein Gen wirkt.
 */
public class GeneSyringeItem extends LabItem {

    public GeneSyringeItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        List<String> ids = LabRecipes.genes(SampleData.path(stack), SampleData.read(stack));
        boolean any = false;
        for (String id : ids) {
            IGene g = GenesisRegistries.gene(id);
            if (g == null) {
                sp.sendSystemMessage(Component.translatable("message.genesis.cmd.unknown_gene", id));
                continue;
            }
            any |= GeneManager.apply(sp, g) == GeneManager.Result.SUCCESS;
        }
        if (!any) return InteractionResultHolder.fail(stack);
        level.playSound(null, sp.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1f, 1.4f);
        if (!sp.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Gen-Spritze – injiziert Launch-Gene und Kombi-Spritzen (1.20.1)
 */
