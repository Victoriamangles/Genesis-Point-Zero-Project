package com.victoriamangles.genesis.pathogen;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Patientenakte: Rechtsklick auf ein Wesen notiert Tag, Temperatur und (bei Menschen) den angegebenen Kontakt,
 * Rechtsklick in die Luft liest die Akte. Grundlage jeder Infektionsketten-Ermittlung.
 */
public class PatientFileItem extends Item {

    private static final String ENTRIES = "genesis_entries";

    public PatientFileItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) {
            ListTag list = stack.getOrCreateTag().getList(ENTRIES, Tag.TAG_STRING);
            p.sendSystemMessage(Component.translatable("message.genesis.file.head", list.size()).withStyle(ChatFormatting.AQUA));
            for (int i = 0; i < list.size(); i++) {
                Component c = Component.Serializer.fromJson(list.getString(i));
                if (c != null) p.sendSystemMessage(c);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player instanceof ServerPlayer p) record(p, target, player.getItemInHand(hand));
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    private void record(ServerPlayer user, LivingEntity target, ItemStack stack) {
        boolean speaks = target instanceof Player || target instanceof Villager;
        String contact = speaks ? Records.contact(target) : "";
        Component line = Component.translatable("message.genesis.file.entry", user.level().getDayTime() / 24000 + 1, target.getDisplayName(),
                ThermometerItem.reading(target).getString(),
                contact.isEmpty() ? "?" : contact);

        CompoundTag tag = stack.getOrCreateTag();
        ListTag list = tag.getList(ENTRIES, Tag.TAG_STRING);
        list.add(StringTag.valueOf(Component.Serializer.toJson(line)));
        while (list.size() > 20) list.remove(0);
        tag.put(ENTRIES, list);
        user.sendSystemMessage(Component.translatable("message.genesis.file.saved", target.getDisplayName()));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Patientenakte (1.20.1)
 */
