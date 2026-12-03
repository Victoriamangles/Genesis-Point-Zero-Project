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
import net.minecraft.world.item.Items;

public class LaunchStationMenu extends AbstractContainerMenu {

    private final ContainerData data;
    public final BlockPos pos;
    public final int startX, startZ;

    public LaunchStationMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, new SimpleContainer(3), new SimpleContainerData(2), buf.readBlockPos(), buf.readInt(), buf.readInt());
    }

    public LaunchStationMenu(int id, Inventory inventory, Container container, ContainerData data, BlockPos pos, int x, int z) {
        super(BioweaponsMod.STATION_MENU.get(), id);
        this.data = data;
        this.pos = pos;
        this.startX = x;
        this.startZ = z;
        addSlot(new Slot(container, 0, 8, 24) {
            @Override public int getMaxStackSize() { return 1; }
            @Override public boolean mayPlace(ItemStack s) { return LaunchStationBlockEntity.isWarhead(s); }
        });
        addSlot(new Slot(container, 1, 8, 46) {
            @Override public boolean mayPlace(ItemStack s) { return s.is(Items.GUNPOWDER); }
        });
        addSlot(new Slot(container, 2, 8, 72) {
            @Override public boolean mayPlace(ItemStack s) { return s.is(BioweaponsMod.TARGETER.get()); }
        });
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 142 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 200));
        addDataSlots(data);
    }

    public int cooldown() { return data.get(0); }

    public int energy() { return data.get(1); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 3) {
            if (!moveItemStackTo(stack, 3, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 3, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64
                && player.level().getBlockState(pos).is(BioweaponsMod.STATION.get());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Fenster-Logik der Abschussstation
 */
