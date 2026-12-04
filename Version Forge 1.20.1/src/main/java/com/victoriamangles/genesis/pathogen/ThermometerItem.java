package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.core.GenesisMath;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobType;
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

/** Fiebermessgerät (2.1): zeigt die Körpertemperatur von sich, Spielern, Dorfbewohnern, NPCs und Tieren. Kein Verbrauch. */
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
        if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
            if (target instanceof ServerPlayer tp) show(sp, tp);
            else sp.sendSystemMessage(Component.translatable("message.genesis.thermometer", target.getDisplayName(), reading(mobTemperature(target))));
        }
        return InteractionResult.SUCCESS;
    }

    /** Text mit Farbe: grün normal, gelb erhöht, rot hohes Fieber. */
    public static Component reading(ServerPlayer target) {
        GenesisPlayerData d = PlayerDataEvents.get(target);
        return reading(d == null ? GenesisMath.NORMAL_TEMP : d.bodyTemperature);
    }

    private static Component reading(float t) {
        ChatFormatting c = t < 37.5f ? ChatFormatting.GREEN : t < 39.0f ? ChatFormatting.YELLOW : ChatFormatting.RED;
        return Component.literal(String.format(Locale.ROOT, "%.1f °C", GenesisMath.round1(t))).withStyle(c);
    }

    /** Wesen ohne eigene Fieberwerte: Normalwert der Art, bei Krankheit mit der Stufe steigend. */
    private static float mobTemperature(LivingEntity e) {
        if (e.getMobType() == MobType.UNDEAD) return 20f;
        float temp = switch (EntityType.getKey(e.getType()).getPath()) {
            case "chicken", "parrot" -> 41.2f;
            case "pig", "sheep", "goat" -> 39.0f;
            case "cow", "mooshroom", "wolf", "cat", "ocelot", "fox", "rabbit" -> 38.6f;
            case "horse", "donkey", "mule" -> 37.8f;
            default -> GenesisMath.NORMAL_TEMP;
        };
        CompoundTag sick = e.getPersistentData().getCompound("genesis_pathogens");
        int stage = 0;
        for (String id : sick.getAllKeys()) stage = Math.max(stage, PathogenManager.read(sick.getCompound(id)).stage);
        return stage == 0 ? temp : temp + Math.min(4f, 0.8f + 0.5f * stage);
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
