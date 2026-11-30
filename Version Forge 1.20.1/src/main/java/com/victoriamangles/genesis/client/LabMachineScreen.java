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
        inventoryLabelY = LabMachineMenu.INV_Y - 11;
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
        addRenderableWidget(Button.builder(Component.translatable("gui.genesis.start"), b -> click(0)).bounds(x + 58, y + 112, 68, 14).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.genesis.stop"), b -> click(1)).bounds(x + 130, y + 112, 68, 14).build());
    }

    private Button btn(int x, int y, int w, String label, int id) {
        return Button.builder(Component.literal(label), b -> click(id)).bounds(x, y, w, 14).build();
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, BG);
        g.renderOutline(x, y, imageWidth, imageHeight, LINE);
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + 16, PANEL);
        for (int i = 0; i < menu.machine.inputs; i++) slotBox(g, x + LabMachineMenu.IN_X, y + LabMachineMenu.IN_Y + i * 28, NEON);
        slotBox(g, x + LabMachineMenu.OUT_X, y + LabMachineMenu.OUT_Y, AMBER);
        for (int r = 0; r < 4; r++)
            for (int c = 0; c < 9; c++)
                slotBox(g, x + LabMachineMenu.INV_X + c * 18, y + LabMachineMenu.INV_Y + (r == 3 ? 58 : r * 18), LINE);
        g.fill(x + 56, y + 20, x + 200, y + 90, PANEL);
        g.renderOutline(x + 56, y + 20, 144, 70, LINE);
        boolean running = menu.status() == CentrifugeCore.Status.PROCESSING;
        drawCenter(g, x + 128, y + 50, running);
        int pw = Math.round(140 * menu.progress() / (float) menu.machine.duration);
        g.fill(x + 58, y + 82, x + 198, y + 87, SLOT);
        g.fill(x + 58, y + 82, x + 58 + pw, y + 87, NEON);
        int eh = Math.round(60 * menu.energy() / (float) CentrifugeCore.CAPACITY);
        g.fill(x + 8, y + 24, x + 16, y + 84, SLOT);
        g.fill(x + 8, y + 84 - eh, x + 16, y + 84, 0xFFE03030);
        g.renderOutline(x + 7, y + 23, 10, 62, LINE);
    }

    private static void slotBox(GuiGraphics g, int sx, int sy, int color) {
        g.fill(sx - 1, sy - 1, sx + 17, sy + 17, SLOT);
        g.renderOutline(sx - 2, sy - 2, 20, 20, color);
    }

    /** Animiertes Mittelfeld je Maschine (ohne Textur-Datei). */
    private void drawCenter(GuiGraphics g, int cx, int cy, boolean running) {
        long t = running ? System.currentTimeMillis() : 0;
        int col = running ? NEON : LINE;
        switch (menu.machine) {
            case INCUBATOR -> { // Heizspirale, pulsiert beim Lauf
                int glow = running ? (int) (t / 120 % 6) : 0;
                for (int i = 0; i < 5; i++) g.fill(cx - 30, cy - 12 + i * 6, cx + 30, cy - 10 + i * 6, i == glow ? AMBER : col);
            }
            case ANALYSER -> { // Scan-Linie über ein Probenfeld
                g.renderOutline(cx - 32, cy - 16, 64, 32, col);
                int sx = running ? (int) (t / 20 % 60) : 0;
                g.fill(cx - 30 + sx, cy - 15, cx - 29 + sx, cy + 15, AMBER);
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
        g.drawString(font, menu.machine.id.toUpperCase(Locale.ROOT) + " CONTROL v0.1 | GENESIS POINT ZERO SYSTEMS", 8, 6, NEON, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
        if (menu.machine.temperature) {
            float t = menu.temp();
            boolean off = Math.abs(t - menu.target()) > CentrifugeCore.TOLERANCE;
            boolean blink = off && (System.currentTimeMillis() / 400) % 2 == 0;
            g.drawString(font, String.format(Locale.ROOT, "%+d °C", menu.target()), 106, 97, NEON, false);
            g.drawString(font, Component.translatable("gui.genesis.temp_now", String.format(Locale.ROOT, "%.1f °C", t)), 60, 24, blink ? WARN : off ? AMBER : TEXT, false);
        }
        int p = menu.purity();
        if (menu.machine != LabRecipes.Machine.BREEDER)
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
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Terminal-GUI der Labor-Maschinen (1.20.1)
 */
