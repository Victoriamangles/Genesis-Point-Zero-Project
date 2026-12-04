package com.victoriamangles.genesis.client;

import com.victoriamangles.genesis.core.GenesisIds;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.Set;

/** Forschungsstand für den Kodex: liest die Fortschritte {@code genesis:research/...} des Spielers. */
final class ResearchPage {

    private ResearchPage() {}

    private static final String[] STEPS = {"root", "steel", "galenica", "centrifuge", "plasma", "incubator", "serum", "vaccine", "diagnosis", "scanner", "analyser", "profile", "breeder", "gene"};

    static Component text() {
        Set<String> done = done();
        MutableComponent text = Component.empty();
        String next = null;
        for (String step : STEPS) {
            boolean has = done.contains(step);
            if (!has && next == null) next = step;
            text.append(Component.literal(has ? "\u2714 " : "\u25cb ").withStyle(has ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("advancements.genesis.research." + step + ".title")).append("\n");
        }
        text.append("\n");
        if (next == null) return text.append(Component.translatable("kodex.genesis.research.done"));
        return text.append(Component.translatable("kodex.genesis.research.next")).append(" ")
                .append(Component.translatable("advancements.genesis.research." + next + ".desc"));
    }

    /** Beim Anmelden eines Zuhörers meldet das Spiel alle bekannten Fortschritte einmal. */
    private static Set<String> done() {
        Set<String> done = new HashSet<>();
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return done;
        ClientAdvancements advancements = connection.getAdvancements();
        advancements.setListener(new ClientAdvancements.Listener() {
            @Override public void onUpdateAdvancementProgress(Advancement a, AdvancementProgress progress) {
                ResourceLocation id = a.getId();
                if (id.getNamespace().equals(GenesisIds.MODID) && id.getPath().startsWith("research/") && progress.isDone())
                    done.add(id.getPath().substring("research/".length()));
            }
            @Override public void onSelectedTabChanged(Advancement a) {}
            @Override public void onAddAdvancementRoot(Advancement a) {}
            @Override public void onRemoveAdvancementRoot(Advancement a) {}
            @Override public void onAddAdvancementTask(Advancement a) {}
            @Override public void onRemoveAdvancementTask(Advancement a) {}
            @Override public void onAdvancementsCleared() {}
        });
        advancements.setListener(null);
        return done;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Forschungsstand-Seite des Genesis Kodex (1.20.1)
 */
