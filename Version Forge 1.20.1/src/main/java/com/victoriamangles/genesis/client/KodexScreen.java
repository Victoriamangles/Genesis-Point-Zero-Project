package com.victoriamangles.genesis.client;

import net.minecraft.client.resources.language.I18n;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.GeneDefinitions;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IGene;
import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FormattedCharSequence;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Buch-Oberfläche des Genesis Kodex: Kapitel aus assets/genesis/kodex/<sprache>/<buch>.json (Fallback en_us),
 * danach je eine Seite pro Erreger bzw. Gen direkt aus den Registries. Lange Seiten werden umgebrochen.
 */
public class KodexScreen extends Screen {

    private static final int W = 220, H = 190, TEXT_W = W - 24, LINES = 13;

    private record Page(Component title, List<FormattedCharSequence> lines) {}

    private final String book;
    private final List<Page> pages = new ArrayList<>();
    private int index;

    private KodexScreen(String book) {
        super(Component.translatable("item.genesis.genesis_kodex_" + book));
        this.book = book;
    }

    public static void open(String book) {
        Minecraft.getInstance().setScreen(new KodexScreen(book));
    }

    @Override
    protected void init() {
        pages.clear();
        chapters();
        add(Component.translatable("kodex.genesis.research.title"), ResearchPage.text());
        if (book.equals("dna")) for (IGene g : GenesisRegistries.GENES.values()) gene(g.getId());
        else for (IPathogen p : GenesisRegistries.PATHOGENS.values()) pathogen(p.getId());
        index = Math.max(0, Math.min(index, pages.size() - 1));
        int x = (width - W) / 2, y = (height - H) / 2;
        addRenderableWidget(LabGui.button(x + 8, y + H - 22, 24, Component.literal("<"), 0xFFC4A45A, b -> turn(-1)));
        addRenderableWidget(LabGui.button(x + W - 32, y + H - 22, 24, Component.literal(">"), 0xFFC4A45A, b -> turn(1)));
    }

    private void turn(int d) {
        index = Math.max(0, Math.min(pages.size() - 1, index + d));
    }

    private void add(Component title, Component text) {
        List<FormattedCharSequence> all = font.split(text, TEXT_W);
        for (int i = 0; i == 0 || i < all.size(); i += LINES)
            pages.add(new Page(title, all.subList(i, Math.min(all.size(), i + LINES))));
    }

    private void chapters() {
        String lang = minecraft.getLanguageManager().getSelected();
        Optional<Resource> res = find(lang);
        if (res.isEmpty()) res = find("en_us");
        if (res.isEmpty()) return;
        try (Reader r = res.get().openAsReader()) {
            for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("pages")) {
                JsonObject o = e.getAsJsonObject();
                add(Component.literal(o.get("title").getAsString()), Component.literal(o.get("text").getAsString()));
            }
        } catch (Exception ex) {
            GenesisMod.LOGGER.warn("Kodex-Kapitel {} nicht lesbar", book, ex);
        }
    }

    private Optional<Resource> find(String lang) {
        return minecraft.getResourceManager().getResource(
                ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "kodex/" + lang + "/" + book + ".json"));
    }

    private void gene(ResourceLocation id) {
        MutableComponent text = Component.empty();
        for (GeneDefinitions.Def d : GeneDefinitions.LAUNCH) {
            if (!d.path().equals(id.getPath()) || !id.getNamespace().equals(GenesisIds.MODID)) continue;
            text.append(Component.translatable("kodex.genesis.rarity",
                    Component.translatable("kodex.genesis.rarity." + d.rarity().name().toLowerCase(Locale.ROOT)))).append("\n");
            String src = d.vanillaSource();
            text.append(Component.translatable("kodex.genesis.source", src.contains(":")
                    ? Component.translatable("entity." + src.replace(':', '.'))
                    : Component.translatable("kodex.genesis.synthetic"))).append("\n\n");
        }
        text.append(Component.translatable("kodex." + id.getNamespace() + ".gene." + id.getPath()));
        for (String part : new String[]{"model", "interaction"}) { // optional, addons may omit
            String key = "kodex." + id.getNamespace() + "." + part + "." + id.getPath();
            if (I18n.exists(key)) text.append("\n\n").append(Component.translatable("kodex.genesis." + part, Component.translatable(key)));
        }
        add(Component.translatable("gene." + id.getNamespace() + "." + id.getPath()), text);
    }

    private void pathogen(ResourceLocation id) {
        add(Component.translatable("pathogen." + id.getNamespace() + "." + id.getPath()),
                Component.translatable("kodex." + id.getNamespace() + ".pathogen." + id.getPath()));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        int x = (width - W) / 2, y = (height - H) / 2;
        LabGui.texture(g, "kodex_" + book, x, y, W, H);
        if (!pages.isEmpty()) {
            Page p = pages.get(index);
            g.drawString(font, p.title(), x + 12, y + 9, 0xFF3C1E14, false);
            for (int i = 0; i < p.lines().size(); i++) g.drawString(font, p.lines().get(i), x + 12, y + 28 + i * 10, 0xFF32281E, false);
            { String n = (index + 1) + " / " + pages.size(); g.drawString(font, n, x + (W - font.width(n)) / 2, y + H - 18, 0xFF5A4630, false); }
        }
        super.render(g, mx, my, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Buch-Oberfläche des Genesis Kodex (1.20.1)
 */
