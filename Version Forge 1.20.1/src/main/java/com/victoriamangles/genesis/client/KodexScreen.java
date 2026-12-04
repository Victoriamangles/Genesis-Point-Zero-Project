package com.victoriamangles.genesis.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.GeneDefinitions;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.pathogen.DataPathogen;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IGene;
import com.victoriamangles.genesislib.IPathogen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;

/**
 * Genesis Kodex: links das Kapitelregister, rechts die Einträge des Kapitels bzw. die aufgeschlagene Seite
 * mit Symbolen und Bildchen. Oben ein Suchfeld über das ganze Buch.
 */
public class KodexScreen extends Screen {

    private static final int W = 320, H = 220, SIDE = 92, ROW = 18, ROWS = 9;

    /** picture: virus, bacterium, fungus, parasite, gene oder leer */
    private record Entry(String chapter, Component title, Component text, ItemStack icon, List<ItemStack> flow, String picture, long seed) {}

    private final String book;
    private final List<Entry> entries = new ArrayList<>();
    private final List<String> chapters = new ArrayList<>();
    private String chapter = "basics";
    private Entry open;
    private int scroll;
    private EditBox search;

    private KodexScreen(String book) {
        super(Component.translatable("item.genesis.genesis_kodex_" + book));
        this.book = book;
    }

    public static void open(String book) {
        Minecraft.getInstance().setScreen(new KodexScreen(book));
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    protected void init() {
        entries.clear();
        chapters.clear();
        load();
        if (book.equals("dna")) for (IGene g : GenesisRegistries.GENES.values()) gene(g.getId());
        else for (IPathogen p : GenesisRegistries.PATHOGENS.values()) pathogen(p);
        entries.add(new Entry("progress", Component.translatable("kodex.genesis.research.title"), ResearchPage.text(), stack("minecraft:writable_book"), List.of(), "", 0));
        for (String c : new String[]{"basics", "lab", "virus", "bacterium", "fungus", "parasite", "gene", "progress"})
            if (entries.stream().anyMatch(e -> e.chapter().equals(c))) chapters.add(c);
        if (open != null) open = entries.stream().filter(e -> e.title().getString().equals(open.title().getString())).findFirst().orElse(null);
        String typed = search == null ? "" : search.getValue();
        search = new EditBox(font, left() + W - 104, top() + 8, 94, 12, Component.translatable("gui.genesis.kodex.search"));
        search.setHint(Component.translatable("gui.genesis.kodex.search"));
        search.setValue(typed);
        search.setResponder(s -> {
            scroll = 0;
            open = null;
        });
        addRenderableWidget(search);
    }

    private static ItemStack stack(String id) {
        var item = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(id.contains(":") ? id : GenesisIds.MODID + ":" + id));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private void load() {
        Optional<Resource> res = find(minecraft.getLanguageManager().getSelected());
        if (res.isEmpty()) res = find("en_us");
        if (res.isEmpty()) return;
        try (Reader r = res.get().openAsReader()) {
            for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("pages")) {
                JsonObject o = e.getAsJsonObject();
                List<ItemStack> flow = new ArrayList<>();
                if (o.has("flow")) for (JsonElement f : o.getAsJsonArray("flow")) flow.add(stack(f.getAsString()));
                entries.add(new Entry(o.has("chapter") ? o.get("chapter").getAsString() : "basics", Component.literal(o.get("title").getAsString()),
                        Component.literal(o.get("text").getAsString()), stack(o.has("icon") ? o.get("icon").getAsString() : "minecraft:paper"), flow, "", 0));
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
        for (String part : new String[]{"model", "interaction"}) { // optional, Add-ons dürfen sie weglassen
            String key = "kodex." + id.getNamespace() + "." + part + "." + id.getPath();
            if (I18n.exists(key)) text.append("\n\n").append(Component.translatable("kodex.genesis." + part, Component.translatable(key)));
        }
        entries.add(new Entry("gene", Component.translatable("gene." + id.getNamespace() + "." + id.getPath()), text,
                stack("plasmid_syringe_filled"), List.of(), "gene", id.hashCode()));
    }

    private void pathogen(IPathogen p) {
        ResourceLocation id = p.getId();
        String kind = p instanceof DataPathogen d ? d.kind() : "virus";
        String icon = switch (kind) {
            case "bacterium" -> "antibiotic";
            case "fungus" -> "antimycotic";
            case "parasite" -> "antiparasitic";
            default -> "antiviral";
        };
        entries.add(new Entry(kind, Component.translatable("pathogen." + id.getNamespace() + "." + id.getPath()),
                Component.translatable("kodex." + id.getNamespace() + ".pathogen." + id.getPath()), stack(icon), List.of(), kind, id.hashCode()));
    }

    private List<Entry> listed() {
        String q = search.getValue().trim().toLowerCase(Locale.ROOT);
        return entries.stream().filter(e -> q.isEmpty() ? e.chapter().equals(chapter) : e.title().getString().toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    /** Text der Seite: Abschnittsnamen und Stichworte vor dem Doppelpunkt werden hervorgehoben. */
    private List<FormattedCharSequence> layout(Entry e) {
        List<FormattedCharSequence> out = new ArrayList<>();
        int w = W - SIDE - 28;
        for (String line : e.text().getString().split("\n", -1)) {
            if (line.isEmpty()) {
                out.add(FormattedCharSequence.EMPTY);
                continue;
            }
            int colon = line.indexOf(": ");
            MutableComponent c;
            if (line.equals("In Wirklichkeit") || line.equals("Im Spiel") || line.equals("In reality") || line.equals("In the game"))
                c = Component.literal("▌ " + line).withStyle(s -> s.withColor(0x1F5F8B).withBold(true));
            else if (colon > 0 && colon <= 16 && !Character.isDigit(line.charAt(0)))
                c = Component.literal(line.substring(0, colon + 1)).withStyle(s -> s.withColor(0x8B2E1F).withBold(true))
                        .append(Component.literal(line.substring(colon + 1)).withStyle(s -> s.withColor(0x2E261C).withBold(false)));
            else c = Component.literal(line);
            out.addAll(font.split(c, w));
        }
        return out;
    }

    private int headHeight(Entry e) {
        return !e.flow().isEmpty() || !e.picture().isEmpty() ? 62 : 30;
    }

    private int visibleLines(Entry e) {
        return (H - 40 - headHeight(e) - 14) / 10;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int max = open == null ? listed().size() - ROWS : layout(open).size() - visibleLines(open);
        scroll = Math.max(0, Math.min(Math.max(0, max), scroll - (int) Math.signum(delta) * (open == null ? 1 : 3)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left(), y = top();
        for (int i = 0; i < chapters.size(); i++)
            if (inside(mx, my, x + 6, y + 28 + i * 22, SIDE - 8, 20)) {
                chapter = chapters.get(i);
                open = null;
                scroll = 0;
                search.setValue("");
                return click();
            }
        if (open == null) {
            List<Entry> list = listed();
            for (int i = 0; i < ROWS && scroll + i < list.size(); i++)
                if (inside(mx, my, x + SIDE + 8, y + 40 + i * ROW, W - SIDE - 20, ROW)) {
                    open = list.get(scroll + i);
                    scroll = 0;
                    return click();
                }
        } else {
            List<Entry> list = listed();
            int at = list.indexOf(open);
            if (inside(mx, my, x + SIDE + 8, y + H - 20, 60, 14)) {
                open = null;
                scroll = 0;
                return click();
            }
            int step = inside(mx, my, x + W - 46, y + H - 20, 16, 14) ? -1 : inside(mx, my, x + W - 26, y + H - 20, 16, 14) ? 1 : 0;
            if (step != 0 && at + step >= 0 && at + step < list.size()) {
                open = list.get(at + step);
                scroll = 0;
                return click();
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
        return true;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        int x = left(), y = top();
        int accent = book.equals("dna") ? 0xFF2F6E5A : 0xFF7A2E2A;
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, 0xFF241812);       // Einband
        g.fill(x, y, x + W, y + H, accent);
        g.fill(x + 3, y + 24, x + SIDE, y + H - 3, 0xFFD9C9A3);       // Register
        g.fill(x + SIDE + 2, y + 24, x + W - 3, y + H - 3, 0xFFF3EAD3); // Seite
        g.drawString(font, title, x + 8, y + 9, 0xFFFFF3D6, false);
        for (int i = 0; i < chapters.size(); i++) {
            int ty = y + 28 + i * 22;
            boolean active = chapters.get(i).equals(chapter) && search.getValue().isEmpty();
            boolean hover = inside(mx, my, x + 6, ty, SIDE - 8, 20);
            g.fill(x + 6, ty, x + SIDE + (active ? 2 : -2), ty + 20, active ? 0xFFF3EAD3 : hover ? 0xFFEBDFC0 : 0xFFC9B78C);
            g.fill(x + 6, ty, x + 9, ty + 20, accent);
            g.renderItem(chapterIcon(chapters.get(i)), x + 11, ty + 2);
            g.drawString(font, Component.translatable("gui.genesis.kodex." + chapters.get(i)), x + 30, ty + 6, 0xFF2E261C, false);
        }
        if (open == null) list(g, x + SIDE + 8, y, mx, my);
        else page(g, open, x + SIDE + 10, y, mx, my, accent);
        super.render(g, mx, my, partial);
    }

    private ItemStack chapterIcon(String c) {
        return stack(switch (c) {
            case "lab" -> "microscope";
            case "virus" -> "antiviral";
            case "bacterium" -> "antibiotic";
            case "fungus" -> "antimycotic";
            case "parasite" -> "antiparasitic";
            case "gene" -> "plasmid_syringe_filled";
            case "progress" -> "minecraft:writable_book";
            default -> "minecraft:book";
        });
    }

    private void list(GuiGraphics g, int x, int y, int mx, int my) {
        List<Entry> list = listed();
        g.drawString(font, search.getValue().isEmpty() ? Component.translatable("gui.genesis.kodex." + chapter) : Component.translatable("gui.genesis.kodex.search"), x, y + 29, 0xFF7A5A30, false);
        String count = String.valueOf(list.size());
        g.drawString(font, count, left() + W - 10 - font.width(count), y + 29, 0xFF7A5A30, false);
        for (int i = 0; i < ROWS && scroll + i < list.size(); i++) {
            Entry e = list.get(scroll + i);
            int ry = y + 40 + i * ROW;
            if (inside(mx, my, x, ry, W - SIDE - 20, ROW)) g.fill(x, ry, left() + W - 12, ry + ROW, 0x30804020);
            g.renderItem(e.icon(), x + 1, ry + 1);
            g.drawString(font, font.plainSubstrByWidth(e.title().getString(), W - SIDE - 46), x + 21, ry + 5, 0xFF2E261C, false);
            g.fill(x + 21, ry + ROW - 1, left() + W - 12, ry + ROW, 0x20000000);
        }
        bar(g, y + 40, ROWS * ROW, scroll, list.size(), ROWS);
    }

    private void bar(GuiGraphics g, int y, int height, int at, int total, int shown) {
        if (total <= shown) return;
        int x = left() + W - 8, knob = Math.max(10, height * shown / total);
        g.fill(x, y, x + 3, y + height, 0x30000000);
        int ky = y + (height - knob) * at / (total - shown);
        g.fill(x, ky, x + 3, ky + knob, 0xFF7A5A30);
    }

    private void page(GuiGraphics g, Entry e, int x, int y, int mx, int my, int accent) {
        g.renderItem(e.icon(), x, y + 28);
        g.drawString(font, font.plainSubstrByWidth(e.title().getString(), W - SIDE - 40), x + 20, y + 32, 0xFF3C1E14, false);
        g.fill(x, y + 46, left() + W - 12, y + 47, accent);
        if (!e.flow().isEmpty()) {                                    // Ablauf als Bilderreihe
            for (int i = 0; i < e.flow().size(); i++) {
                int ix = x + 4 + i * 42;
                g.fill(ix, y + 52, ix + 24, y + 76, 0xFFC9B78C);
                g.fill(ix + 1, y + 53, ix + 23, y + 75, 0xFFFFFBF0);
                g.renderItem(e.flow().get(i), ix + 4, y + 56);
                if (i + 1 < e.flow().size()) g.drawString(font, "→", ix + 29, y + 60, 0xFF7A5A30, false);
                if (inside(mx, my, ix, y + 52, 24, 24)) g.renderTooltip(font, e.flow().get(i), mx, my);
            }
        } else if (!e.picture().isEmpty()) picture(g, e, x, y + 50);
        List<FormattedCharSequence> lines = layout(e);
        int start = y + 24 + headHeight(e) + (headHeight(e) > 30 ? 4 : 0), shown = visibleLines(e);
        for (int i = 0; i < shown && scroll + i < lines.size(); i++) g.drawString(font, lines.get(scroll + i), x, start + i * 10, 0xFF2E261C, false);
        bar(g, start, shown * 10, scroll, lines.size(), shown);
        button(g, x - 2, y + H - 20, 60, Component.translatable("gui.genesis.kodex.back"), mx, my);
        button(g, left() + W - 46, y + H - 20, 16, Component.literal("<"), mx, my);
        button(g, left() + W - 26, y + H - 20, 16, Component.literal(">"), mx, my);
    }

    private void button(GuiGraphics g, int x, int y, int w, Component text, int mx, int my) {
        g.fill(x, y, x + w, y + 14, inside(mx, my, x, y, w, 14) ? 0xFFB8955A : 0xFFCDB585);
        g.drawCenteredString(font, text, x + w / 2, y + 3, 0xFFFFFFFF);
    }

    /** Schematisches Bildchen je Erregerart bzw. eine Doppelhelix für Gene, daneben eine Größenangabe. */
    private void picture(GuiGraphics g, Entry e, int x, int y) {
        int w = W - SIDE - 24;
        g.fill(x, y, x + w, y + 34, 0xFFC9B78C);
        g.fill(x + 1, y + 1, x + w - 1, y + 33, 0xFF14222E);
        Random r = new Random(e.seed());
        int hue = new int[]{0xFF6FD3C8, 0xFFF2B35E, 0xFFE67A9B, 0xFF9BD36F, 0xFFB79BF0}[r.nextInt(5)];
        if (e.picture().equals("gene")) {
            for (int i = 0; i < w - 16; i += 3) {
                int a = (int) Math.round(Math.sin(i / 11.0) * 11), cx = x + 8 + i;
                if (i % 9 == 0) g.fill(cx, y + 17 - Math.abs(a), cx + 1, y + 17 + Math.abs(a), 0xFF55707F);
                g.fill(cx, y + 16 + a, cx + 2, y + 18 + a, hue);
                g.fill(cx, y + 16 - a, cx + 2, y + 18 - a, 0xFFE8E8E8);
            }
            return;
        }
        for (int i = 0; i < 6; i++) {
            int cx = x + 20 + i * (w - 40) / 5, cy = y + 11 + r.nextInt(13);
            switch (e.picture()) {
                case "virus" -> {
                    for (int k = 0; k < 8; k++) dot(g, cx + (int) Math.round(Math.cos(k * Math.PI / 4) * 8), cy + (int) Math.round(Math.sin(k * Math.PI / 4) * 8), 1, hue);
                    dot(g, cx, cy, 6, hue);
                    dot(g, cx, cy, 3, 0xFF14222E);
                }
                case "bacterium" -> {
                    g.fill(cx - 8, cy - 3, cx + 8, cy + 4, hue);
                    dot(g, cx - 8, cy, 3, hue);
                    dot(g, cx + 8, cy, 3, hue);
                    for (int k = 11; k < 18; k++) g.fill(cx + k, cy + (k % 4 < 2 ? 0 : 2), cx + k + 1, cy + (k % 4 < 2 ? 1 : 3), hue);
                }
                case "fungus" -> {
                    g.fill(cx - 10, cy + 3, cx + 10, cy + 5, hue);
                    g.fill(cx - 1, cy - 4, cx + 1, cy + 3, hue);
                    dot(g, cx, cy - 6, 4, hue);
                    dot(g, cx + 7, cy, 2, hue);
                }
                default -> {
                    for (int k = -11; k <= 11; k++) dot(g, cx + k, cy + (int) Math.round(Math.sin(k / 3.0) * 4), k > 7 ? 3 : 1, hue);
                }
            }
        }
    }

    private static void dot(GuiGraphics g, int x, int y, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.sqrt(r * r - dy * dy);
            g.fill(x - w, y + dy, x + w + 1, y + dy + 1, color);
        }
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
