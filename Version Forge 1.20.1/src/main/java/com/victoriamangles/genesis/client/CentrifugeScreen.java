package com.victoriamangles.genesis.client;

import com.mojang.math.Axis;
import com.victoriamangles.genesis.core.CentrifugeCore;
import com.victoriamangles.genesis.machine.CentrifugeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/**
 * Terminal-GUI der Zentrifuge (3.1): schwarz/industriell mit Neon-Akzenten, drehendes Rad, Temperatur-Regler,
 * Ist-Temperatur (blinkt rot außerhalb der Toleranz), Reinheit, RF, Fortschritt, Status-Laufband.
 * Hintergrund aus textures/gui, Animationen in LabGui.
 */
public class CentrifugeScreen extends AbstractContainerScreen<CentrifugeMenu> {

    private static final int BG = 0xFF0B0F12, PANEL = 0xFF141B20, LINE = 0xFF1F7A6E, NEON = 0xFF2EF2C8,
            WARN = 0xFFFF4A3D, AMBER = 0xFFFFB000, SLOT = 0xFF05080A, TEXT = 0xFFB8F5E8;

    private float wheel;

    public CentrifugeScreen(CentrifugeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 256;
        imageHeight = 222;
        inventoryLabelX = CentrifugeMenu.INV_X;
        inventoryLabelY = -1000; // collided with the status line
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos, y = topPos;
        addRenderableWidget(btn(x + 58, y + 94, 20, "-5", 4));
        addRenderableWidget(btn(x + 80, y + 94, 16, "-", 2));
        addRenderableWidget(btn(x + 160, y + 94, 16, "+", 3));
        addRenderableWidget(btn(x + 178, y + 94, 20, "+5", 5));
        addRenderableWidget(LabGui.button(x + 58, y + 112, 68, Component.translatable("gui.genesis.start"), LabGui.accent("centrifuge"), b -> click(0)));
        addRenderableWidget(LabGui.button(x + 130, y + 112, 68, Component.translatable("gui.genesis.stop"), LabGui.accent("centrifuge"), b -> click(1)));
    }

    private Button btn(int x, int y, int w, String label, int id) {
        return LabGui.button(x, y, w, Component.literal(label), LabGui.accent("centrifuge"), b -> click(id));
    }

    private void click(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        LabGui.texture(g, "centrifuge", x, y, imageWidth, imageHeight);
        boolean running = menu.status() == CentrifugeCore.Status.PROCESSING;
        LabGui.animate(g, "centrifuge", x, y, running);
        if (running) wheel = (wheel + 3f * partial) % 360f;
        drawWheel(g, x + 128, y + 55, running);
        // Fortschritt
        int pw = Math.round(140 * menu.progress() / (float) CentrifugeCore.DURATION);
        g.fill(x + 58, y + 82, x + 58 + pw, y + 87, LabGui.accent("centrifuge"));
        // Energie-Balken links
        int eh = Math.round(60 * menu.energy() / (float) CentrifugeCore.CAPACITY);
        g.fill(x + 8, y + 84 - eh, x + 16, y + 84, 0xFFE03030);
    }

    /** Rad mit 6 Speichen, per Matrix gedreht (3°/Frame beim Lauf). */
    private void drawWheel(GuiGraphics g, int cx, int cy, boolean running) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(wheel));
        int col = running ? NEON : LINE;
        for (int i = 0; i < 6; i++) {
            g.pose().mulPose(Axis.ZP.rotationDegrees(60));
            g.fill(-1, -26, 1, -6, col);
            g.fill(-4, -30, 4, -24, col);
        }
        g.fill(-5, -5, 5, 5, col);
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        LabGui.header(g, font, "centrifuge", menu.progress(), CentrifugeCore.DURATION);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
        float t = menu.temp();
        boolean off = Math.abs(t - menu.target()) > CentrifugeCore.TOLERANCE;
        boolean blink = off && (System.currentTimeMillis() / 400) % 2 == 0;
        g.drawString(font, String.format(Locale.ROOT, "%+d °C", menu.target()), 106, 97, NEON, false);
        g.drawString(font, Component.translatable("gui.genesis.temp_now", String.format(Locale.ROOT, "%.1f °C", t)), 60, 24, blink ? WARN : off ? AMBER : TEXT, false);
        int p = menu.purity();
        g.drawString(font, Component.translatable("gui.genesis.purity", p < 0 ? "--" : String.valueOf(p)), 60, 70, p >= 90 ? AMBER : TEXT, false);
        g.drawString(font, menu.energy() + " RF", 20, 24, TEXT, false);
        if (menu.recipeEnergy() > 0) g.drawString(font, Component.translatable("gui.genesis.cost", menu.recipeEnergy()), 150, 70, TEXT, false);
        // Status-Laufband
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
        LabGui.tooltips(g, font, "centrifuge", mx - leftPos, my - topPos, mx, my,
                menu.energy(), CentrifugeCore.CAPACITY, menu.progress(), CentrifugeCore.DURATION, true);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Terminal-GUI der Zentrifuge (1.20.1)
 */
