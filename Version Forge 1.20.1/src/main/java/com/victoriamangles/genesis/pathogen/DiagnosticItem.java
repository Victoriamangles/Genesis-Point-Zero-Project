package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.core.Diagnostics;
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
 * Antigen-Schnelltest (nur für Erreger, für die es ihn wirklich gibt, in der Inkubation negativ)
 * und Vitalzeichen-Monitor (Temperatur, Puls, Zustand, keine Diagnose).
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
            // Vitalzeichen: sagt, wie es dem Patienten geht, aber nicht, woran er leidet
            boolean ill = found.values().stream().anyMatch(stage -> stage > 0);
            user.sendSystemMessage(Component.translatable("message.genesis.scan.head", target.getDisplayName()).withStyle(ChatFormatting.AQUA));
            user.sendSystemMessage(Component.translatable("message.genesis.thermometer", target.getDisplayName(), ThermometerItem.reading(target)));
            int pulse = (int) (target.getHealth() < target.getMaxHealth() / 2 ? 110 : ill ? 96 : 72) + target.getRandom().nextInt(7);
            user.sendSystemMessage(Component.translatable("message.genesis.vital.pulse", pulse));
            user.sendSystemMessage(Component.translatable(ill ? "message.genesis.vital.ill" : "message.genesis.vital.fine")
                    .withStyle(ill ? ChatFormatting.GOLD : ChatFormatting.GREEN));
        } else {
            String hit = found.entrySet().stream().filter(f -> f.getValue() > 0 && Diagnostics.RAPID.contains(Diagnostics.bare(f.getKey())))
                    .map(f -> Diagnostics.bare(f.getKey())).findFirst().orElse(null);
            user.sendSystemMessage(hit != null
                    ? Component.translatable("message.genesis.test.positive_for", target.getDisplayName(), Component.translatable("pathogen.genesis." + hit)).withStyle(ChatFormatting.RED)
                    : Component.translatable("message.genesis.test.negative", target.getDisplayName()).withStyle(ChatFormatting.GREEN));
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
