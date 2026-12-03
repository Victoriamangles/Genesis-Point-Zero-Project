package com.victoriamangles.genesisbio;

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

@OnlyIn(Dist.CLIENT)
public class LaunchStationScreen extends AbstractContainerScreen<LaunchStationMenu> {

    private static final int BAR_X = 156, BAR_Y = 24, BAR_H = 92;

    private EditBox boxX, boxZ;
    private Button locate;

    public LaunchStationScreen(LaunchStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 224;
        inventoryLabelY = 131;
    }

    @Override
    protected void init() {
        super.init();
        boxX = field(topPos + 24, menu.startX);
        boxZ = field(topPos + 46, menu.startZ);
        locate = addRenderableWidget(Button.builder(Component.translatable("gui.gpz_bioweapons.locate"), b -> locate())
                .bounds(leftPos + 30, topPos + 70, 118, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.gpz_bioweapons.launch"), b -> send())
                .bounds(leftPos + 30, topPos + 94, 118, 20).build());
    }

    private EditBox field(int y, int value) {
        EditBox box = new EditBox(font, leftPos + 56, y, 90, 16, Component.empty());
        box.setMaxLength(9);
        box.setFilter(s -> s.matches("-?\\d*"));
        box.setValue(Integer.toString(value));
        return addRenderableWidget(box);
    }

    /** Ort aus dem eingelegten Zielgerät, oder null. */
    private BlockPos marked() {
        return TargeterItem.target(menu.slots.get(LaunchStationBlockEntity.TARGET).getItem(), minecraft.level);
    }

    private void locate() {
        BlockPos pos = marked();
        if (pos == null) return;
        boxX.setValue(Integer.toString(pos.getX()));
        boxZ.setValue(Integer.toString(pos.getZ()));
    }

    private void send() {
        try {
            BioweaponsMod.CHANNEL.sendToServer(new LaunchPacket(menu.pos, Integer.parseInt(boxX.getValue()), Integer.parseInt(boxZ.getValue())));
        } catch (NumberFormatException ignored) {
            // leeres Feld: nichts senden
        }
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
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B3038);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFC6CBD2);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + 16, 0xFF8E1F28);
        g.fill(x + 6, y + 117, x + 170, y + 128, 0xFF081412);
        for (Slot s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF3A404A);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B919B);
        }
        // Strombalken
        g.fill(x + BAR_X - 1, y + BAR_Y - 1, x + BAR_X + 13, y + BAR_Y + BAR_H + 1, 0xFF3A404A);
        g.fill(x + BAR_X, y + BAR_Y, x + BAR_X + 12, y + BAR_Y + BAR_H, 0xFF14161A);
        int h = BAR_H * menu.energy() / LaunchStationBlockEntity.ENERGY_PER_LAUNCH;
        g.fillGradient(x + BAR_X, y + BAR_Y + BAR_H - h, x + BAR_X + 12, y + BAR_Y + BAR_H, 0xFFFF5A46, 0xFF8E1F28);
        for (int k = 8; k < BAR_H; k += 8) g.fill(x + BAR_X, y + BAR_Y + k, x + BAR_X + 12, y + BAR_Y + k + 1, 0x66000000);
    }

    private Component status() {
        if (menu.cooldown() > 0) return Component.translatable("gui.gpz_bioweapons.ready_in", menu.cooldown() / 20 + 1);
        if (!LaunchStationBlockEntity.isWarhead(menu.slots.get(0).getItem())) return Component.translatable("msg.gpz_bioweapons.no_warhead");
        if (menu.energy() < LaunchStationBlockEntity.ENERGY_PER_LAUNCH)
            return Component.translatable("gui.gpz_bioweapons.charging", menu.energy(), LaunchStationBlockEntity.ENERGY_PER_LAUNCH);
        return Component.translatable("gui.gpz_bioweapons.ready");
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 5, 0xFFFFFF, false);
        g.drawString(font, "X", 44, 28, 0x202428, false);
        g.drawString(font, "Z", 44, 50, 0x202428, false);
        g.drawString(font, "RF", BAR_X, 117 - 100, 0x202428, false);
        g.drawString(font, status(), 9, 119, 0x6EF0A0, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x202428, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        String[] keys = {"warhead", "fuel", "targeter"};
        for (int i = 0; i < 3; i++) {
            Slot s = menu.slots.get(i);
            if (!s.hasItem() && isHovering(s.x, s.y, 16, 16, mouseX, mouseY))
                g.renderTooltip(font, Component.translatable("gui.gpz_bioweapons.slot_" + keys[i]), mouseX, mouseY);
        }
        if (isHovering(BAR_X, BAR_Y, 12, BAR_H, mouseX, mouseY)) {
            g.renderTooltip(font, Component.literal(menu.energy() + " / " + LaunchStationBlockEntity.ENERGY_PER_LAUNCH + " RF"), mouseX, mouseY);
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Terminal-Fenster der Startanlage (Client)
 */
