package com.victoriamangles.genesis.client;

import com.victoriamangles.genesis.core.Diagnostics;
import com.victoriamangles.genesis.core.SampleInfo;
import net.minecraft.client.resources.language.I18n;
import com.victoriamangles.genesis.lab.SampleData;
import com.victoriamangles.genesis.pathogen.DataPathogen;
import com.victoriamangles.genesislib.GenesisRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Blick durch das Mikroskop. Gezeigt wird nur, was die Methode in Wirklichkeit zeigen kann:
 * Blutausstrich (Lichtmikroskop), Blutkultur auf Agar, Viruspartikel (Elektronenmikroskop).
 */
public class MicroscopeScreen extends Screen {

    private static final Set<String> NEUTRO = Set.of("plague", "meningococcal", "pneumococcal", "mrsa", "wound_infection", "strep_throat",
            "scarlet_fever", "diphtheria", "leptospirosis", "legionellosis", "salmonellosis", "shigellosis", "campylobacter", "borreliosis",
            "tuberculosis", "amoebiasis");
    private static final Set<String> LYMPHO = Set.of("mononucleosis", "pertussis", "toxoplasmosis", "brucellosis");
    private static final Set<String> EOSINO = Set.of("tapeworm", "ascariasis", "hookworm", "schistosomiasis", "river_blindness");
    private static final Set<String> FEW_PLATELETS = Set.of("dengue", "hemorrhagic_fever", "hantavirus", "malaria", "yellow_fever");
    /** Im Ausstrich selbst zu sehen (bei Parasiten im Blut bzw. schwerer Blutvergiftung). */
    private static final Set<String> IN_SMEAR = Set.of("malaria", "sleeping_sickness", "plague", "meningococcal", "pneumococcal", "mrsa", "histoplasmosis");
    private static final int RADIUS = 72;

    private final String mode;      // smear, culture, electron
    private final String path;      // Erreger ohne Namensraum, leer = gesund
    private final String kind;      // virus, bacterium, fungus, parasite
    private final long seed;
    private final int stage;
    private String strain = "";
    private final List<Component> report = new ArrayList<>();

    private MicroscopeScreen(String mode, SampleInfo s) {
        super(Component.translatable("gui.genesis.micro." + mode));
        this.mode = mode;
        this.path = s.pathogen == null ? "" : s.pathogen.substring(s.pathogen.indexOf(':') + 1);
        this.kind = path.isEmpty() ? "" : GenesisRegistries.pathogen("genesis:" + path) instanceof DataPathogen d ? d.kind() : "virus";
        this.seed = (s.source + "|" + s.time).hashCode();
        this.stage = s.stage;
        this.history = s.history;
        this.strain = s.strain;
        describe();
    }

    /** Öffnet die passende Ansicht oder erklärt, was für dieses Gerät fehlt. */
    public static void open(ItemStack stack, boolean electron) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String item = SampleData.path(stack);
        boolean smear = "blood_smear".equals(item), culture = "culture_grown".equals(item), gram = "gram_slide".equals(item), stool = "stool_slide".equals(item);
        boolean syringe = item != null && item.startsWith("blood_sample");
        if (!electron && "blood_culture".equals(item)) {
            mc.player.displayClientMessage(Component.translatable("message.genesis.micro.incubate"), false);
            return;
        }
        if (electron ? !(smear || syringe) : !(smear || culture || gram || stool)) {
            mc.player.displayClientMessage(Component.translatable(electron ? "message.genesis.micro.need_blood" : "message.genesis.micro.need_slide"), false);
            return;
        }
        mc.setScreen(new MicroscopeScreen(electron ? "electron" : smear ? "smear" : gram ? "gram" : stool ? "stool" : "culture", SampleData.read(stack)));
    }

    /** Antibiogramm: Hemmhöfe rund um die Testplättchen. */
    public static void openPlate(ItemStack stack) {
        Minecraft.getInstance().setScreen(new MicroscopeScreen("antibiogram", SampleData.read(stack)));
    }

    private static String material = "blood";
    private String history = "";

    /** PCR-Kurve bzw. ELISA-Mikrotiterplatte. */
    public static void openAssay(ItemStack stack, String device) {
        material = com.victoriamangles.genesis.machine.Assays.material(device, SampleData.path(stack));
        Minecraft.getInstance().setScreen(new MicroscopeScreen(device.equals("pcr_cycler") ? "pcr" : device.equals("sequencer") ? "sequence" : "elisa", SampleData.read(stack)));
    }

    private boolean pcrHit() {
        return !path.isEmpty() && Diagnostics.pcr(material, path);
    }

    private boolean igm() {
        return stage > 0 && Diagnostics.antibodies(path);
    }

    private List<String> igg() {
        List<String> out = new ArrayList<>();
        for (String p : history.split(",")) if (Diagnostics.antibodies(p)) out.add(p);
        return out;
    }

    private Component name() {
        return Component.translatable("pathogen.genesis." + path);
    }

    private void line(String key, Object... args) {
        report.add(Component.translatable("gui.genesis.micro." + key, args));
    }

    private void describe() {
        switch (mode) {
            case "sequence" -> {
                if (!pcrHit()) {
                    line("sequence.none");
                    return;
                }
                line("sequence.species", name());
                List<int[]> muts = mutations();
                if (muts.isEmpty()) line("sequence.wild");
                else {
                    StringBuilder list = new StringBuilder();
                    for (int[] m : muts) list.append(' ').append(reference()[m[0]]).append(m[0] + 1).append(BASES[m[1]]);
                    line("sequence.mutations", list.toString().trim());
                }
                line("sequence.hint");
            }
            case "stool" -> {
                if (Diagnostics.STOOL_MICRO.contains(path)) {
                    line("stool.found");
                    line("fits", name());
                } else {
                    line("stool.none");
                }
            }
            case "pcr" -> {
                line("pcr.material." + material);
                if (pcrHit()) {
                    line("pcr.positive", name());
                    line("pcr.hint");
                } else line("pcr.negative");
            }
            case "elisa" -> {
                if (igm()) line("elisa.igm", name());
                for (String p : igg()) line("elisa.igg", Component.translatable("pathogen.genesis." + p));
                if (!igm() && igg().isEmpty()) line("elisa.none");
                line("elisa.hint");
            }
            case "gram" -> {
                var c = Diagnostics.culture(path);
                if (c == null) return;
                line(c.gram().equals("+") ? "gram.positive" : c.gram().equals("-") ? "gram.negative" : "gram.fungus");
                line("gram.shape." + c.shape());
                line("gram.hint");
            }
            case "antibiogram" -> {
                var c = Diagnostics.culture(path);
                if (c == null || c.zones().isEmpty()) return;
                for (int i = 0; i < Diagnostics.DRUGS.length; i += 3) {
                    String row = "";
                    for (int k = i; k < i + 3; k++)
                        row += (k == i ? "" : "    ") + (k + 1) + " " + I18n.get("gui.genesis.micro.drug." + Diagnostics.DRUGS[k]) + ": " + c.zones().charAt(k);
                    report.add(Component.literal(row));
                }
                line("antibiogram.legend");
                if (path.equals("mrsa")) line("antibiogram.mrsa");
            }
            case "culture" -> {
                if (Diagnostics.culture(path) != null) {
                    line("culture.growth");
                    line("fits", name());
                } else {
                    line("culture.none");
                    if (kind.equals("virus")) line("culture.virus");
                }
            }
            case "electron" -> {
                if (kind.equals("virus")) {
                    line("electron.found");
                    line("fits", name());
                } else line("electron.none");
            }
            default -> {
                if (IN_SMEAR.contains(path)) {
                    line("smear.visible");
                    line("fits", name());
                    return;
                }
                if (FEW_PLATELETS.contains(path)) line("smear.platelets");
                if (EOSINO.contains(path)) line("smear.eosino");
                else if (LYMPHO.contains(path) || kind.equals("virus")) line("smear.lympho");
                else if (NEUTRO.contains(path)) line("smear.neutro");
                else if (!FEW_PLATELETS.contains(path)) line("smear.normal");
                if (kind.equals("virus")) line("smear.virus_small");
                else if (!path.isEmpty()) line("smear.elsewhere");
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        int cx = width / 2, cy = Math.max(RADIUS + 22, height / 2 - 34);
        g.drawCenteredString(font, title, cx, cy - RADIUS - 16, 0xFFFFFF);
        if (!mode.equals("pcr") && !mode.equals("elisa") && !mode.equals("sequence")) disc(g, cx, cy, RADIUS + 5, 0xFF101418);
        Random r = new Random(seed);
        switch (mode) {
            case "culture" -> culture(g, cx, cy, r);
            case "gram" -> gram(g, cx, cy, r);
            case "stool" -> stool(g, cx, cy, r);
            case "pcr" -> curve(g, cx, cy);
            case "elisa" -> wells(g, cx, cy, r);
            case "sequence" -> sequence(g, cx, cy);
            case "antibiogram" -> antibiogram(g, cx, cy, r);
            case "electron" -> electron(g, cx, cy, r);
            default -> smear(g, cx, cy, r);
        }
        int y = cy + RADIUS + 12;
        for (Component c : report)
            for (var part : font.split(c, Math.min(320, width - 20))) {
                g.drawCenteredString(font, part, cx, y, 0xE8E8E8);
                y += 10;
            }
        super.render(g, mouseX, mouseY, partial);
    }

    // ---------------------------------------------------------------- Zeichnen

    private static void disc(GuiGraphics g, int x, int y, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.sqrt(r * r - dy * dy);
            g.fill(x - w, y + dy, x + w + 1, y + dy + 1, color);
        }
    }

    /** Zufälliger Punkt im Sichtfeld mit Abstand zum Rand. */
    private static int[] spot(int cx, int cy, int margin, Random r) {
        double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * (RADIUS - margin);
        return new int[]{cx + (int) (Math.cos(a) * d), cy + (int) (Math.sin(a) * d)};
    }

    private void smear(GuiGraphics g, int cx, int cy, Random r) {
        disc(g, cx, cy, RADIUS, 0xFFF3E6E4);
        boolean pale = path.equals("hookworm");
        // rote Blutkörperchen: Scheiben mit heller Mitte, ohne Zellkern
        List<int[]> red = new ArrayList<>();
        for (int y = -RADIUS; y < RADIUS; y += 13)
            for (int x = -RADIUS; x < RADIUS; x += 13) {
                int px = cx + x + r.nextInt(5), py = cy + y + r.nextInt(5);
                if ((px - cx) * (px - cx) + (py - cy) * (py - cy) > (RADIUS - 7) * (RADIUS - 7) || r.nextFloat() < 0.12f) continue;
                disc(g, px, py, pale ? 5 : 6, pale ? 0xFFE0A9A4 : 0xFFCF6F6C);
                disc(g, px, py, pale ? 3 : 2, 0xFFEDC3BF);
                red.add(new int[]{px, py});
            }
        int neutro = NEUTRO.contains(path) ? 5 : 1;
        int lympho = LYMPHO.contains(path) || kind.equals("virus") ? 5 : 1;
        int eos = EOSINO.contains(path) ? 4 : 0;
        for (int i = 0; i < neutro; i++) {               // Neutrophile: gelappter Kern
            int[] p = spot(cx, cy, 14, r);
            disc(g, p[0], p[1], 9, 0xFFE9D6EC);
            disc(g, p[0] - 4, p[1] - 2, 3, 0xFF5B3A8C);
            disc(g, p[0] + 1, p[1] + 3, 3, 0xFF5B3A8C);
            disc(g, p[0] + 4, p[1] - 3, 3, 0xFF5B3A8C);
        }
        for (int i = 0; i < lympho; i++) {               // Lymphozyten: großer runder Kern; bei Virusinfekten teils vergrößert
            int[] p = spot(cx, cy, 14, r);
            int size = lympho > 1 && i % 2 == 0 ? 11 : 7;
            disc(g, p[0], p[1], size, 0xFF9FB6E0);
            disc(g, p[0] - (size > 7 ? 2 : 0), p[1], 5, 0xFF45307A);
        }
        for (int i = 0; i < eos; i++) {                  // Eosinophile: zwei Kernlappen, orange Körnchen
            int[] p = spot(cx, cy, 14, r);
            disc(g, p[0], p[1], 9, 0xFFEFB48A);
            for (int k = 0; k < 14; k++) disc(g, p[0] - 7 + r.nextInt(15), p[1] - 6 + r.nextInt(13), 1, 0xFFE0702A);
            disc(g, p[0] - 4, p[1], 3, 0xFF5B3A8C);
            disc(g, p[0] + 4, p[1], 3, 0xFF5B3A8C);
        }
        int platelets = FEW_PLATELETS.contains(path) ? 4 : 28;
        for (int i = 0; i < platelets; i++) {
            int[] p = spot(cx, cy, 4, r);
            disc(g, p[0], p[1], 1, 0xFF8A62A8);
        }
        if (!IN_SMEAR.contains(path)) return;
        switch (path) {
            case "malaria" -> {                          // Ringformen in roten Blutkörperchen
                for (int i = 0; i < Math.min(9, red.size()); i++) {
                    int[] p = red.get(r.nextInt(red.size()));
                    disc(g, p[0] + 1, p[1], 3, 0xFF4B3C9E);
                    disc(g, p[0] + 1, p[1], 2, 0xFFCF6F6C);
                    g.fill(p[0] + 3, p[1] - 3, p[0] + 5, p[1] - 1, 0xFF7A1630);
                }
            }
            case "sleeping_sickness" -> {                // Trypanosomen: geschlängelt zwischen den Zellen
                for (int i = 0; i < 5; i++) {
                    int[] p = spot(cx, cy, 20, r);
                    for (int k = -12; k <= 12; k++) disc(g, p[0] + k, p[1] + (int) (Math.sin(k / 3.0) * 3), Math.abs(k) < 8 ? 2 : 0, 0xFF43237A);
                }
            }
            case "histoplasmosis" -> {                   // kleine Hefen innerhalb von Fresszellen
                for (int i = 0; i < 3; i++) {
                    int[] p = spot(cx, cy, 16, r);
                    disc(g, p[0], p[1], 12, 0xFFD9C8E6);
                    for (int k = 0; k < 7; k++) disc(g, p[0] - 7 + r.nextInt(15), p[1] - 7 + r.nextInt(15), 2, 0xFF51317F);
                }
            }
            default -> {                                 // Bakterien
                for (int i = 0; i < 16; i++) {
                    int[] p = spot(cx, cy, 8, r);
                    switch (path) {
                        case "meningococcal", "pneumococcal" -> {   // Diplokokken
                            disc(g, p[0] - 2, p[1], 2, 0xFF2D1B69);
                            disc(g, p[0] + 2, p[1], 2, 0xFF2D1B69);
                        }
                        case "mrsa" -> {                             // Haufenkokken
                            for (int k = 0; k < 5; k++) disc(g, p[0] + r.nextInt(7) - 3, p[1] + r.nextInt(7) - 3, 2, 0xFF2D1B69);
                        }
                        default -> {                                 // Pest: Stäbchen mit dunklen Polen
                            g.fill(p[0] - 3, p[1] - 1, p[0] + 4, p[1] + 2, 0xFF9D8BD0);
                            g.fill(p[0] - 3, p[1] - 1, p[0] - 1, p[1] + 2, 0xFF2D1B69);
                            g.fill(p[0] + 2, p[1] - 1, p[0] + 4, p[1] + 2, 0xFF2D1B69);
                        }
                    }
                }
            }
        }
    }

    /** Blutagar-Platte mit Kolonien. */
    private void culture(GuiGraphics g, int cx, int cy, Random r) {
        disc(g, cx, cy, RADIUS, 0xFFB9C4C8);
        disc(g, cx, cy, RADIUS - 3, 0xFF8E1F22);
        if (Diagnostics.culture(path) == null) return;
        boolean fungus = kind.equals("fungus");
        int color = path.equals("mrsa") ? 0xFFE8D27A : path.equals("pneumococcal") ? 0xFFB7B9A8 : fungus ? 0xFFEDE6D6 : 0xFFD8D8D0;
        for (int i = 0; i < (fungus ? 14 : 45); i++) {
            int[] p = spot(cx, cy, 10, r);
            int size = fungus ? 3 + r.nextInt(5) : 1 + r.nextInt(3);
            if (path.equals("pneumococcal")) disc(g, p[0], p[1], size + 2, 0xFF5E5A2A); // grünlicher Hof
            disc(g, p[0], p[1], size, color);
        }
    }

    /** Gram-Präparat: grampositiv violett, gramnegativ rosarot. */
    private void gram(GuiGraphics g, int cx, int cy, Random r) {
        disc(g, cx, cy, RADIUS, 0xFFF4EEE8);
        var c = Diagnostics.culture(path);
        if (c == null) return;
        int color = c.gram().equals("-") ? 0xFFD9486F : 0xFF3B2478;
        for (int i = 0; i < 38; i++) {
            int[] p = spot(cx, cy, 9, r);
            switch (c.shape()) {
                case "diplococci" -> {
                    disc(g, p[0] - 2, p[1], 2, color);
                    disc(g, p[0] + 2, p[1], 2, color);
                }
                case "clusters" -> {
                    if (i < 14) for (int k = 0; k < 7; k++) disc(g, p[0] + r.nextInt(9) - 4, p[1] + r.nextInt(9) - 4, 2, color);
                }
                case "coccobacilli" -> g.fill(p[0] - 2, p[1] - 1, p[0] + 2, p[1] + 2, color);
                case "yeast" -> {
                    if (i < 14) {
                        disc(g, p[0], p[1], 6, color);
                        disc(g, p[0] + 6, p[1] - 4, 3, color); // Sprossung
                    }
                }
                default -> {
                    if (r.nextBoolean()) g.fill(p[0] - 4, p[1] - 1, p[0] + 4, p[1] + 1, color);
                    else g.fill(p[0] - 1, p[1] - 4, p[0] + 1, p[1] + 4, color);
                }
            }
        }
    }

    /** Bakterienrasen mit sechs Testplättchen; je empfindlicher, desto größer der freie Hof. */
    private void antibiogram(GuiGraphics g, int cx, int cy, Random r) {
        disc(g, cx, cy, RADIUS, 0xFFB9C4C8);
        disc(g, cx, cy, RADIUS - 3, 0xFFC9B37A);
        for (int i = 0; i < 700; i++) {
            int[] p = spot(cx, cy, 4, r);
            g.fill(p[0], p[1], p[0] + 2, p[1] + 2, 0xFFE4D49C);
        }
        var c = Diagnostics.culture(path);
        if (c == null || c.zones().isEmpty()) return;
        for (int i = 0; i < Diagnostics.DRUGS.length; i++) {
            double a = i * Math.PI / 3 - Math.PI / 2;
            int x = cx + (int) Math.round(Math.cos(a) * 44), y = cy + (int) Math.round(Math.sin(a) * 44);
            char z = c.zones().charAt(i);
            if (z != 'R') disc(g, x, y, z == 'S' ? 20 : 12, 0xFF8E6A45);
            disc(g, x, y, 6, 0xFFFFFFFF);
            g.drawString(font, String.valueOf(i + 1), x - 2, y - 3, 0xFF202020, false);
        }
    }

    private static final char[] BASES = {'A', 'C', 'G', 'T'};
    private static final int LENGTH = 120;

    /** Vergleichssequenz: je Erreger immer dieselbe (frei erfunden, kein echtes Genom). */
    private char[] reference() {
        Random r = new Random(path.hashCode() * 31L);
        char[] out = new char[LENGTH];
        for (int i = 0; i < LENGTH; i++) out[i] = BASES[r.nextInt(4)];
        return out;
    }

    /** Gleicher Stamm = gleiche Abweichungen; so lassen sich Ansteckungsketten erkennen. */
    private List<int[]> mutations() {
        List<int[]> out = new ArrayList<>();
        var number = java.util.regex.Pattern.compile("G(\\d+)").matcher(strain);
        if (!number.find()) return out;
        Random r = new Random((path + strain).hashCode());
        char[] ref = reference();
        for (int i = 0; i < Math.min(8, Integer.parseInt(number.group(1))); i++) {
            int at = r.nextInt(LENGTH), base = r.nextInt(4);
            if (BASES[base] == ref[at]) base = (base + 1) % 4;
            out.add(new int[]{at, base});
        }
        return out;
    }

    private void sequence(GuiGraphics g, int cx, int cy) {
        int x = cx - 100, y = cy - 52;
        g.fill(x - 6, y - 6, x + 206, y + 106, 0xFF101418);
        if (!pcrHit()) return;
        char[] ref = reference();
        List<int[]> muts = mutations();
        int[] colors = {0xFF50D070, 0xFF5090D0, 0xFFE0C040, 0xFFE06060};
        for (int i = 0; i < LENGTH; i++) {
            char c = ref[i];
            boolean changed = false;
            for (int[] m : muts) if (m[0] == i) {
                c = BASES[m[1]];
                changed = true;
            }
            int px = x + (i % 20) * 10, py = y + (i / 20) * 17;
            if (changed) g.fill(px - 1, py - 2, px + 8, py + 10, 0xFFFFFFFF);
            g.drawString(font, String.valueOf(c), px + 1, py, colors[new String(BASES).indexOf(c)], false);
        }
    }

    /** Stuhlpräparat mit Nahrungsresten; dazwischen Wurmeier oder Zysten. */
    private void stool(GuiGraphics g, int cx, int cy, Random r) {
        disc(g, cx, cy, RADIUS, 0xFFEDE3C4);
        for (int i = 0; i < 90; i++) {
            int[] p = spot(cx, cy, 5, r);
            disc(g, p[0], p[1], 1 + r.nextInt(3), r.nextBoolean() ? 0xFFB39A62 : 0xFFCBB47E);
        }
        if (!Diagnostics.STOOL_MICRO.contains(path)) return;
        for (int i = 0; i < 6; i++) {
            int[] p = spot(cx, cy, 14, r);
            int x = p[0], y = p[1];
            switch (path) {
                case "giardiasis" -> {                  // birnenförmig mit zwei "Augen" und Geißeln
                    disc(g, x, y, 6, 0xFF7C8FA6);
                    disc(g, x, y + 5, 4, 0xFF7C8FA6);
                    disc(g, x - 2, y - 1, 1, 0xFF22324A);
                    disc(g, x + 2, y - 1, 1, 0xFF22324A);
                    g.fill(x, y + 9, x + 1, y + 16, 0xFF7C8FA6);
                }
                case "amoebiasis", "cryptosporidiosis" -> {
                    int size = path.equals("amoebiasis") ? 7 : 3;
                    disc(g, x, y, size, path.equals("amoebiasis") ? 0xFF8C8FB5 : 0xFFD0487A);
                    if (size > 3) for (int k = 0; k < 4; k++) disc(g, x - 3 + 2 * k, y - 2 + (k % 2) * 4, 1, 0xFF303060);
                }
                default -> {                            // Eier: ovale Schale
                    for (int k = -4; k <= 4; k++) disc(g, x + k, y, 6 - Math.abs(k) / 3, 0xFF6E4A1E);
                    int inner = path.equals("hookworm") ? 0xFFF2EBD8 : 0xFFC79A4A;
                    for (int k = -3; k <= 3; k++) disc(g, x + k, y, 4 - Math.abs(k) / 3, inner);
                    if (path.equals("schistosomiasis")) g.fill(x + 8, y + 3, x + 13, y + 5, 0xFF6E4A1E); // Stachel
                    if (path.equals("tapeworm")) disc(g, x, y, 2, 0xFF6E4A1E);
                }
            }
        }
    }

    /** Echtzeit-PCR: bei einem Treffer steigt die Fluoreszenz S-förmig über die Schwelle. */
    private void curve(GuiGraphics g, int cx, int cy) {
        int x = cx - 90, y = cy - 60;
        g.fill(x - 6, y - 6, x + 186, y + 126, 0xFF101418);
        g.fill(x, y + 112, x + 180, y + 113, 0xFFAAAAAA);
        g.fill(x, y, x + 1, y + 113, 0xFFAAAAAA);
        g.fill(x, y + 80, x + 180, y + 81, 0xFFB04040);           // Schwellenwert
        for (int i = 0; i < 180; i++) {
            double sample = pcrHit() ? 100 / (1 + Math.exp(-(i - 105) / 9.0)) : 3;
            double control = 100 / (1 + Math.exp(-(i - 80) / 9.0));
            g.fill(x + i, y + 108 - (int) control, x + i + 1, y + 110 - (int) control, 0xFF5090D0);
            g.fill(x + i, y + 108 - (int) sample, x + i + 1, y + 110 - (int) sample, 0xFF50D070);
        }
        g.drawString(font, Component.translatable("gui.genesis.micro.pcr.axis"), x + 4, y + 2, 0xFFBBBBBB, false);
    }

    /** Mikrotiterplatte: gelbe Näpfchen = Antikörper gebunden. */
    private void wells(GuiGraphics g, int cx, int cy, Random r) {
        g.fill(cx - 88, cy - 52, cx + 88, cy + 52, 0xFFB9C4C8);
        int hits = (igm() ? 1 : 0) + Math.min(5, igg().size());
        for (int row = 0; row < 4; row++)
            for (int col = 0; col < 8; col++) {
                boolean control = col == 0 && row == 0;
                boolean hit = col == 2 && row == 0 && igm() || row == 1 && col >= 2 && col < 2 + igg().size();
                disc(g, cx - 70 + col * 20, cy - 36 + row * 24, 8, control || hit && hits > 0 ? 0xFFE8C62E : 0xFFF2F4F4);
            }
    }

    /** Graustufenbild; Form nach Virusfamilie. */
    private void electron(GuiGraphics g, int cx, int cy, Random r) {
        disc(g, cx, cy, RADIUS, 0xFF8A8A8A);
        for (int i = 0; i < 500; i++) {
            int[] p = spot(cx, cy, 1, r);
            g.fill(p[0], p[1], p[0] + 1, p[1] + 1, r.nextBoolean() ? 0xFF9A9A9A : 0xFF767676);
        }
        if (!kind.equals("virus")) return;
        for (int i = 0; i < 9; i++) {
            int[] p = spot(cx, cy, 18, r);
            int x = p[0], y = p[1];
            switch (path) {
                case "rabies" -> {                       // geschossförmig
                    g.fill(x - 5, y - 4, x + 5, y + 11, 0xFF2E2E2E);
                    disc(g, x, y - 4, 5, 0xFF2E2E2E);
                    for (int k = -3; k < 11; k += 3) g.fill(x - 4, y + k, x + 4, y + k + 1, 0xFFB5B5B5);
                }
                case "hemorrhagic_fever" -> {            // lange Fäden
                    for (int k = -18; k <= 18; k++) disc(g, x + k, y + (int) (Math.sin(k / 6.0 + i) * 5), 2, 0xFF2E2E2E);
                }
                case "norovirus", "polio", "hepatitis_a", "common_cold" -> {
                    disc(g, x, y, 4, 0xFF2E2E2E);        // klein, ohne Hülle
                    disc(g, x, y, 2, 0xFFC4C4C4);
                }
                case "rotavirus" -> {                    // Radform
                    disc(g, x, y, 8, 0xFF2E2E2E);
                    disc(g, x, y, 5, 0xFFB5B5B5);
                    g.fill(x - 7, y, x + 8, y + 1, 0xFF2E2E2E);
                    g.fill(x, y - 7, x + 1, y + 8, 0xFF2E2E2E);
                    disc(g, x, y, 2, 0xFF2E2E2E);
                }
                case "herpes", "chickenpox", "mononucleosis" -> {
                    disc(g, x, y, 11, 0xFF4A4A4A);       // Hülle um ein kantiges Kapsid
                    disc(g, x, y, 9, 0xFFA8A8A8);
                    disc(g, x, y, 5, 0xFF262626);
                }
                default -> {                             // behüllt, mit Fortsätzen (Corona: lange Keulen)
                    int spikes = path.equals("corona") ? 4 : 2;
                    for (int k = 0; k < 14; k++) {
                        double a = k * Math.PI * 2 / 14;
                        disc(g, x + (int) Math.round(Math.cos(a) * (8 + spikes)), y + (int) Math.round(Math.sin(a) * (8 + spikes)),
                                path.equals("corona") ? 2 : 1, 0xFF2E2E2E);
                    }
                    disc(g, x, y, 8, 0xFF3A3A3A);
                    disc(g, x, y, 6, 0xFF9E9E9E);
                }
            }
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Mikroskop-Ansichten (1.20.1)
 */
