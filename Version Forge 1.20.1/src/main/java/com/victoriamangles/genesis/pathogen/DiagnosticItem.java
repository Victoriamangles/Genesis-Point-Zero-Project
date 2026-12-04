package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Diagnose: Der Schnelltest sagt nur positiv oder negativ und übersieht frische Ansteckungen (Inkubation, wie beim
 * echten Antigentest). Der Scanner nennt jeden Erreger mit Stufe und bleibt erhalten.
 */
public class DiagnosticItem extends Item {

    private final boolean scanner;

    public DiagnosticItem(Properties props, boolean scanner) {
        super(props);
        this.scanner = scanner;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer user) examine(user, user, stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player instanceof ServerPlayer user) examine(user, target, player.getItemInHand(hand));
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    /** Erreger-ID → Stufe (0 = Inkubation). */
    private static Map<String, Integer> findings(LivingEntity e) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (e instanceof Player p) {
            GenesisPlayerData d = PlayerDataEvents.get(p);
            if (d != null) d.activePathogens.forEach((id, tag) -> out.put(id, PathogenManager.read(tag).stage));
        } else {
            CompoundTag root = e.getPersistentData().getCompound("genesis_pathogens");
            for (String id : root.getAllKeys()) out.put(id, PathogenManager.read(root.getCompound(id)).stage);
        }
        return out;
    }

    private void examine(ServerPlayer user, LivingEntity target, ItemStack stack) {
        if (user.getCooldowns().isOnCooldown(this)) return;
        user.getCooldowns().addCooldown(this, 40);
        Map<String, Integer> found = findings(target);
        if (scanner) {
            user.sendSystemMessage(Component.translatable("message.genesis.scan.head", target.getDisplayName()).withStyle(ChatFormatting.AQUA));
            if (target instanceof ServerPlayer p) user.sendSystemMessage(Component.translatable("message.genesis.thermometer", p.getDisplayName(), ThermometerItem.reading(p)));
            if (found.isEmpty()) user.sendSystemMessage(Component.translatable("message.genesis.scan.clean").withStyle(ChatFormatting.GREEN));
            found.forEach((id, stage) -> {
                Component name = Component.translatable("pathogen." + id.replace(':', '.'));
                user.sendSystemMessage((stage == 0 ? Component.translatable("message.genesis.scan.incubating", name)
                        : Component.translatable("message.genesis.scan.stage", name, stage)).withStyle(ChatFormatting.GOLD));
                if (target instanceof Player p) {
                    GenesisPlayerData d = PlayerDataEvents.get(p);
                    CompoundTag tag = d == null ? null : d.activePathogens.get(id);
                    String strain = tag == null ? "" : Strains.describe(Strains.read(tag));
                    if (!strain.isEmpty()) user.sendSystemMessage(Component.literal("  " + strain.trim()).withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            });
        } else {
            boolean positive = found.values().stream().anyMatch(stage -> stage > 0);
            user.sendSystemMessage(Component.translatable(positive ? "message.genesis.test.positive" : "message.genesis.test.negative",
                    target.getDisplayName()).withStyle(positive ? ChatFormatting.RED : ChatFormatting.GREEN));
            if (!user.isCreative()) stack.shrink(1);
        }
        user.level().playSound(null, user.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.get(), SoundSource.PLAYERS, 0.5f, scanner ? 1.6f : 1.2f);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Schnelltest und Diagnose-Scanner (1.20.1)
 */
