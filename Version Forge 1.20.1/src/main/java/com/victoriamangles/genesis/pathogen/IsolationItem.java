package com.victoriamangles.genesis.pathogen;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Isolationsschild: ein isoliertes Wesen steckt andere nicht mehr über die Luft an. Erneuter Klick hebt auf. */
public class IsolationItem extends Item {

    public static final String KEY = "genesis_isolated";

    public IsolationItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player instanceof ServerPlayer p && !(target instanceof Player)) {
            boolean now = !target.getPersistentData().getBoolean(KEY);
            target.getPersistentData().putBoolean(KEY, now);
            target.setGlowingTag(now);
            p.sendSystemMessage(Component.translatable(now ? "message.genesis.isolation.on" : "message.genesis.isolation.off", target.getDisplayName()));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Isolation Erkrankter (1.20.1)
 */
