package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class TerminalMenu extends AbstractContainerMenu {

    private static final int OWN = 5;
    public final BlockPos pos;
    public final int startX, startZ;

    public TerminalMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, new SimpleContainer(OWN), buf.readBlockPos(), buf.readInt(), buf.readInt());
    }

    public TerminalMenu(int id, Inventory inventory, Container container, BlockPos pos, int x, int z) {
        super(BioweaponsMod.TERMINAL_MENU.get(), id);
        this.pos = pos;
        this.startX = x;
        this.startZ = z;
        for (int i = 0; i < TerminalBlockEntity.MAGAZINE; i++) {
            addSlot(new Slot(container, i, 137 + i * 18, 71) {
                @Override public boolean mayPlace(ItemStack s) { return LaunchStationBlockEntity.isWarhead(s); }
            });
        }
        addSlot(new Slot(container, TerminalBlockEntity.TARGET, 276, 71) {
            @Override public boolean mayPlace(ItemStack s) { return s.is(BioweaponsMod.TARGETER.get()); }
        });
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 105 + col * 18, 164 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 105 + col * 18, 222));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < OWN) {
            if (!moveItemStackTo(stack, OWN, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, OWN, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64
                && player.level().getBlockState(pos).is(BioweaponsMod.TERMINAL.get());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Fenster-Logik des Start-Terminals
 */
