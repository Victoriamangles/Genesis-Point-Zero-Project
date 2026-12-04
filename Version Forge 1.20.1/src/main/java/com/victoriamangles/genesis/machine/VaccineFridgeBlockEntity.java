package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.GenesisMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Inhalt des Impfstoff-Kühlschranks. */
public class VaccineFridgeBlockEntity extends BlockEntity implements MenuProvider {

    final SimpleContainer items = new SimpleContainer(27) {
        @Override
        public void setChanged() {
            super.setChanged();
            VaccineFridgeBlockEntity.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.distanceToSqr(worldPosition.getCenter()) <= 64;
        }
    };

    public VaccineFridgeBlockEntity(BlockPos pos, BlockState state) {
        super(GenesisMod.VACCINE_FRIDGE_BE.get(), pos, state);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        NonNullList<ItemStack> list = NonNullList.withSize(27, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, list);
        for (int i = 0; i < 27; i++) items.setItem(i, list.get(i));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        NonNullList<ItemStack> list = NonNullList.withSize(27, ItemStack.EMPTY);
        for (int i = 0; i < 27; i++) list.set(i, items.getItem(i));
        ContainerHelper.saveAllItems(tag, list);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.genesis.vaccine_fridge");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return ChestMenu.threeRows(id, inventory, items);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Speicher des Impfstoff-Kühlschranks (1.20.1)
 */
