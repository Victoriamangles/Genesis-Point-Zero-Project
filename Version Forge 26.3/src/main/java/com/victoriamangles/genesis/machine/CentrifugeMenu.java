package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.CentrifugeCore;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Menü der Zentrifuge. Layout (Pixel in der 256×222-GUI): Eingang links, 3 Ausgänge rechts, Spielerinventar unten.
 * Knöpfe: 0 Start, 1 Stopp, 2/3 Temperatur −1/+1, 4/5 Temperatur −5/+5.
 */
public class CentrifugeMenu extends AbstractContainerMenu {

    public static final int IN_X = 26, IN_Y = 62, OUT_X = 206, OUT_Y = 34, INV_X = 48, INV_Y = 140;

    private final CentrifugeBlockEntity be;
    public final ContainerData data;

    /** Client: aus dem Netzwerkpaket. */
    public CentrifugeMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, inv.player.level().getBlockEntity(buf.readBlockPos()) instanceof CentrifugeBlockEntity b ? b : null,
                new SimpleContainerData(7));
    }

    public CentrifugeMenu(int id, Inventory inv, CentrifugeBlockEntity be, ContainerData data) {
        super(GenesisMod.CENTRIFUGE_MENU.get(), id);
        this.be = be;
        this.data = data;
        IItemHandler h = be != null ? be.items : new ItemStackHandler(CentrifugeBlockEntity.SLOTS);
        addSlot(new SlotItemHandler(h, 0, IN_X, IN_Y));
        for (int i = 0; i < 3; i++) addSlot(new SlotItemHandler(h, i + 1, OUT_X, OUT_Y + i * 28) {
            @Override public boolean mayPlace(@NotNull ItemStack stack) { return false; }
        });
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, INV_X + c * 18, INV_Y + 58));
        addDataSlots(data);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null || id < 0 || id > 5) return false;
        be.button(id);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int machine = CentrifugeBlockEntity.SLOTS;
        if (index < machine) {
            if (!moveItemStackTo(stack, machine, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return be != null && !be.isRemoved() && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos())) <= 64;
    }

    // Lesehilfen für die GUI
    public int target() { return data.get(0); }
    public float temp() { return data.get(1) / 10f; }
    public int progress() { return data.get(2); }
    public int energy() { return data.get(3); }
    public CentrifugeCore.Status status() {
        CentrifugeCore.Status[] v = CentrifugeCore.Status.values();
        int i = data.get(4);
        return i >= 0 && i < v.length ? v[i] : CentrifugeCore.Status.STANDBY;
    }
    public int purity() { return data.get(5); }
    public int recipeEnergy() { return data.get(6) * 10; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Menü der Zentrifuge mit Slots, Knöpfen und GUI-Daten (26.3)
 */
