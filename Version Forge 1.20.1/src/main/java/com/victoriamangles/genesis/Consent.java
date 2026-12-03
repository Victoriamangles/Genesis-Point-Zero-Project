package com.victoriamangles.genesis;

import com.victoriamangles.genesis.core.ConsentRules;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Chat consent: sneaking still counts, otherwise the target clicks the request or types /genesisconsent. */
public final class Consent {

    private Consent() {}

    public static boolean check(ServerPlayer user, ServerPlayer target, String kind) {
        long now = target.level().getGameTime();
        if (target.isShiftKeyDown() || ConsentRules.consume(target.getUUID(), user.getUUID(), kind, now)) return true;
        ConsentRules.request(target.getUUID(), user.getUUID(), kind, now);
        user.sendSystemMessage(Component.translatable("message.genesis.medicine.consent", target.getDisplayName()));
        target.sendSystemMessage(Component.translatable("message.genesis.consent." + kind, user.getDisplayName()).append(" ")
                .append(Component.translatable("message.genesis.consent.accept").withStyle(s -> s.withColor(ChatFormatting.GREEN)
                        .withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/genesisconsent")))));
        return false;
    }

    /** Own command without permission level: every player may accept. */
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("genesisconsent").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            boolean ok = ConsentRules.accept(p.getUUID(), p.level().getGameTime()) != null;
            p.sendSystemMessage(Component.translatable(ok ? "message.genesis.consent.done" : "message.genesis.consent.none"));
            return ok ? 1 : 0;
        }));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Zustimmung per Chat
 */
