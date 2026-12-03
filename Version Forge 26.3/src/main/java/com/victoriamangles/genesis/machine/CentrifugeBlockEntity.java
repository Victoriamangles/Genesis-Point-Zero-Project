package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.CentrifugeCore;
import com.victoriamangles.genesis.core.CentrifugeRecipes;
import com.victoriamangles.genesis.core.SampleInfo;
import com.victoriamangles.genesis.lab.SampleData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RangedWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

/**
 * Zentrifuge (3.1): Slot 0 Eingang, Slots 1–3 Ausgänge, Forge Energy (20.000 RF Speicher, 200 RF/t Eingang).
 * Die Logik steckt in {@link CentrifugeCore}; hier nur Welt-Anbindung, Speichern und GUI-Daten.
 */
public class CentrifugeBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOT_IN = 0;
    public static final int SLOTS = 4;

    final CentrifugeCore core = new CentrifugeCore();
    private final Random random = new Random();

    public final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) { return slot == SLOT_IN; }
    };

    private final IEnergyStorage energy = new IEnergyStorage() {
        @Override public int receiveEnergy(int max, boolean sim) { int r = core.receiveEnergy(max, sim); if (r > 0 && !sim) setChanged(); return r; }
        @Override public int extractEnergy(int max, boolean sim) { return 0; }
        @Override public int getEnergyStored() { return core.energy; }
        @Override public int getMaxEnergyStored() { return CentrifugeCore.CAPACITY; }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return true; }
    };

    /** Automatisierung: oben/Seiten nur Eingang, unten nur Ausgänge. */
    private final LazyOptional<IItemHandler> inputCap = LazyOptional.of(() -> new RangedWrapper(items, 0, 1));
    private final LazyOptional<IItemHandler> outputCap = LazyOptional.of(() -> new RangedWrapper(items, 1, SLOTS) {
        @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean sim) { return stack; }
    });
    private final LazyOptional<IEnergyStorage> energyCap = LazyOptional.of(() -> energy);

    /** GUI-Werte (Vanilla synchronisiert nur 16 Bit je Wert, alle passen hinein). */
    public final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> core.targetTemp;
                case 1 -> Math.round(core.temp * 10);
                case 2 -> core.progress;
                case 3 -> core.energy;
                case 4 -> core.status.ordinal();
                case 5 -> core.running ? core.currentPurity(io) : core.lastPurity;
                case 6 -> core.recipe == null ? 0 : core.recipe.energy() / 10;
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return 7; }
    };

    private final CentrifugeCore.Io io = new CentrifugeCore.Io() {
        @Override public String inputItem() { return SampleData.path(items.getStackInSlot(SLOT_IN)); }
        @Override public SampleInfo inputInfo() {
            ItemStack s = items.getStackInSlot(SLOT_IN);
            return s.isEmpty() ? null : SampleData.read(s);
        }
        @Override public boolean canOutput(List<CentrifugeRecipes.Output> outs) {
            for (CentrifugeRecipes.Output o : outs) if (!insert(stackFor(o), true).isEmpty()) return false;
            return true;
        }
        @Override public void output(List<CentrifugeRecipes.Output> outs) {
            for (CentrifugeRecipes.Output o : outs) insert(stackFor(o), false);
        }
        @Override public void consumeInput() { items.extractItem(SLOT_IN, 1, false); }
        @Override public float ambientTemp() {
            return level == null ? 20f : level.getBiome(worldPosition).value().getBaseTemperature() * 25f
                    + com.victoriamangles.genesis.core.SeasonRules.ambientOffset(com.victoriamangles.genesis.compat.Seasons.current(level));
        }
        @Override public boolean requireEnergy() { return true; }
        @Override public Random random() { return random; }
        @Override public boolean inputSpoiled() {
            return level != null && com.victoriamangles.genesis.core.CentrifugeRecipes.spoiled(inputItem(), inputInfo(), level.getGameTime(),
                    com.victoriamangles.genesis.GenesisConfig.SAMPLE_SPOIL_MINUTES.get() * 1200L);
        }
    };

    public CentrifugeBlockEntity(BlockPos pos, BlockState state) {
        super(GenesisMod.CENTRIFUGE_BE.get(), pos, state);
    }

    private ItemStack stackFor(CentrifugeRecipes.Output o) {
        ItemStack s = o.item() == null ? items.getStackInSlot(SLOT_IN).copyWithCount(o.count())
                : new ItemStack(GenesisMod.ITEM_MAP.get(o.item()).get(), o.count());
        SampleData.write(s, o.data());
        return s;
    }

    private ItemStack insert(ItemStack stack, boolean sim) {
        ItemStack rest = stack.copy();
        for (int i = 1; i < SLOTS && !rest.isEmpty(); i++) {
            ItemStack cur = items.getStackInSlot(i);
            if (cur.isEmpty()) {
                if (!sim) items.setStackInSlot(i, rest);
                return ItemStack.EMPTY;
            }
            if (ItemStack.isSameItemSameComponents(cur, rest)) {
                int n = Math.min(rest.getCount(), cur.getMaxStackSize() - cur.getCount());
                if (n > 0) {
                    if (!sim) { cur.grow(n); items.setStackInSlot(i, cur); }
                    rest.shrink(n);
                }
            }
        }
        return rest;
    }

    public void serverTick() {
        boolean wasActive = core.status == CentrifugeCore.Status.PROCESSING;
        core.tick(io);
        boolean active = core.status == CentrifugeCore.Status.PROCESSING;
        if (level != null && (wasActive != active || level.getGameTime() % 20 == 0)) {
            BlockState st = getBlockState();
            if (st.getValue(CentrifugeBlock.ACTIVE) != active) level.setBlock(worldPosition, st.setValue(CentrifugeBlock.ACTIVE, active), 3);
        }
        if (level != null && level.getGameTime() % 20 == 0) setChanged();
    }

    /** Knöpfe der GUI (siehe {@link CentrifugeMenu#clickMenuButton}). */
    public void button(int id) {
        switch (id) {
            case 0 -> core.start(io);
            case 1 -> core.stop();
            case 2 -> core.setTarget(core.targetTemp - 1);
            case 3 -> core.setTarget(core.targetTemp + 1);
            case 4 -> core.setTarget(core.targetTemp - 5);
            case 5 -> core.setTarget(core.targetTemp + 5);
            default -> {}
        }
        setChanged();
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    protected void saveAdditional(ValueOutput t) {
        super.saveAdditional(t);
        if (level != null) t.store("items", CompoundTag.CODEC, items.serializeNBT(level.registryAccess()));
        t.putInt("target", core.targetTemp);
        t.putFloat("temp", core.temp);
        t.putInt("progress", core.progress);
        t.putInt("energy", core.energy);
        t.putBoolean("running", core.running);
        t.putDouble("dev", core.deviationSum);
        t.putInt("lastPurity", core.lastPurity);
        if (core.recipe != null) t.putString("recipe", core.recipe.name());
    }

    @Override
    protected void loadAdditional(ValueInput t) {
        super.loadAdditional(t);
        t.read("items", CompoundTag.CODEC).ifPresent(tag -> items.deserializeNBT(t.lookup(), tag));
        core.targetTemp = t.getIntOr("target", 20);
        core.temp = t.getFloatOr("temp", 20f);
        core.progress = t.getIntOr("progress", 0);
        core.energy = t.getIntOr("energy", 0);
        core.running = t.getBooleanOr("running", false);
        core.deviationSum = t.getDoubleOr("dev", 0);
        core.lastPurity = t.getIntOr("lastPurity", -1);
        try {
            core.recipe = t.getString("recipe").map(CentrifugeRecipes.Recipe::valueOf).orElse(null);
        } catch (IllegalArgumentException e) {
            core.recipe = null;
        }
        if (core.running && core.recipe == null) core.running = false;
    }

    /** Abbau: Inhalte fallen heraus (26.3 ruft das vor dem Entfernen auf). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null)
            for (int i = 0; i < items.getSlots(); i++) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), items.getStackInSlot(i));
        super.preRemoveSideEffects(pos, state);
    }

    // ---------------------------------------------------------------- Capabilities

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) return energyCap.cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return (side == Direction.DOWN ? outputCap : inputCap).cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        inputCap.invalidate();
        outputCap.invalidate();
        energyCap.invalidate();
    }

    // ---------------------------------------------------------------- GUI

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.genesis.centrifuge");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new CentrifugeMenu(id, inv, this, data);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Zentrifugen-BlockEntity: Inventar, Energie, Speichern, GUI-Daten (26.3)
 */
