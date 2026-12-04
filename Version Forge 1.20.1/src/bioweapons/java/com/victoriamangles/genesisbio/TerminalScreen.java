package com.victoriamangles.genesisbio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Links die Karte der Startplätze (unten = Vorderseite, Klick = Platz, Rechtsklick = Reihe),
 * rechts Ziel, Magazin und Befehle, darunter der Stromstand des ganzen Verbunds.
 */
@OnlyIn(Dist.CLIENT)
public class TerminalScreen extends AbstractContainerScreen<TerminalMenu> {

    private static final int MAP_X = 6, MAP_Y = 18, MAP = 124;
    private static final int[] COLOURS = {0xFFE0402F, 0xFF7C828C, 0xFFF39A1E, 0xFF3BD45A};

    private StatusPacket state;
    private EditBox boxX, boxZ;
    private Button locate, mode, fuel, order;
    private int ticks;

    public TerminalScreen(TerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 300;
        imageHeight = 246;
    }

    static void receive(StatusPacket packet) {
        if (Minecraft.getInstance().screen instanceof TerminalScreen screen && screen.menu.pos.equals(packet.pos())) screen.state = packet;
    }

    @Override
    protected void init() {
        super.init();
        String x = boxX != null ? boxX.getValue() : Integer.toString(menu.startX);
        String z = boxZ != null ? boxZ.getValue() : Integer.toString(menu.startZ);
        boxX = field(topPos + 20, x);
        boxZ = field(topPos + 40, z);
        locate = button("locate", 136, 90, 158, this::locate);
        button("select_all", 136, 110, 78, () -> command(CommandPacket.ALL, 0, 0));
        button("select_none", 216, 110, 78, () -> command(CommandPacket.NONE, 0, 0));
        button("unload", 136, 130, 62, () -> command(CommandPacket.UNLOAD, 0, 0));
        button("launch", 200, 130, 94, () -> coordinates(CommandPacket.LAUNCH));
        order = button("order_sequence", 6, 201, 94, () -> command(CommandPacket.ORDER, 0, 0));
        mode = button("mode_point", 6, 221, 94, () -> command(CommandPacket.MODE, 0, 0));
        fuel = addRenderableWidget(Button.builder(Component.literal("Autofuel"), b -> command(CommandPacket.FUEL, 0, 0))
                .bounds(leftPos + 190, topPos + 2, 106, 13).build());
        command(CommandPacket.REFRESH, 0, 0);
    }

    private EditBox field(int y, String value) {
        EditBox box = new EditBox(font, leftPos + 150, y, 143, 16, Component.empty());
        box.setMaxLength(9);
        box.setFilter(s -> s.matches("-?\\d*"));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private Button button(String key, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.translatable("gui.gpz_bioweapons." + key), b -> action.run())
                .bounds(leftPos + x, topPos + y, w, 18).build());
    }

    private void command(int action, int a, int b) {
        BioweaponsMod.CHANNEL.sendToServer(new CommandPacket(action, a, b));
    }

    private void coordinates(int action) {
        try {
            command(action, Integer.parseInt(boxX.getValue()), Integer.parseInt(boxZ.getValue()));
        } catch (NumberFormatException ignored) {
            // leeres Feld: nichts senden
        }
    }

    private BlockPos marked() {
        return TargeterItem.target(menu.slots.get(TerminalBlockEntity.TARGET).getItem(), minecraft.level);
    }

    private void locate() {
        BlockPos pos = marked();
        if (pos == null) return;
        boxX.setValue(Integer.toString(pos.getX()));
        boxZ.setValue(Integer.toString(pos.getZ()));
        coordinates(CommandPacket.TARGET);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // beim Tippen darf die Inventar-Taste das Fenster nicht schliessen
        if (key != 256 && getFocused() instanceof EditBox box && box.canConsumeInput()) {
            box.keyPressed(key, scan, modifiers);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        boxX.tick();
        boxZ.tick();
        locate.active = marked() != null;
        if (state != null) fuel.setMessage(state.autofuel() == 0 ? Component.translatable("gui.gpz_bioweapons.autofuel_off")
                : Component.translatable("gui.gpz_bioweapons.autofuel", number(TerminalBlockEntity.FUEL_STEPS[state.autofuel()])));
        if (state != null) mode.setMessage(Component.translatable("gui.gpz_bioweapons." + new String[] {"mode_point", "mode_spread", "mode_skull"}[state.mode()]));
        if (state != null) order.setMessage(Component.translatable("gui.gpz_bioweapons." + (state.together() ? "order_together" : "order_sequence")));
        if (++ticks % 10 == 0) command(CommandPacket.REFRESH, 0, 0);
    }

    private int cell() {
        return Math.max(3, Math.min(30, (MAP - 4) / Math.max(1, Math.max(state.cols(), state.rows()))));
    }

    private int mapX() { return leftPos + MAP_X + (MAP - state.cols() * cell()) / 2; }

    private int mapY() { return topPos + MAP_Y + (MAP - state.rows() * cell()) / 2; }

    private int value(int col, int row) { return state.cells()[col + row * SiloGroup.MAX_SIDE]; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (state != null && state.cols() > 0) {
            int col = (int) Math.floor((mx - mapX()) / cell()), row = state.rows() - 1 - (int) Math.floor((my - mapY()) / cell());
            if (col >= 0 && col < state.cols() && row >= 0 && row < state.rows()) {
                if (button == 1) command(CommandPacket.ROW, row, 0);
                else command(CommandPacket.TOGGLE, col, row);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private static String number(int n) { return String.format(java.util.Locale.GERMANY, "%,d", n); }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF14171C);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFF3A414D);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + 15, 0xFF8E1F28);
        g.fill(x + 2, y + 15, x + imageWidth - 2, y + 16, 0xFFE4B824);
        // Radarschirm hinter der Karte
        g.fill(x + MAP_X - 1, y + MAP_Y - 1, x + MAP_X + MAP + 1, y + MAP_Y + MAP + 1, 0xFF3BD45A);
        g.fill(x + MAP_X, y + MAP_Y, x + MAP_X + MAP, y + MAP_Y + MAP, 0xFF07140F);
        for (int k = 15; k < MAP; k += 16) {
            g.fill(x + MAP_X + k, y + MAP_Y, x + MAP_X + k + 1, y + MAP_Y + MAP, 0xFF0F2C20);
            g.fill(x + MAP_X, y + MAP_Y + k, x + MAP_X + MAP, y + MAP_Y + k + 1, 0xFF0F2C20);
        }
        for (Slot s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF14171C);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF77808E);
        }
        // Stromspeicher in Segmenten
        g.fill(x + 5, y + 147, x + 295, y + 160, 0xFF14171C);
        int segments = 48;
        int lit = state == null || state.capacity() == 0 ? 0 : (int) ((long) segments * state.energy() / state.capacity());
        for (int i = 0; i < segments; i++) {
            int colour = i >= lit ? 0xFF242932 : i < 12 ? 0xFFE0402F : i < 28 ? 0xFFF39A1E : 0xFF3BD45A;
            g.fill(x + 6 + i * 6, y + 148, x + 11 + i * 6, y + 159, colour);
        }
        if (state == null) return;
        int size = cell(), gap = size > 5 ? 1 : 0;
        for (int col = 0; col < state.cols(); col++) {
            for (int row = 0; row < state.rows(); row++) {
                int v = value(col, row);
                if (v == 0) continue;
                int cx = mapX() + col * size, cy = mapY() + (state.rows() - 1 - row) * size;
                boolean on = (v & 8) != 0;
                if (on) g.fill(cx, cy, cx + size, cy + size, 0xFFFFFFFF); // heller Rahmen = angewählt
                g.fill(cx + 1, cy + 1, cx + size - gap, cy + size - gap, COLOURS[(v & 7) - 1]);
                if (!on) g.fill(cx + 1, cy + 1, cx + size - gap, cy + size - gap, 0xA0000000);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 5, 0xFFFFFF, false);
        g.drawString(font, "X", 138, 24, 0xE6EAF0, false);
        g.drawString(font, "Z", 138, 44, 0xE6EAF0, false);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.magazine"), 137, 60, 0xE6EAF0, false);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.targeter_short"), 262, 60, 0xE6EAF0, false);
        if (state == null) return;
        g.drawString(font, "Fuel " + number(state.fuel()), 105, 5, 0xFFD24A, false);
        int chosen = 0, ready = 0, total = 0;
        for (byte v : state.cells()) {
            if (v == 0) continue;
            total++;
            if ((v & 8) == 0) continue;
            chosen++;
            if ((v & 7) - 1 == LaunchStationBlockEntity.READY) ready++;
        }
        g.drawCenteredString(font, number(state.energy()) + " / " + number(state.capacity()) + " RF", 150, 150, 0xFFFFFF);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.online", total), 8, 164, 0xE6EAF0, false);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.chosen", chosen), 8, 173, 0xE6EAF0, false);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.ready_count", ready), 8, 182, 0x6EF0A0, false);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.reach", state.reach()), 8, 191, 0xFFD24A, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Fenster des Start-Terminals (Client)
 */
