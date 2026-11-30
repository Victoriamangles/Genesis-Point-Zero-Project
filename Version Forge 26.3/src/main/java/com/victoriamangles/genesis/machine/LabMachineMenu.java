package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.CentrifugeCore;
import com.victoriamangles.genesis.core.LabRecipes;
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
 * Menü der Labor-Maschinen. Eingänge links untereinander, Ausgang rechts, Spielerinventar unten (256×222 wie Zentrifuge).
 */
public class LabMachineMenu extends AbstractContainerMenu {

    public static final int IN_X = 26, IN_Y = 34, OUT_X = 206, OUT_Y = 62, INV_X = 48, INV_Y = 140;

    public final LabRecipes.Machine machine;
    private final LabMachineBlockEntity be;
    public final ContainerData data;
    private final int machineSlots;

    /** Client: Maschine aus dem Netzwerkpaket. */
    public LabMachineMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, LabRecipes.Machine.values()[buf.readVarInt()], null, new SimpleContainerData(LabMachineBlockEntity.DATA));
    }

    public LabMachineMenu(int id, Inventory inv, LabRecipes.Machine machine, LabMachineBlockEntity be, ContainerData data) {
        super(GenesisMod.LAB_MACHINE_MENU.get(), id);
        this.machine = machine;
        this.be = be;
        this.data = data;
        machineSlots = machine.inputs + 1;
        IItemHandler h = be != null ? be.items : new ItemStackHandler(machineSlots);
        for (int i = 0; i < machine.inputs; i++) addSlot(new SlotItemHandler(h, i, IN_X, IN_Y + i * 28));
        addSlot(new SlotItemHandler(h, machine.inputs, OUT_X, OUT_Y) {
            @Override public boolean mayPlace(@NotNull ItemStack stack) { return false; }
        });
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, INV_X + c * 18, INV_Y + 58));
        addDataSlots(data);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null || id < 0 || id > 5 || (id > 1 && !machine.temperature)) return false;
        be.button(id);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < machineSlots) {
            if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, machine.inputs, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || (!be.isRemoved() && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos())) <= 64);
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
    public int missingDna() { return data.get(6); }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Menü der Labor-Maschinen mit Slots, Knöpfen und GUI-Daten (26.3)
 */
