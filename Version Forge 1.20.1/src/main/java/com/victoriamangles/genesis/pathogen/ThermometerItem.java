package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.core.GenesisMath;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.AbstractGolem;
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
            else sp.sendSystemMessage(Component.translatable("message.genesis.thermometer", target.getDisplayName(), reading(target)));
        }
        return InteractionResult.SUCCESS;
    }

    /** Text mit Farbe: grün normal, gelb erhöht, rot hohes Fieber, blau zu kalt. */
    public static Component reading(ServerPlayer target) {
        GenesisPlayerData d = PlayerDataEvents.get(target);
        return text(d == null ? GenesisMath.NORMAL_TEMP : d.bodyTemperature, 35.5f, 37.4f);
    }

    /** Jedes Wesen: Spieler mit eigenem Wert, sonst Normalbereich der Art bzw. Umgebungstemperatur. */
    public static Component reading(LivingEntity e) {
        if (e instanceof ServerPlayer p) return reading(p);
        String type = EntityType.getKey(e.getType()).getPath();
        // Ohne eigene Körperwärme: Untote, Golems, Wechselwarme und Fische nehmen die Umgebung an
        float ambient = Math.max(-10f, Math.min(42f, e.level().getBiome(e.blockPosition()).value().getBaseTemperature() * 20f));
        if (e.isInWater()) ambient = Math.min(ambient, 20f);
        if (e instanceof AbstractGolem) return text(ambient - 2f, -20f, 45f); // Metall bzw. Schnee: kühl
        switch (type) {
            case "blaze", "magma_cube" -> { return text(180f, 100f, 300f); }
            case "strider" -> { return text(60f, 50f, 70f); }
            case "frog", "tadpole", "turtle", "axolotl", "slime" -> { return text(ambient, -20f, 45f); }
            default -> {}
        }
        boolean coldBlooded = e.getMobType() == MobType.UNDEAD || e.getMobType() == MobType.ARTHROPOD && !type.equals("bee")
                || e.getMobType() == MobType.WATER && !type.equals("dolphin");
        if (coldBlooded) return text(ambient, -20f, 45f);
        // Normalwerte (Mitte, Untergrenze, Obergrenze) nach tiermedizinischen Richtwerten
        float[] n = switch (type) {
            case "chicken", "parrot" -> new float[]{41.2f, 40.6f, 41.9f};
            case "bat" -> new float[]{37.0f, 35.0f, 39.0f};
            case "bee" -> new float[]{35.0f, 32.0f, 38.0f};
            case "pig" -> new float[]{39.2f, 38.7f, 39.8f};
            case "sheep" -> new float[]{39.1f, 38.5f, 39.9f};
            case "goat" -> new float[]{39.3f, 38.5f, 40.0f};
            case "rabbit" -> new float[]{39.2f, 38.5f, 40.0f};
            case "cow", "mooshroom" -> new float[]{38.6f, 38.0f, 39.3f};
            case "wolf" -> new float[]{38.6f, 38.0f, 39.2f};
            case "cat", "ocelot", "fox" -> new float[]{38.6f, 38.0f, 39.2f};
            case "horse", "mule" -> new float[]{37.8f, 37.2f, 38.5f};
            case "donkey" -> new float[]{37.1f, 36.2f, 37.8f};
            case "llama", "trader_llama" -> new float[]{38.0f, 37.2f, 38.9f};
            case "camel" -> new float[]{37.0f, 36.0f, 38.6f};
            case "dolphin" -> new float[]{36.8f, 36.0f, 37.5f};
            case "panda", "polar_bear" -> new float[]{37.2f, 36.5f, 38.0f};
            default -> new float[]{GenesisMath.NORMAL_TEMP, 35.5f, 37.4f};
        };
        return text(n[0] + fever(e), n[1], n[2]);
    }

    /** Fieber nach Krankheitsstufe; Inkubation und Leiden ohne Fieber (Läuse, Hautpilz, Würmer …) bleiben normal. */
    private static float fever(LivingEntity e) {
        CompoundTag sick = e.getPersistentData().getCompound("genesis_pathogens");
        int stage = 0;
        for (String id : sick.getAllKeys())
            if (!NO_FEVER.contains(id.substring(id.indexOf(':') + 1))) stage = Math.max(stage, PathogenManager.read(sick.getCompound(id)).stage);
        return stage == 0 ? 0f : Math.min(3f, 0.8f + 0.5f * stage);
    }

    private static final java.util.Set<String> NO_FEVER = java.util.Set.of("herpes", "common_cold", "head_lice", "athletes_foot",
            "ringworm", "candidiasis", "tapeworm", "ascariasis", "hookworm", "river_blindness", "sporotrichosis", "trachoma",
            "leprosy", "botulism", "cholera", "hepatitis_c");

    /** Farbe nach dem Normalbereich: bis 1,3 °C darüber gelb, mehr rot. */
    private static Component text(float t, float low, float high) {
        float v = GenesisMath.round1(t);
        ChatFormatting c = v < low ? ChatFormatting.AQUA : v <= high + 0.05f ? ChatFormatting.GREEN
                : v <= high + 1.3f ? ChatFormatting.YELLOW : ChatFormatting.RED;
        return Component.literal(String.format(Locale.ROOT, "%.1f °C", v)).withStyle(c);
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
