package com.victoriamangles.genesisbio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Links die Karte aller verbundenen Anlagen (unten = Vorderseite), rechts Ziel und Befehle. */
@OnlyIn(Dist.CLIENT)
public class MasterScreen extends Screen {

    private static final int WIDTH = 322, HEIGHT = 196, MAP = 176;
    private static final int[] COLOURS = {0xFFE0402F, 0xFF7C828C, 0xFFF39A1E, 0xFF3BD45A};

    private MasterStatusPacket state;
    private EditBox boxX, boxZ;
    private int left, top, ticks;

    private MasterScreen(MasterStatusPacket state) {
        super(Component.translatable("block.gpz_bioweapons.master_terminal"));
        this.state = state;
    }

    static void receive(MasterStatusPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof MasterScreen screen && screen.state.pos().equals(packet.pos())) screen.state = packet;
        else if (packet.open()) mc.setScreen(new MasterScreen(packet));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        String x = boxX != null ? boxX.getValue() : Integer.toString(state.x());
        String z = boxZ != null ? boxZ.getValue() : Integer.toString(state.z());
        boxX = field(top + 20, x);
        boxZ = field(top + 40, z);
        int bx = left + MAP + 8, bw = WIDTH - MAP - 16;
        button("locate", bx, top + 60, bw, this::locate);
        button("select_all", bx, top + 84, bw / 2 - 1, () -> command(MasterCommandPacket.ALL, 0, 0));
        button("select_none", bx + bw / 2 + 1, top + 84, bw / 2 - 1, () -> command(MasterCommandPacket.NONE, 0, 0));
        button("load_all", bx, top + 106, bw, () -> command(MasterCommandPacket.LOAD, 0, 0));
        button("launch", bx, top + 128, bw, () -> coordinates(MasterCommandPacket.LAUNCH));
    }

    private EditBox field(int y, String value) {
        EditBox box = new EditBox(font, left + MAP + 22, y, WIDTH - MAP - 31, 16, Component.empty());
        box.setMaxLength(9);
        box.setFilter(s -> s.matches("-?\\d*"));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void button(String key, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.translatable("gui.gpz_bioweapons." + key), b -> action.run())
                .bounds(x, y, w, 20).build());
    }

    private void command(int action, int a, int b) {
        BioweaponsMod.CHANNEL.sendToServer(new MasterCommandPacket(state.pos(), action, a, b));
    }

    private void coordinates(int action) {
        try {
            command(action, Integer.parseInt(boxX.getValue()), Integer.parseInt(boxZ.getValue()));
        } catch (NumberFormatException ignored) {
            // leeres Feld: nichts senden
        }
    }

    /** Nimmt den Ort aus dem ersten markierten Zielgerät im Inventar. */
    private void locate() {
        for (ItemStack stack : minecraft.player.getInventory().items) {
            BlockPos pos = stack.getItem() instanceof TargeterItem ? TargeterItem.target(stack, minecraft.level) : null;
            if (pos == null) continue;
            boxX.setValue(Integer.toString(pos.getX()));
            boxZ.setValue(Integer.toString(pos.getZ()));
            coordinates(MasterCommandPacket.TARGET);
            return;
        }
        minecraft.player.displayClientMessage(Component.translatable("msg.gpz_bioweapons.no_marked"), false);
    }

    @Override
    public void tick() {
        boxX.tick();
        boxZ.tick();
        if (++ticks % 20 == 0) command(MasterCommandPacket.REFRESH, 0, 0);
    }

    private int cell() {
        return Math.max(5, Math.min(18, (MAP - 12) / Math.max(1, Math.max(state.cols(), state.rows()))));
    }

    private int mapX() { return left + (MAP - state.cols() * cell()) / 2; }

    private int mapY() { return top + 18 + (MAP - 12 - state.rows() * cell()) / 2; }

    private int value(int col, int row) { return state.cells()[col + row * MasterTerminalBlockEntity.MAX_SIDE]; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int size = cell();
        int col = (int) Math.floor((mx - mapX()) / size), line = (int) Math.floor((my - mapY()) / size);
        int row = state.rows() - 1 - line;
        if (col >= 0 && col < state.cols() && row >= 0 && row < state.rows() && value(col, row) != 0) {
            command(MasterCommandPacket.TOGGLE, col, row);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.fill(left, top, left + WIDTH, top + HEIGHT, 0xFF2B3038);
        g.fill(left + 2, top + 2, left + WIDTH - 2, top + HEIGHT - 2, 0xFFC6CBD2);
        g.fill(left + 2, top + 2, left + WIDTH - 2, top + 15, 0xFF8E1F28);
        g.fill(left + 5, top + 18, left + MAP + 2, top + HEIGHT - 5, 0xFF081412);
        g.drawString(font, title, left + 8, top + 5, 0xFFFFFF, false);
        g.drawString(font, "X", left + MAP + 10, top + 24, 0x202428, false);
        g.drawString(font, "Z", left + MAP + 10, top + 44, 0x202428, false);

        int size = cell(), total = 0, ready = 0, chosen = 0;
        for (int col = 0; col < state.cols(); col++) {
            for (int row = 0; row < state.rows(); row++) {
                int v = value(col, row);
                if (v == 0) continue;
                int x = mapX() + col * size, y = mapY() + (state.rows() - 1 - row) * size;
                boolean on = (v & 8) != 0;
                total++;
                if (on) chosen++;
                if (on && (v & 7) - 1 == LaunchStationBlockEntity.READY) ready++;
                if (on) g.fill(x, y, x + size, y + size, 0xFFFFFFFF); // heller Rahmen = angewählt
                g.fill(x + 1, y + 1, x + size - 1, y + size - 1, COLOURS[(v & 7) - 1]);
                if (!on) g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0x90000000);
            }
        }
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.online", total), left + MAP + 8, top + 154, 0x202428, false);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.chosen", chosen), left + MAP + 8, top + 166, 0x202428, false);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.ready_count", ready), left + MAP + 8, top + 178, 0x1E7A34, false);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Fenster des Master-Terminals (Client)
 */
