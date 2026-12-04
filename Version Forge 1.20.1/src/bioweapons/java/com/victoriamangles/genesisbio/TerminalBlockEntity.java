package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.network.PacketDistributor;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Magazin (4 Plätze, Raketen stapelbar) plus Zielgerät. Leere, angewählte Startplätze werden selbst aus dem
 * Magazin nachgeladen. Gemerkt werden das Ziel und die abgewählten Plätze.
 */
public class TerminalBlockEntity extends BlockEntity implements MenuProvider {

    public static final int MAGAZINE = 4, TARGET = 4;

    public final SimpleContainer items = new SimpleContainer(5);
    private final Set<Long> excluded = new HashSet<>();
    private int targetX, targetZ, ticks;
    private boolean hasTarget, powered;
    private int mode, autofuel;
    /** true = alle Raketen zünden im selben Augenblick, sonst nacheinander. */
    private boolean together;

    public void toggleOrder() {
        together = !together;
        setChanged();
    }
    /** Zielladung je Rakete beim Autofuel (0 = aus). */
    public static final int[] FUEL_STEPS = {0, 1_000, 10_000, 100_000, 1_000_000};
    private UUID owner;

    public TerminalBlockEntity(BlockPos pos, BlockState state) {
        super(BioweaponsMod.TERMINAL_BE.get(), pos, state);
        items.addListener(c -> setChanged());
    }

    private LaunchStationBlockEntity front() {
        BlockPos at = TerminalBlock.silo(level, worldPosition, getBlockState().getValue(TerminalBlock.FACING));
        return at != null && level.getBlockEntity(at) instanceof LaunchStationBlockEntity be ? be : null;
    }

    public List<SiloGroup.Member> members() {
        LaunchStationBlockEntity start = front();
        return start == null ? List.of() : SiloGroup.members(level, start, getBlockState().getValue(TerminalBlock.FACING));
    }

    private boolean selected(SiloGroup.Member m) { return !excluded.contains(m.silo().getBlockPos().asLong()); }

    public int x() { return hasTarget ? targetX : worldPosition.getX(); }

    public int z() { return hasTarget ? targetZ : worldPosition.getZ(); }

    /** Punkt, Streuen und ab 15 × 15 Anlagen auch Totenkopf. */
    public void toggleMode() {
        mode = (mode + 1) % (members().size() >= Salvo.SKULL_COUNT ? 3 : 2);
        setChanged();
    }

    public void toggleFuel() {
        autofuel = (autofuel + 1) % FUEL_STEPS.length;
        setChanged();
    }

    private List<FuelTankBlockEntity> tanks(List<SiloGroup.Member> list) {
        return Docks.front(level, list, getBlockState().getValue(TerminalBlock.FACING), FuelTankBlockEntity.class);
    }

    /** Tankt eingelegte, angewählte Raketen aus den Tanks bis zur Zielladung auf. */
    private void refuel(List<SiloGroup.Member> list) {
        int target = FUEL_STEPS[autofuel];
        if (target == 0) return;
        List<FuelTankBlockEntity> tanks = tanks(list);
        for (SiloGroup.Member m : list) {
            if (!selected(m) || !m.silo().loaded()) continue;
            ItemStack rocket = m.silo().items.getItem(LaunchStationBlockEntity.WARHEAD);
            int have = Yield.powder(rocket), need = target - have;
            for (FuelTankBlockEntity tank : tanks) {
                if (need <= 0) break;
                need -= tank.tank.drain(need, IFluidHandler.FluidAction.EXECUTE).getAmount();
            }
            int now = target - Math.max(0, need);
            if (now > have) {
                Yield.set(rocket, now);
                m.silo().setChanged();
            }
        }
    }

    public void tick() {
        if (++ticks % 10 != 0) return;
        refuel(members());
        for (SiloGroup.Member m : members()) {
            if (!selected(m) || m.silo().loaded()) continue;
            for (int i = 0; i < MAGAZINE; i++) {
                ItemStack stack = items.getItem(i);
                if (!LaunchStationBlockEntity.isWarhead(stack)) continue;
                m.silo().insert(stack, false);
                items.setChanged();
                break;
            }
        }
    }

    public void send(ServerPlayer player) {
        List<SiloGroup.Member> list = members();
        byte[] cells = new byte[SiloGroup.MAX_SIDE * SiloGroup.MAX_SIDE];
        int cols = 0, rows = 0, energy = 0, ready = 0;
        for (SiloGroup.Member m : list) {
            cols = Math.max(cols, m.col() + 1);
            rows = Math.max(rows, m.row() + 1);
            energy += m.silo().energy();
            if (selected(m) && m.silo().status() == LaunchStationBlockEntity.READY) ready++;
            // 0 = leer, sonst Zustand + 1, Bit 3 = angewählt
            cells[m.col() + m.row() * SiloGroup.MAX_SIDE] = (byte) (m.silo().status() + 1 | (selected(m) ? 8 : 0));
        }
        BioweaponsMod.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StatusPacket(worldPosition, cols, rows,
                energy, list.size() * LaunchStationBlockEntity.ENERGY_PER_LAUNCH, mode, Salvo.reach(mode, ready),
                autofuel, tanks(list).stream().mapToInt(t -> t.tank.getFluidAmount()).sum(), together, cells));
    }

    public void setTarget(int x, int z, UUID by) {
        targetX = x;
        targetZ = z;
        hasTarget = true;
        owner = by;
        setChanged();
    }

    private void set(SiloGroup.Member m, boolean on) {
        if (on) excluded.remove(m.silo().getBlockPos().asLong());
        else excluded.add(m.silo().getBlockPos().asLong());
        setChanged();
    }

    public void toggle(int col, int row) {
        for (SiloGroup.Member m : members()) if (m.col() == col && m.row() == row) set(m, !selected(m));
    }

    /** Ganze Reihe: ist sie komplett angewählt, wird sie abgewählt, sonst angewählt. */
    public void toggleRow(int row) {
        List<SiloGroup.Member> line = members().stream().filter(m -> m.row() == row).toList();
        boolean on = !line.stream().allMatch(this::selected);
        for (SiloGroup.Member m : line) set(m, on);
    }

    public void selectAll(boolean on) {
        for (SiloGroup.Member m : members()) set(m, on);
    }

    /** Startet alle angewählten, bereiten Plätze kurz nacheinander auf dasselbe Ziel und nennt Hindernisse. */
    public Component launch() {
        if (!hasTarget) return Component.translatable("msg.gpz_bioweapons.no_target");
        Map<LaunchStationBlockEntity.Result, Integer> results = new EnumMap<>(LaunchStationBlockEntity.Result.class);
        List<SiloGroup.Member> salvo = members().stream().filter(this::selected).toList();
        int chosen = salvo.size();
        int ready = (int) salvo.stream().filter(m -> m.silo().status() == LaunchStationBlockEntity.READY).count();
        boolean spread = mode == Salvo.SPREAD, skull = mode == Salvo.SKULL;
        if (skull && ready < Salvo.SKULL_COUNT) return Component.translatable("msg.gpz_bioweapons.skull_needs", Salvo.SKULL_COUNT, ready);
        float power = skull ? Salvo.skullPower(ready) : Salvo.power(spread, ready);
        // Nur Standardraketen (bis 90 Ladung) addieren sich beim Modus Punkt; stärkere wirken nur für sich, ohne Salvenbonus
        int heaviest = 0;
        long sum = 0;
        for (SiloGroup.Member m : salvo) {
            if (m.silo().status() != LaunchStationBlockEntity.READY) continue;
            int charge = Yield.powder(m.silo().items.getItem(LaunchStationBlockEntity.WARHEAD));
            heaviest = Math.max(heaviest, charge);
            sum += Math.max(Yield.STEP, charge);
        }
        boolean combined = false;
        if (!skull && heaviest > Yield.COMBINE_LIMIT) power = 1f;
        else if (mode == Salvo.POINT && ready > 1) {
            int total = (int) Math.min(Yield.MAX, sum);
            power = Math.max(power, Yield.radiusFactor(total));
            combined = true;
            if (total >= Yield.NUCLEAR && level instanceof net.minecraft.server.level.ServerLevel server) {
                Strikes.get(server).expectMushroom(targetX, targetZ);
            }
        }
        // der Kopf steht vom Terminal aus gesehen aufrecht
        double fx = targetX - worldPosition.getX(), fz = targetZ - worldPosition.getZ(), len = Math.hypot(fx, fz);
        if (len < 1) {
            fx = 0;
            fz = -1;
            len = 1;
        }
        fx /= len;
        fz /= len;
        List<double[]> shape = skull ? Skull.points(ready, new java.util.Random()) : List.of();
        int half = skull ? Skull.size(ready) : 0;
        if (mode == Salvo.POINT && ready >= Salvo.MUSHROOM_COUNT && level instanceof net.minecraft.server.level.ServerLevel server) {
            Strikes.get(server).expectMushroom(targetX, targetZ);
        }
        // ohne Gleichzeitig-Schalter nacheinander zünden; auch große Salven sind nach gut zehn Sekunden draußen
        int step = together ? 0 : Math.max(1, Math.min(8, 200 / Math.max(1, ready)));
        int index = 0;
        for (SiloGroup.Member m : salvo) {
            int[] off = spread && ready > 0 ? Salvo.offset(index % ready, ready) : new int[2];
            if (skull && index < shape.size()) {
                double u = shape.get(index)[0] * half, v = shape.get(index)[1] * half;
                off = new int[] {(int) Math.round(-fz * u + fx * v), (int) Math.round(fx * u + fz * v)};
            }
            var result = m.silo().launch(targetX, targetZ, targetX + off[0], targetZ + off[1], owner, power, combined, index * step);
            if (result == LaunchStationBlockEntity.Result.LAUNCHED) index++;
            results.merge(result, 1, Integer::sum);
        }
        var message = Component.translatable("msg.gpz_bioweapons.salvo",
                results.getOrDefault(LaunchStationBlockEntity.Result.LAUNCHED, 0), chosen, targetX, targetZ);
        results.forEach((result, n) -> {
            if (result != LaunchStationBlockEntity.Result.LAUNCHED) message.append(Component.literal(" | "))
                    .append(Component.translatable("msg.gpz_bioweapons.result_" + result.name().toLowerCase(java.util.Locale.ROOT), n));
        });
        return message;
    }

    /** Raketen aus den angewählten Plätzen zurück ins Inventar. */
    public void unload(ServerPlayer player) {
        for (SiloGroup.Member m : members()) {
            if (!selected(m) || !m.silo().loaded()) continue;
            player.getInventory().placeItemBackInInventory(m.silo().items.removeItemNoUpdate(LaunchStationBlockEntity.WARHEAD));
            m.silo().setChanged();
        }
        // sonst lädt das Magazin sie sofort wieder nach
        for (int i = 0; i < MAGAZINE; i++) {
            ItemStack stack = items.removeItemNoUpdate(i);
            if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack);
        }
        setChanged();
    }

    public int fillAll() {
        List<SiloGroup.Member> list = members();
        for (SiloGroup.Member m : list) m.silo().fill();
        return list.size();
    }

    public void redstone(boolean now) {
        if (now && !powered) {
            BlockPos marked = TargeterItem.target(items.getItem(TARGET), level);
            if (marked != null) setTarget(marked.getX(), marked.getZ(), owner);
            launch();
        }
        if (now != powered) {
            powered = now;
            setChanged();
        }
    }

    /** Ein Kabel am Terminal speist ebenfalls den Verbund. */
    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ForgeCapabilities.ENERGY && level != null && !isRemoved()) {
            LaunchStationBlockEntity start = front();
            if (start != null) return start.getCapability(capability, side);
        }
        return super.getCapability(capability, side);
    }

    @Override
    public Component getDisplayName() { return Component.translatable("block.gpz_bioweapons.launch_terminal"); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new TerminalMenu(id, inventory, items, worldPosition, x(), z());
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < items.getContainerSize(); i++) tag.put("slot" + i, items.getItem(i).save(new CompoundTag()));
        tag.putInt("targetX", targetX);
        tag.putInt("targetZ", targetZ);
        tag.putBoolean("hasTarget", hasTarget);
        tag.putBoolean("powered", powered);
        tag.putInt("mode", mode);
        tag.putBoolean("together", together);
        tag.putInt("autofuel", autofuel);
        tag.putLongArray("excluded", excluded.stream().mapToLong(Long::longValue).toArray());
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < items.getContainerSize(); i++) items.setItem(i, ItemStack.of(tag.getCompound("slot" + i)));
        targetX = tag.getInt("targetX");
        targetZ = tag.getInt("targetZ");
        hasTarget = tag.getBoolean("hasTarget");
        powered = tag.getBoolean("powered");
        mode = tag.getInt("mode");
        together = tag.getBoolean("together");
        autofuel = Math.floorMod(tag.getInt("autofuel"), FUEL_STEPS.length);
        excluded.clear();
        for (long l : tag.getLongArray("excluded")) excluded.add(l);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Magazin, Ziel, Auswahl, Salve
 */
