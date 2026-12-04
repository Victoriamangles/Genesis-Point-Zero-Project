package com.victoriamangles.genesis.pathogen;

import net.minecraft.nbt.CompoundTag;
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
 * Vorbeugen statt heilen: Insektenschutz (10 Minuten gegen Mücken und Zecken) und Mehrfach-Impfstoffe
 * (12 Stunden Spielzeit gegen alle impfbaren Viren bzw. Bakterien). Der Schutz bleibt auch nach dem Tod.
 */
public class PreventionItem extends Item {

    private static final String REPELLENT = "genesis_repellent", VACCINE = "genesis_vaccine_";
    private static final long REPELLENT_TICKS = 12000, VACCINE_TICKS = 864000;

    private final String id;

    public PreventionItem(Properties props, String id) {
        super(props);
        this.id = id;
    }

    private static CompoundTag data(Player p) {
        CompoundTag root = p.getPersistentData();
        CompoundTag t = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, t);
        return t;
    }

    static boolean repelled(Player p) {
        return data(p).getLong(REPELLENT) > p.level().getGameTime();
    }

    /** @param kind "virus" oder "bacterium" */
    static boolean immune(Player p, String kind) {
        return data(p).getLong(VACCINE + kind) > p.level().getGameTime();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) {
            boolean spray = id.equals("insect_repellent");
            long until = level.getGameTime() + (spray ? REPELLENT_TICKS : VACCINE_TICKS);
            data(p).putLong(spray ? REPELLENT : VACCINE + (id.equals("vaccine_viral") ? "virus" : "bacterium"), until);
            p.sendSystemMessage(Component.translatable("message.genesis.prevention." + id));
            level.playSound(null, p.blockPosition(), spray ? SoundEvents.BOTTLE_EMPTY : SoundEvents.BEE_STING, SoundSource.PLAYERS, 0.8f, 1.2f);
            p.getCooldowns().addCooldown(this, 20);
            if (!p.isCreative()) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Insektenschutz und Mehrfach-Impfstoffe (1.20.1)
 */
