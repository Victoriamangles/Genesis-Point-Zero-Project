package com.victoriamangles.genesisbio;

import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.warhead.WarheadPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Oben die Rakete im Schnitt: jede Sektion erscheint, sobald ihr Teil eingelegt ist. */
@OnlyIn(Dist.CLIENT)
public class WarheadScreen extends AbstractContainerScreen<WarheadMenu> {

    private Button assemble, tipButton;

    public WarheadScreen(WarheadMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 230;
        imageHeight = 242;
    }

    @Override
    protected void init() {
        super.init();
        tipButton = addRenderableWidget(Button.builder(Component.translatable("gui.gpz_bioweapons.make_tip"), b -> press(2))
                .bounds(leftPos + 108, topPos + 19, 76, 16).build());
        assemble = addRenderableWidget(Button.builder(Component.translatable("gui.gpz_bioweapons.assemble"), b -> press(0))
                .bounds(leftPos + 138, topPos + 129, 80, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.gpz_bioweapons.powder_back"), b -> press(1))
                .bounds(leftPos + 12, topPos + 129, 80, 18).build());
    }

    private void press(int id) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }

    private boolean has(int slot) { return menu.slots.get(slot).hasItem(); }

    private boolean grenade() {
        var id = com.victoriamangles.genesis.lab.SampleData.path(menu.slots.get(WarheadTableBlockEntity.CASING).getItem());
        return "bioagent_casing_grenade".equals(id);
    }

    /** Erstes fehlendes Teil oder null. */
    private String missing() {
        if (!has(WarheadTableBlockEntity.CASING)) return "casing";
        if (!grenade()) {
            if (!has(WarheadTableBlockEntity.TNT)) return "tnt";
            if (menu.powder() < Yield.STEP) return "powder";
            if (menu.slots.get(WarheadTableBlockEntity.STEEL).getItem().getCount() < WarheadTableBlockEntity.PLATES) return "steel";
        }
        if (grenade()) return menu.doses() > 0 ? null : "agent";
        if (has(WarheadTableBlockEntity.CARD)) return null;
        return menu.doses() < WarheadTableBlockEntity.DOSES ? "agent" : "card";
    }

    @Override
    public void containerTick() {
        super.containerTick();
        assemble.active = missing() == null && menu.data.get(1) == 0 && !menu.pressing() && !has(WarheadTableBlockEntity.OUTPUT);
        tipButton.active = menu.doses() >= WarheadTableBlockEntity.DOSES && !has(WarheadTableBlockEntity.CARD)
                && menu.data.get(1) == 0 && !menu.pressing();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF14171C);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFF3A414D);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + 15, 0xFF8E1F28);
        g.fill(x + 2, y + 15, x + imageWidth - 2, y + 16, 0xFFE4B824);
        // Rakete im Schnitt, Spitze rechts
        WarheadPayload payload = GenesisRegistries.payloadByCard(menu.slots.get(WarheadTableBlockEntity.CARD).getItem());
        int tip = payload == null ? 0xFF565C68 : 0xFF000000 | payload.colour();
        boolean casing = has(WarheadTableBlockEntity.CASING) && !grenade();
        boolean busy = menu.data.get(1) > 0, finished = has(WarheadTableBlockEntity.OUTPUT);
        int hull = casing || busy || finished ? 0xFFC8CCD2 : 0xFF4A515E;
        g.fill(x + 24, y + 44, x + 170, y + 72, hull);
        g.fill(x + 27, y + 47, x + 170, y + 69, 0xFF1C2027);
        g.fill(x + 16, y + 36, x + 30, y + 44, hull);
        g.fill(x + 16, y + 72, x + 30, y + 80, hull);
        for (int i = 0; i < 28; i++) {                       // Spitze
            int half = 14 - i / 2;
            g.fill(x + 170 + i, y + 58 - half, x + 171 + i, y + 58 + half, tip);
        }
        if (has(WarheadTableBlockEntity.TNT)) section(g, 29, 56, 0xFFD2402E);
        int powder = menu.powder();
        if (powder > 0) {                                    // Pulver füllt sich mit der Menge
            section(g, 59, 59 + Math.max(2, (int) (46 * Math.log(powder) / Math.log(Yield.MAX))), powder >= Yield.NUCLEAR ? 0xFFE0A020 : 0xFF77777E);
        }
        if (menu.slots.get(WarheadTableBlockEntity.STEEL).getItem().getCount() >= WarheadTableBlockEntity.PLATES) {
            for (int px : new int[] {56, 106, 138}) section(g, px, px + 3, 0xFFEDEFF3);
            section(g, 112, 136, 0xFF2E7A52);
        }
        if (payload != null) section(g, 143, 168, tip);
        if (finished && !grenade()) {
            g.fill(x + 27, y + 47, x + 170, y + 69, 0xFFDADDE2);
        }
        if (busy) g.fill(x + 24, y + 74, x + 24 + 146 * (WarheadTableBlockEntity.CLOSING_TICKS - menu.data.get(1))
                / WarheadTableBlockEntity.CLOSING_TICKS, y + 77, 0xFF3BD45A);
        for (Slot s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF14171C);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF77808E);
        }
    }

    private void section(GuiGraphics g, int from, int to, int colour) {
        g.fill(leftPos + from, topPos + 49, leftPos + to, topPos + 67, colour);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 5, 0xFFFFFF, false);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.doses", menu.doses(), WarheadTableBlockEntity.DOSES),
                12, 22, menu.doses() >= WarheadTableBlockEntity.DOSES ? 0x9FE8B8 : 0xE6EAF0, false);
        int powder = menu.powder();
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.powder", powder, Yield.MAX), 12, 105, 0xE6EAF0, false);
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.strength", String.format(java.util.Locale.GERMANY, "%,.0f",
                Yield.strength(powder)), Math.round(BioweaponsConfig.STRENGTH.get() * 2 * Yield.radiusFactor(powder))),
                12, 116, powder >= Yield.NUCLEAR ? 0xFFD24A : 0x9FE8B8, false);
        String missing = menu.data.get(1) > 0 ? "sealing" : has(WarheadTableBlockEntity.OUTPUT) ? "take" : missing();
        g.drawString(font, Component.translatable("gui.gpz_bioweapons.need_" + (missing == null ? "ready" : missing)),
                12, 149, 0xFFD24A, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < WarheadTableBlockEntity.SLOTS) {
            String[] names = {"card", "casing", "tnt", "powder", "steel", "agent", "take"};
            g.renderTooltip(font, Component.translatable("gui.gpz_bioweapons.need_" + names[hoveredSlot.index]), mouseX, mouseY);
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Fenster des Montagetischs (Client)
 */
