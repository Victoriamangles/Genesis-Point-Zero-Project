package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.core.GenesisMath;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** Fiebermessgerät (2.1): zeigt die Körpertemperatur von sich oder einem anderen Spieler. Kein Verbrauch. */
public class ThermometerItem extends Item {

    public ThermometerItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) show(sp, sp);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof ServerPlayer tp)) return InteractionResult.PASS;
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) show(sp, tp);
        return InteractionResult.SUCCESS;
    }

    /** Text mit Farbe: grün normal, gelb erhöht, rot hohes Fieber. */
    public static Component reading(ServerPlayer target) {
        GenesisPlayerData d = PlayerDataEvents.get(target);
        float t = d == null ? GenesisMath.NORMAL_TEMP : d.bodyTemperature;
        ChatFormatting c = t < 37.5f ? ChatFormatting.GREEN : t < 39.0f ? ChatFormatting.YELLOW : ChatFormatting.RED;
        return Component.literal(String.format(Locale.ROOT, "%.1f °C", GenesisMath.round1(t))).withStyle(c);
    }

    private static void show(ServerPlayer user, ServerPlayer target) {
        user.sendSystemMessage(Component.translatable("message.genesis.thermometer", target.getDisplayName(), reading(target)));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Fiebermessgerät (1.20.1)
 */
