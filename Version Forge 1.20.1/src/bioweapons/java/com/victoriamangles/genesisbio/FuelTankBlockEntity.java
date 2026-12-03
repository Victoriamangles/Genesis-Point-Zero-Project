package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public class FuelTankBlockEntity extends BlockEntity {

    public static final int CAPACITY = 1_000_000;

    public final FluidTank tank = new FluidTank(CAPACITY, stack -> stack.getFluid() == RocketFuel.STILL.get()) {
        @Override
        protected void onContentsChanged() { setChanged(); }
    };
    private LazyOptional<FluidTank> handler = LazyOptional.of(() -> tank);

    public FuelTankBlockEntity(BlockPos pos, BlockState state) {
        super(BioweaponsMod.TANK_BE.get(), pos, state);
    }

    /** Nur für die Test-Energiezelle. */
    public void fill() {
        tank.setFluid(new FluidStack(RocketFuel.STILL.get(), CAPACITY));
        setChanged();
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER && !isRemoved()) return handler.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        handler.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        handler = LazyOptional.of(() -> tank);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("tank", tank.writeToNBT(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        tank.readFromNBT(tag.getCompound("tank"));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Treibstofftank 1.000.000 mB
 */
