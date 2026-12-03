package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.RangedWrapper;

import java.util.List;

/**
 * Energie: Forge Energy (RF/FE) in den Stromspeicher des Verbunds. Items: Raketen in das Magazin des Terminals
 * (und wieder heraus). Flüssigkeit: Treibstoff in die Tanks vorne am Verbund.
 */
public class PortBlockEntity extends BlockEntity {

    private int ticks;
    private final IFluidHandler fuel = new IFluidHandler() {
        @Override public int getTanks() { return 1; }

        @Override
        public FluidStack getFluidInTank(int tank) {
            int sum = tanks().stream().mapToInt(t -> t.tank.getFluidAmount()).sum();
            return sum == 0 ? FluidStack.EMPTY : new FluidStack(RocketFuel.STILL.get(), sum);
        }

        @Override public int getTankCapacity(int tank) { return tanks().size() * FuelTankBlockEntity.CAPACITY; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return stack.getFluid() == RocketFuel.STILL.get(); }

        @Override
        public int fill(FluidStack stack, FluidAction action) {
            int done = 0;
            for (FuelTankBlockEntity t : tanks()) {
                if (done >= stack.getAmount()) break;
                FluidStack rest = stack.copy();
                rest.setAmount(stack.getAmount() - done);
                done += t.tank.fill(rest, action);
            }
            return done;
        }

        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
    };

    public PortBlockEntity(BlockPos pos, BlockState state) {
        super(BioweaponsMod.PORT_BE.get(), pos, state);
    }

    private DockBlock.Kind kind() { return ((DockBlock) getBlockState().getBlock()).kind; }

    private Direction facing() { return getBlockState().getValue(DockBlock.FACING); }

    private LaunchStationBlockEntity silo() {
        BlockPos at = TerminalBlock.silo(level, worldPosition, facing());
        return at != null && level.getBlockEntity(at) instanceof LaunchStationBlockEntity be ? be : null;
    }

    private <T extends BlockEntity> List<T> docked(Class<T> type) {
        LaunchStationBlockEntity start = silo();
        return start == null ? List.of() : Docks.front(level, SiloGroup.members(level, start, facing()), facing(), type);
    }

    private List<FuelTankBlockEntity> tanks() { return docked(FuelTankBlockEntity.class); }

    private IItemHandler magazine() {
        List<TerminalBlockEntity> terminals = docked(TerminalBlockEntity.class);
        return terminals.isEmpty() ? null
                : new RangedWrapper(new InvWrapper(terminals.get(0).items), 0, TerminalBlockEntity.MAGAZINE) {
                    @Override public boolean isItemValid(int slot, ItemStack stack) { return LaunchStationBlockEntity.isWarhead(stack); }

                    @Override
                    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                        return isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
                    }
                };
    }

    /** Item-Port: holt Raketen selbst aus Kisten, die daneben stehen. */
    public void pull() {
        if (++ticks % 20 != 0) return;
        IItemHandler target = magazine();
        if (target == null) return;
        for (Direction side : Direction.values()) {
            BlockEntity other = level.getBlockEntity(worldPosition.relative(side));
            if (other == null || other instanceof PortBlockEntity || other instanceof TerminalBlockEntity
                    || other instanceof LaunchStationBlockEntity) continue;
            IItemHandler source = other.getCapability(ForgeCapabilities.ITEM_HANDLER, side.getOpposite()).orElse(null);
            if (source == null) continue;
            for (int i = 0; i < source.getSlots(); i++) {
                ItemStack offer = source.extractItem(i, 64, true);
                if (!LaunchStationBlockEntity.isWarhead(offer)) continue;
                int moved = offer.getCount() - ItemHandlerHelper.insertItemStacked(target, offer, true).getCount();
                if (moved <= 0) continue;
                ItemHandlerHelper.insertItemStacked(target, source.extractItem(i, moved, false), false);
                return;
            }
        }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (level != null && !isRemoved() && getBlockState().getBlock() instanceof DockBlock) {
            if (capability == ForgeCapabilities.ENERGY && kind() == DockBlock.Kind.ENERGY) {
                LaunchStationBlockEntity silo = silo();
                if (silo != null) return silo.getCapability(capability, side);
            }
            if (capability == ForgeCapabilities.ITEM_HANDLER && kind() == DockBlock.Kind.ITEM) {
                IItemHandler magazine = magazine();
                if (magazine != null) return LazyOptional.of(() -> magazine).cast();
            }
            if (capability == ForgeCapabilities.FLUID_HANDLER && kind() == DockBlock.Kind.FLUID) {
                return LazyOptional.of(() -> fuel).cast();
            }
        }
        return super.getCapability(capability, side);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Energie-, Item- und Fluessigkeitsanschluss
 */
