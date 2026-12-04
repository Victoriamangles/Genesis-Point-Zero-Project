package com.victoriamangles.genesis.client;

import com.victoriamangles.genesis.core.GenesisIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Shared look of the machine windows: texture background, live animations, coloured buttons. */
final class LabGui {

    private LabGui() {}

    static int accent(String machine) {
        return switch (machine) {
            case "incubator" -> 0xFFFFA22E;
            case "dna_analyser" -> 0xFF46B2FF;
            case "dna_breeder" -> 0xFFB078FF;
            case "military_warheads_table" -> 0xFFFF4A3D;
            case "desinfector" -> 0xFF78E878;
            case "galenica_table" -> 0xFFFFC846;
            default -> 0xFF2EF2C8;
        };
    }

    static void texture(GuiGraphics g, String name, int x, int y, int w, int h) {
        ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "textures/gui/" + name + ".png");
        g.blit(tex, x, y, 0f, 0f, w, h, w, h);
    }

    private static int alpha(int color, double a) {
        return (color & 0xFFFFFF) | ((int) (Math.max(0, Math.min(1, a)) * 255) << 24);
    }

    /** Bubbles in the vials, running light on the LED strips, pulsing lamp, scan line. */
    static void animate(GuiGraphics g, String machine, int x, int y, boolean running) {
        int col = accent(machine);
        long t = System.currentTimeMillis();
        double speed = running ? 2.5 : 1;
        for (int v = 0; v < 2; v++) {
            int vx = x + (v == 0 ? 15 : 231), height = v == 0 ? 30 : 18;
            for (int i = 0; i < 4; i++) {
                int rise = (int) ((t * speed / (70 + i * 13) + i * 11 + v * 5) % height);
                int bx = vx + 3 + (i * 2 + v) % 5, by = y + 200 - rise;
                g.fill(bx, by, bx + 1, by + 1, 0xFFFFFFFF);
                g.fill(bx, by + 2, bx + 1, by + 3, alpha(col, 0.7));
            }
        }
        int run = (int) (t * speed / 25 % 60);
        for (int sx : new int[]{2, 253}) {
            g.fill(x + sx, y + 24 + run, x + sx + 1, y + 28 + run, 0xFFFFFFFF);
            g.fill(x + sx, y + 150 + run % 55, x + sx + 1, y + 154 + run % 55, 0xFFFFFFFF);
        }
        int ly = y + (machine.equals("centrifuge") ? 117 : 97);
        double pulse = 0.5 + 0.5 * Math.sin(t / (running ? 150.0 : 600.0));
        g.fill(x + 213, ly - 4, x + 220, ly + 3, alpha(col, pulse * 0.55));
        int scan = y + 22 + (int) (t * speed / 45 % 56);
        g.fill(x + 57, scan, x + 199, scan + 1, alpha(col, running ? 0.45 : 0.18));
        g.fill(x + 57, scan - 3, x + 199, scan, alpha(col, running ? 0.12 : 0.05));
    }

    /** Titelzeile mit Fragezeichen und Fortschritt in Prozent neben der Statuszeile. */
    static void header(GuiGraphics g, net.minecraft.client.gui.Font font, String machine, int progress, int duration) {
        g.drawString(font, Component.translatable("block.genesis." + machine), 8, 6, accent(machine), false);
        g.drawString(font, "[?]", 232, 6, 0xFFFFFFFF, false);
        if (progress > 0 && duration > 0) {
            String percent = Math.min(100, progress * 100 / duration) + " %";
            g.drawString(font, percent, 203, 81, 0xFFFFFFFF, false);
        }
    }

    /** Erklärungen beim Überfahren: Hilfe, Energie, Fortschritt, Temperatur. Koordinaten relativ zum Fenster. */
    static void tooltips(GuiGraphics g, net.minecraft.client.gui.Font font, String machine, int rx, int ry, int mx, int my,
                         int energy, int capacity, int progress, int duration, boolean temperature) {
        java.util.List<Component> lines = new java.util.ArrayList<>();
        if (inside(rx, ry, 230, 3, 20, 14)) {
            for (String part : net.minecraft.client.resources.language.I18n.get("gui.genesis.help." + machine).split("\n"))
                lines.add(Component.literal(part));
        } else if (inside(rx, ry, 6, 22, 14, 64)) {
            lines.add(Component.translatable("gui.genesis.tip.energy", energy, capacity));
        } else if (inside(rx, ry, 58, 79, 142, 11)) {
            lines.add(progress > 0 ? Component.translatable("gui.genesis.tip.remaining", Math.max(0, duration - progress + 19) / 20)
                    : Component.translatable("gui.genesis.tip.idle"));
        } else if (temperature && inside(rx, ry, 98, 94, 60, 14)) {
            lines.add(Component.translatable("gui.genesis.tip.temperature"));
        }
        if (!lines.isEmpty()) g.renderComponentTooltip(font, lines, mx, my);
    }

    private static boolean inside(int px, int py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    static Button button(int x, int y, int w, Component label, int color, Button.OnPress press) {
        return new Colored(x, y, w, label, color, press);
    }

    private static final class Colored extends Button {
        private final int color;

        Colored(int x, int y, int w, Component label, int color, OnPress press) {
            super(x, y, w, 14, label, press, DEFAULT_NARRATION);
            this.color = color;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean hover = isHoveredOrFocused();
            int x = getX(), y = getY(), x2 = x + getWidth(), y2 = y + getHeight();
            g.fill(x, y, x2, y2, hover ? 0xFFFFFFFF : color);
            g.fill(x + 1, y + 1, x2 - 1, y2 - 1, 0xFF0C1014);
            g.fillGradient(x + 1, y + 1, x2 - 1, y2 - 1, alpha(color, hover ? 0.75 : 0.5), alpha(color, 0.15));
            g.fill(x + 2, y + 2, x2 - 2, y + 3, alpha(0xFFFFFF, 0.35));
            g.drawCenteredString(Minecraft.getInstance().font, getMessage(), x + getWidth() / 2, y + 3, 0xFFFFFFFF);
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Gemeinsames Aussehen und Animationen der Maschinen-Fenster
 */
