package com.victoriamangles.genesis.machine;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.CentrifugeCore;
import com.victoriamangles.genesis.core.CentrifugeRecipes;
import com.victoriamangles.genesis.core.GeneticsEnums.GeneRarity;
import com.victoriamangles.genesis.core.LabMachineCore;
import com.victoriamangles.genesis.core.LabRecipes;
import com.victoriamangles.genesis.lab.SampleData;
import com.victoriamangles.genesis.pathogen.Contamination;
import net.minecraftforge.registries.ForgeRegistries;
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
 * Labor-Maschine (Inkubator / DNA Analyser / DNA Breeder): Eingänge 0..n-1, ein Ausgang, Forge Energy.
 * Die Logik steckt in {@link LabMachineCore}; die Maschine ergibt sich aus dem Block.
 */
public class LabMachineBlockEntity extends BlockEntity implements MenuProvider {

    public static final int DATA = 7;

    public final LabRecipes.Machine machine;
    final LabMachineCore core;
    private final Random random = new Random();
    public final ItemStackHandler items;
    private final int out;

    private final IEnergyStorage energy = new IEnergyStorage() {
        @Override public int receiveEnergy(int max, boolean sim) { int r = core.receiveEnergy(max, sim); if (r > 0 && !sim) setChanged(); return r; }
        @Override public int extractEnergy(int max, boolean sim) { return 0; }
        @Override public int getEnergyStored() { return core.energy; }
        @Override public int getMaxEnergyStored() { return CentrifugeCore.CAPACITY; }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return true; }
    };

    private final LazyOptional<IItemHandler> inputCap;
    private final LazyOptional<IItemHandler> outputCap;
    private final LazyOptional<IEnergyStorage> energyCap = LazyOptional.of(() -> energy);

    /** GUI-Werte: Soll, Ist×10, Fortschritt, RF, Status, Reinheit, fehlendes Gen-Material. */
    public final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> core.targetTemp;
                case 1 -> Math.round(core.temp * 10);
                case 2 -> core.progress;
                case 3 -> core.energy;
                case 4 -> core.status.ordinal();
                case 5 -> core.running ? core.currentPurity(io) : core.lastPurity;
                case 6 -> machine == LabRecipes.Machine.BREEDER ? LabRecipes.missingDna(io.input(0)) : 0;
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return DATA; }
    };

    private final LabMachineCore.Io io = new LabMachineCore.Io() {
        @Override public LabRecipes.Stack input(int slot) {
            ItemStack s = items.getStackInSlot(slot);
            if (s.isEmpty()) return LabRecipes.Stack.EMPTY;
            String id = SampleData.path(s);
            if (machine == LabRecipes.Machine.GALENICA) id = String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem()));
            else if (machine == LabRecipes.Machine.DESINFECTOR && slot == 0 && Contamination.contaminated(s)) id = LabRecipes.CONTAMINATED;
            return new LabRecipes.Stack(id, s.getCount(), SampleData.read(s));
        }
        @Override public boolean canOutput(List<CentrifugeRecipes.Output> outs) {
            for (CentrifugeRecipes.Output o : outs) if (!items.insertItem(out, stackFor(o), true).isEmpty()) return false;
            return true;
        }
        @Override public void output(List<CentrifugeRecipes.Output> outs) {
            for (CentrifugeRecipes.Output o : outs) items.insertItem(out, stackFor(o), false);
        }
        @Override public void consume(int slot, int count) { items.extractItem(slot, count, false); }
        @Override public float ambientTemp() {
            return level == null ? 20f : level.getBiome(worldPosition).value().getBaseTemperature() * 25f
                    + com.victoriamangles.genesis.core.SeasonRules.ambientOffset(com.victoriamangles.genesis.compat.Seasons.current(level));
        }
        @Override public Random random() { return random; }
        @Override public boolean inputSpoiled() {
            com.victoriamangles.genesis.core.LabRecipes.Stack in = input(0);
            return level != null && in != null && com.victoriamangles.genesis.core.CentrifugeRecipes.spoiled(in.item(), in.info(), level.getGameTime(),
                    com.victoriamangles.genesis.GenesisConfig.SAMPLE_SPOIL_MINUTES.get() * 1200L);
        }
        @Override public double successRate(GeneRarity r) { return GenesisConfig.breedSuccess(r); }
    };

    public LabMachineBlockEntity(BlockPos pos, BlockState state) {
        super(GenesisMod.LAB_MACHINE_BE.get(), pos, state);
        machine = state.getBlock() instanceof LabMachineBlock b ? b.machine : LabRecipes.Machine.INCUBATOR;
        core = new LabMachineCore(machine);
        out = machine.inputs;
        items = new ItemStackHandler(machine.inputs + 1) {
            @Override protected void onContentsChanged(int slot) { setChanged(); }
            @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) { return true; } // Ausgang sperren GUI-Slot und Automatisierungs-Hülle
        };
        inputCap = LazyOptional.of(() -> new RangedWrapper(items, 0, out));
        outputCap = LazyOptional.of(() -> new RangedWrapper(items, out, out + 1) {
            @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean sim) { return stack; }
        });
    }

    private ItemStack stackFor(CentrifugeRecipes.Output o) {
        if (o.item().equals(LabRecipes.CLEANED)) { // gereinigte Kopie der Waffe (alle übrigen Daten bleiben)
            ItemStack clean = items.getStackInSlot(0).copy();
            Contamination.clean(clean);
            return clean;
        }
        ItemStack s = new ItemStack(GenesisMod.ITEM_MAP.get(o.item()).get(), o.count());
        SampleData.write(s, o.data());
        return s;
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

    /** Knöpfe: 0 Start, 1 Stopp, 2/3 Temperatur −1/+1, 4/5 −5/+5 (nur Inkubator). */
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
        if (core.program != null) t.putString("program", core.program);
    }

    @Override
    protected void loadAdditional(ValueInput t) {
        super.loadAdditional(t);
        t.read("items", CompoundTag.CODEC).ifPresent(tag -> items.deserializeNBT(t.lookup(), tag));
        core.targetTemp = t.getIntOr("target", 37);
        core.temp = t.getFloatOr("temp", 20f);
        core.progress = t.getIntOr("progress", 0);
        core.energy = t.getIntOr("energy", 0);
        core.running = t.getBooleanOr("running", false);
        core.deviationSum = t.getDoubleOr("dev", 0);
        core.lastPurity = t.getIntOr("lastPurity", -1);
        core.program = t.getString("program").orElse(null);
        if (core.running && core.program == null) core.running = false;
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
        return Component.translatable("block.genesis." + machine.id);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new LabMachineMenu(id, inv, machine, this, data);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: BlockEntity der Labor-Maschinen: Inventar, Energie, Speichern, GUI-Daten (26.3)
 */
