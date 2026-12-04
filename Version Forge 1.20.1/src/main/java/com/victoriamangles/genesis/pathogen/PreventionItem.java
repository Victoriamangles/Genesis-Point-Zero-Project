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

    static boolean filtered(Player p) {
        return data(p).getLong("genesis_water_filter") > p.level().getGameTime();
    }

    static boolean disinfected(Player p) {
        return data(p).getLong("genesis_antiseptic") > p.level().getGameTime();
    }

    /** Fehlgebrauch von Antibiotika: jede unnötige Einnahme senkt spätere Wirkung; baut sich je Spieltag ab. */
    static int resistance(Player p) {
        CompoundTag t = data(p);
        long days = (p.level().getGameTime() - t.getLong("genesis_resistance_time")) / 24000;
        return (int) Math.max(0, t.getInt("genesis_resistance") - days);
    }

    static void misuse(Player p) {
        int level = Math.min(4, resistance(p) + 1);
        data(p).putInt("genesis_resistance", level);
        data(p).putLong("genesis_resistance_time", p.level().getGameTime());
    }

    /** Bleibende Immunität nach durchgemachter Krankheit. */
    static boolean remembers(Player p, String id) {
        return data(p).getBoolean("genesis_immune_" + id);
    }

    static void remember(Player p, String id) {
        data(p).putBoolean("genesis_immune_" + id, true);
    }

    /** @param kind "virus" oder "bacterium" */
    static boolean immune(Player p, String kind) {
        return data(p).getLong(VACCINE + kind) > p.level().getGameTime();
    }

    private InteractionResultHolder<ItemStack> done(Level level, ServerPlayer p, ItemStack stack) {
        p.sendSystemMessage(Component.translatable("message.genesis.prevention." + id));
        level.playSound(null, p.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.8f, 1.2f);
        p.getCooldowns().addCooldown(this, 20);
        if (!p.isCreative()) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) {
            if (id.equals("oral_rehydration")) {
                // ersetzt Flüssigkeit und Salze: lindert, heilt aber nicht
                var d = com.victoriamangles.genesis.player.PlayerDataEvents.get(p);
                if (d != null) d.symptomsSuppressedExpiry = level.getGameTime() + 6000;
                p.getFoodData().eat(2, 0.5f);
                p.removeEffect(net.minecraft.world.effect.MobEffects.CONFUSION);
                p.removeEffect(net.minecraft.world.effect.MobEffects.HUNGER);
                return done(level, p, stack);
            }
            if (id.equals("wound_antiseptic") || id.equals("water_filter")) {
                data(p).putLong(id.equals("water_filter") ? "genesis_water_filter" : "genesis_antiseptic", level.getGameTime() + 12000);
                return done(level, p, stack);
            }
            // Impfung nach dem Biss bzw. der Verletzung wirkt, solange noch keine Zeichen da sind
            if (id.startsWith("vaccine_")) for (String late : new String[]{"genesis:rabies", "genesis:tetanus"}) {
                boolean matches = late.endsWith("rabies") == id.equals("vaccine_viral");
                if (matches && PathogenManager.stage(p, late) == 0 && PathogenManager.cure(p, late))
                    p.sendSystemMessage(Component.translatable("message.genesis.prevention.post_exposure"));
            }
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
