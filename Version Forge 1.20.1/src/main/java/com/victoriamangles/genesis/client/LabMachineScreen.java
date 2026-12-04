package com.victoriamangles.genesis.client;

import com.victoriamangles.genesis.core.CentrifugeCore;
import com.victoriamangles.genesis.core.LabRecipes;
import com.victoriamangles.genesis.machine.LabMachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/**
 * Terminal-GUI für Inkubator, DNA Analyser und DNA Breeder im Stil der Zentrifuge.
 * Mittelfeld je Maschine: Inkubator = Temperatur-Regler, Analyser = Scan-Linie, Breeder = Doppelhelix.
 */
public class LabMachineScreen extends AbstractContainerScreen<LabMachineMenu> {

    private static final int BG = 0xFF0B0F12, PANEL = 0xFF141B20, LINE = 0xFF1F7A6E, NEON = 0xFF2EF2C8,
            WARN = 0xFFFF4A3D, AMBER = 0xFFFFB000, SLOT = 0xFF05080A, TEXT = 0xFFB8F5E8;

    public LabMachineScreen(LabMachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 256;
        imageHeight = 222;
        inventoryLabelX = LabMachineMenu.INV_X;
        inventoryLabelY = -1000; // collided with the status line
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos, y = topPos;
        if (menu.machine.temperature) {
            addRenderableWidget(btn(x + 58, y + 94, 20, "-5", 4));
            addRenderableWidget(btn(x + 80, y + 94, 16, "-", 2));
            addRenderableWidget(btn(x + 160, y + 94, 16, "+", 3));
            addRenderableWidget(btn(x + 178, y + 94, 20, "+5", 5));
        }
        addRenderableWidget(LabGui.button(x + 58, y + 112, 68, Component.translatable("gui.genesis.start"), LabGui.accent(menu.machine.id), b -> click(0)));
        addRenderableWidget(LabGui.button(x + 130, y + 112, 68, Component.translatable("gui.genesis.stop"), LabGui.accent(menu.machine.id), b -> click(1)));
    }

    private Button btn(int x, int y, int w, String label, int id) {
        return LabGui.button(x, y, w, Component.literal(label), LabGui.accent(menu.machine.id), b -> click(id));
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        LabGui.texture(g, menu.machine.id, x, y, imageWidth, imageHeight);
        boolean running = menu.status() == CentrifugeCore.Status.PROCESSING;
        LabGui.animate(g, menu.machine.id, x, y, running);
        drawCenter(g, x + 128, y + 50, running);
        int pw = Math.round(140 * menu.progress() / (float) menu.machine.duration);
        g.fill(x + 58, y + 82, x + 58 + pw, y + 87, LabGui.accent(menu.machine.id));
        int eh = Math.round(60 * menu.energy() / (float) CentrifugeCore.CAPACITY);
        g.fill(x + 8, y + 84 - eh, x + 16, y + 84, 0xFFE03030);
    }

    /** Animiertes Mittelfeld je Maschine (ohne Textur-Datei). */
    private void drawCenter(GuiGraphics g, int cx, int cy, boolean running) {
        long t = running ? System.currentTimeMillis() : 0;
        int col = running ? NEON : LINE;
        switch (menu.machine) {
            case INCUBATOR -> { // live graph of the pathogen concentration (logistic growth)
                g.renderOutline(cx - 62, cy - 16, 124, 30, LINE);
                float done = menu.progress() / (float) menu.machine.duration;
                for (int i = 0; i <= 120 && i <= done * 120; i += 2) {
                    double v = 1 / (1 + Math.exp(-(i / 120.0 - 0.5) * 9));
                    int py = cy + 11 - (int) Math.round(v * 24);
                    g.fill(cx - 60 + i, py, cx - 58 + i, py + 2, i + 2 > done * 120 ? AMBER : col);
                }
            }
            case ANALYSER -> { // Scan-Linie über ein Probenfeld
                g.renderOutline(cx - 32, cy - 16, 64, 32, col);
                int sx = running ? (int) (t / 20 % 60) : 0;
                g.fill(cx - 30 + sx, cy - 15, cx - 29 + sx, cy + 15, AMBER);
            }
            case DESINFECTOR -> { // aufsteigende Sprühtropfen
                for (int i = 0; i < 12; i++) {
                    int dy = running ? (int) ((t / 40 + i * 7) % 30) : i * 7 % 30;
                    g.fill(cx - 30 + i * 5, cy + 14 - dy, cx - 28 + i * 5, cy + 16 - dy, col);
                }
            }
            case GALENICA -> { // Mörser, Stößel rührt
                int sx = running ? (int) Math.round(Math.sin(t / 150.0) * 12) : 0;
                g.fill(cx - 24, cy + 2, cx + 24, cy + 6, col);
                g.fill(cx - 18, cy + 6, cx + 18, cy + 16, col);
                g.fill(cx + sx - 2, cy - 16, cx + sx + 2, cy + 2, AMBER);
            }
            case BREEDER -> { // Doppelhelix
                for (int i = -32; i <= 32; i += 2) {
                    double a = (i + t / 30.0) / 8.0;
                    int dy = (int) Math.round(Math.sin(a) * 12);
                    g.fill(cx + i, cy + dy, cx + i + 2, cy + dy + 2, col);
                    g.fill(cx + i, cy - dy, cx + i + 2, cy - dy + 2, AMBER);
                }
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        LabGui.header(g, font, menu.machine.id, menu.progress(), menu.machine.duration);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
        if (menu.machine.temperature) {
            float t = menu.temp();
            boolean off = Math.abs(t - menu.target()) > CentrifugeCore.TOLERANCE;
            boolean blink = off && (System.currentTimeMillis() / 400) % 2 == 0;
            g.drawString(font, String.format(Locale.ROOT, "%+d °C", menu.target()), 106, 97, NEON, false);
            g.drawString(font, Component.translatable("gui.genesis.temp_now", String.format(Locale.ROOT, "%.1f °C", t)), 60, 24, blink ? WARN : off ? AMBER : TEXT, false);
        }
        int p = menu.purity();
        if (menu.machine == LabRecipes.Machine.DESINFECTOR || menu.machine == LabRecipes.Machine.GALENICA) {
            // keine Reinheit
        } else if (menu.machine != LabRecipes.Machine.BREEDER)
            g.drawString(font, Component.translatable("gui.genesis.purity", p < 0 ? "--" : String.valueOf(p)), 60, 70, p >= 90 ? AMBER : TEXT, false);
        else if (menu.missingDna() > 0)
            g.drawString(font, Component.translatable("gui.genesis.missing_dna", menu.missingDna()), 60, 70, WARN, false);
        g.drawString(font, menu.energy() + " RF", 20, 24, TEXT, false);
        g.drawString(font, Component.translatable("gui.genesis.cost", menu.machine.energy), 150, 70, TEXT, false);
        CentrifugeCore.Status st = menu.status();
        int col = switch (st) {
            case PROCESSING, COMPLETE -> NEON;
            case STANDBY -> TEXT;
            default -> WARN;
        };
        String msg = Component.translatable("gui.genesis.status." + st.name().toLowerCase(Locale.ROOT)).getString() + "   ///   ";
        int w = font.width(msg);
        int off2 = (int) ((System.currentTimeMillis() / 40) % w);
        g.enableScissor(leftPos + 58, topPos + 128, leftPos + 198, topPos + 138);
        for (int dx = -off2; dx < 140; dx += w) g.drawString(font, msg, 58 + dx, 129, col, false);
        g.disableScissor();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
        LabGui.tooltips(g, font, menu.machine.id, mx - leftPos, my - topPos, mx, my,
                menu.energy(), CentrifugeCore.CAPACITY, menu.progress(), menu.machine.duration, menu.machine.temperature);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Terminal-GUI der Labor-Maschinen (1.20.1)
 */
