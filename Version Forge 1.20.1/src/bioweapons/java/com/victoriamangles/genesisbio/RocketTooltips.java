package com.victoriamangles.genesisbio;

import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IPathogen;
import com.victoriamangles.genesislib.warhead.WarheadPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

final class RocketTooltips {

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        WarheadPayload payload = GenesisRegistries.payloadByRocket(event.getItemStack());
        if (payload == null) return;
        IPathogen pathogen = GenesisRegistries.pathogen(payload.pathogen());
        if (pathogen != null) {
            event.getToolTip().add(Component.translatable("tooltip.genesis.pathogen", pathogen.getDisplayName())
                    .withStyle(ChatFormatting.RED));
        }
        int powder = Yield.powder(event.getItemStack());
        event.getToolTip().add(Component.translatable("tooltip.gpz_bioweapons.yield", powder,
                String.format(java.util.Locale.GERMANY, "%,.0f", Yield.strength(powder)))
                .withStyle(powder >= Yield.NUCLEAR ? ChatFormatting.GOLD : ChatFormatting.GRAY));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Tooltip: Sprengladung und Erreger an Raketen
 */
