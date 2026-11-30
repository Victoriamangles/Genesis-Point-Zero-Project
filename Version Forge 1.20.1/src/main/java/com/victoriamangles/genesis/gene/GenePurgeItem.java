package com.victoriamangles.genesis.gene;

import com.victoriamangles.genesis.core.GeneticsEnums.RemoveReason;
import com.victoriamangles.genesislib.IGene;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Gen-Löscher (plasmid_syringe_purge, bestätigt 27.11.): entfernt bei Rechtsklick das zuletzt injizierte Gen
 * und wird dabei verbraucht. Ohne aktive Gene passiert nichts.
 */
public class GenePurgeItem extends Item {

    public GenePurgeItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        IGene removed = GeneManager.removeLatest(sp, RemoveReason.DNA_CLEANSE);
        if (removed == null) {
            sp.sendSystemMessage(Component.translatable("message.genesis.gene.none"));
            return InteractionResultHolder.fail(stack);
        }
        sp.sendSystemMessage(Component.translatable("message.genesis.gene.removed", removed.getDisplayName()));
        level.playSound(null, sp.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1f, 1f);
        if (!sp.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Item Gen-Löscher – entfernt das zuletzt injizierte Gen (1.20.1)
 */
