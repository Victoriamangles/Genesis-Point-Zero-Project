package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.Consent;
import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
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

/**
 * Medikamente (2.1): Rechtsklick wirkt auf einen selbst, Rechtsklick auf einen Spieler wirkt auf ihn.
 * Impfung 12 h Corona-Schutz, Medi Kit +5 Herzen + Symptome 5 Min. aus + heilt „Infiziert“ 1–4,
 * Corona-Medikament heilt Corona 1–4, Spezial-Heilmittel 30 % auf der letzten Stufe, Fiebersenker 5 Min. −1,5 °C.
 */
public class MedicineItem extends Item {

    public enum Kind { VACCINE, MEDKIT, CURE_CORONA, CURE_SPECIAL, ANTIPYRETIC, SOAP, DRUG }

    private final Kind kind;

    public MedicineItem(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
    }

    /** Art zum Item-Pfad oder null. */
    public static Kind kindOf(String id) {
        return switch (id) {
            case "vaccine" -> Kind.VACCINE;
            case "medkit_normal" -> Kind.MEDKIT;
            case "cure_corona" -> Kind.CURE_CORONA;
            case "cure_special" -> Kind.CURE_SPECIAL;
            case "antibiotic", "antiviral", "antimycotic", "antiparasitic" -> Kind.DRUG;
            case "antipyretic" -> Kind.ANTIPYRETIC;
            case "soap" -> Kind.SOAP;
            default -> null;
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        return apply(sp, sp, stack) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(target instanceof ServerPlayer tp)) return InteractionResult.PASS;
        return apply(sp, tp, player.getItemInHand(hand)) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    /** Wendet das Mittel an. Liefert true, wenn es verbraucht wurde. */
    private boolean apply(ServerPlayer user, ServerPlayer target, ItemStack stack) {
        GenesisPlayerData d = PlayerDataEvents.get(target);
        if (d == null) return false;
        long now = target.level().getGameTime();
        boolean other = user != target;
        Component who = target.getDisplayName();
        switch (kind) {
            case VACCINE -> {
                // Zustimmung (Config): Schleichen oder Zustimmung im Chat
                if (other && GenesisConfig.VACCINE_CONSENT.get() && !Consent.check(user, target, "vaccine")) return false;
                d.vaccineExpiry = now + GenesisConfig.VACCINE_DURATION.get();
                say(user, target, "message.genesis.medicine.vaccinated");
            }
            case MEDKIT -> {
                target.heal(10f);
                d.symptomsSuppressedExpiry = now + GenesisConfig.MEDKIT_SUPPRESS_DURATION.get();
                int healed = PathogenManager.applyCure(target, stack);
                say(user, target, healed > 0 ? "message.genesis.medicine.medkit_cured" : "message.genesis.medicine.medkit");
            }
            case CURE_CORONA, CURE_SPECIAL, DRUG -> {
                int healed = PathogenManager.applyCure(target, stack);
                if (healed < 0 && "antibiotic".equals(com.victoriamangles.genesis.lab.SampleData.path(stack))) {
                    // unnötig geschluckt: wirkt nicht gegen Viren und fördert Resistenzen
                    PreventionItem.misuse(target);
                    user.sendSystemMessage(Component.translatable("message.genesis.antibiotic_misuse"));
                    healed = 0;
                } else if (healed < 0) {
                    user.sendSystemMessage(Component.translatable(kind == Kind.CURE_SPECIAL
                            ? "message.genesis.medicine.special_wrong_stage" : "message.genesis.medicine.no_effect"));
                    return false;
                }
                say(user, target, healed > 0 ? "message.genesis.medicine.cured" : "message.genesis.medicine.failed");
            }
            case SOAP -> {
                // Waffe in der Nebenhand des Benutzers reinigen, sonst 5 Min. Händedesinfektion (2.1)
                if (Contamination.contaminated(user.getOffhandItem())) {
                    Contamination.clean(user.getOffhandItem());
                    user.sendSystemMessage(Component.translatable("message.genesis.soap.cleaned"));
                } else {
                    d.disinfectionExpiry = now + 6000;
                    say(user, target, "message.genesis.soap.disinfected");
                }
            }
            case ANTIPYRETIC -> {
                d.antipyreticExpiry = now + GenesisConfig.ANTIPYRETIC_DURATION.get();
                say(user, target, "message.genesis.medicine.antipyretic");
            }
        }
        target.level().playSound(null, target.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.8f, 1.3f);
        if (!user.getAbilities().instabuild) stack.shrink(1);
        return true;
    }

    private static void say(ServerPlayer user, ServerPlayer target, String key) {
        target.sendSystemMessage(Component.translatable(key));
        if (user != target) user.sendSystemMessage(Component.translatable("message.genesis.medicine.applied_to", target.getDisplayName()));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Impfung, Medi Kit, Corona-Medikament, Spezial-Heilmittel, Fiebersenker (1.20.1)
 */
