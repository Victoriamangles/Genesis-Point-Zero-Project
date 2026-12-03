package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class WarheadMenu extends AbstractContainerMenu {

    /** Lage der Plätze: Karte, Hülle, TNT, Pulver, Stahl, Konzentrat, Ergebnis. */
    private static final int[][] AT = {{190, 24}, {16, 84}, {52, 84}, {92, 84}, {138, 84}, {182, 84}, {107, 130}};

    public final BlockPos pos;
    public final ContainerData data;

    public WarheadMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, new SimpleContainer(WarheadTableBlockEntity.SLOTS), new SimpleContainerData(5), buf.readBlockPos());
    }

    public WarheadMenu(int id, Inventory inventory, Container container, ContainerData data, BlockPos pos) {
        super(BioweaponsMod.WARHEAD_MENU.get(), id);
        this.pos = pos;
        this.data = data;
        for (int i = 0; i < WarheadTableBlockEntity.SLOTS; i++) {
            int slot = i;
            addSlot(new Slot(container, i, AT[i][0], AT[i][1]) {
                @Override public boolean mayPlace(ItemStack s) { return WarheadTableBlockEntity.accepts(slot, s); }
            });
        }
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 35 + col * 18, 160 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 35 + col * 18, 218));
        addDataSlots(data);
    }

    /** Der Zähler passt nicht in einen Datenwert, er kommt in zwei Hälften. */
    public int powder() { return data.get(0) & 0xFFFF | (data.get(2) & 0xFFFF) << 16; }

    public int doses() { return data.get(3); }

    public boolean pressing() { return data.get(4) > 0; }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!player.level().isClientSide && player.level().getBlockEntity(pos) instanceof WarheadTableBlockEntity table) {
            table.button(id, player);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int own = WarheadTableBlockEntity.SLOTS;
        if (index < own) {
            if (!moveItemStackTo(stack, own, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, own, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 100
                && player.level().getBlockState(pos).getBlock() instanceof WarheadTableBlock;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Fenster-Logik des Montagetischs
 */
