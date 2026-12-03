package com.victoriamangles.genesisbio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Verbunden sind Anlagen, die direkt nebeneinander oder hintereinander stehen (Abstand der Mitten: 3 Blöcke),
 * höchstens 32 × 32. Gemerkt werden das gemeinsame Ziel und die abgewählten Anlagen; neue sind angewählt.
 */
public class MasterTerminalBlockEntity extends BlockEntity {

    public static final int MAX_SIDE = 32;
    private static final int PITCH = SiloLayout.WIDTH;

    /** Eine Anlage mit ihrem Platz auf der Karte (Spalte nach rechts, Reihe nach hinten). */
    public record Member(LaunchStationBlockEntity silo, int col, int row) {}

    private final Set<Long> excluded = new HashSet<>();
    private int targetX, targetZ;
    private boolean hasTarget, powered;
    private UUID owner;

    public MasterTerminalBlockEntity(BlockPos pos, BlockState state) { super(BioweaponsMod.MASTER_BE.get(), pos, state); }

    @Nullable
    private LaunchStationBlockEntity siloAt(BlockPos centre) {
        if (!level.isLoaded(centre)) return null;
        BlockState state = level.getBlockState(centre);
        if (!state.is(BioweaponsMod.STATION.get())) return null;
        BlockPos origin = LaunchStationBlock.terminal(state, centre);
        return level.getBlockEntity(origin) instanceof LaunchStationBlockEntity be && be.pad().equals(centre) ? be : null;
    }

    public List<Member> members() {
        List<Member> out = new ArrayList<>();
        Direction facing = getBlockState().getValue(TerminalBlock.FACING);
        BlockPos first = TerminalBlock.silo(level, worldPosition, facing);
        if (first == null || !(level.getBlockEntity(first) instanceof LaunchStationBlockEntity start)) return out;
        Direction back = facing.getOpposite(), right = back.getClockWise();
        BlockPos base = start.pad();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        queue.add(new int[] {0, 0});
        seen.add(0L);
        int minC = 0, maxC = 0, minR = 0, maxR = 0;
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            LaunchStationBlockEntity silo = siloAt(base.relative(right, at[0] * PITCH).relative(back, at[1] * PITCH));
            if (silo == null) continue;
            int c0 = Math.min(minC, at[0]), c1 = Math.max(maxC, at[0]), r0 = Math.min(minR, at[1]), r1 = Math.max(maxR, at[1]);
            if (c1 - c0 >= MAX_SIDE || r1 - r0 >= MAX_SIDE) continue;
            minC = c0;
            maxC = c1;
            minR = r0;
            maxR = r1;
            out.add(new Member(silo, at[0], at[1]));
            for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int c = at[0] + step[0], r = at[1] + step[1];
                if (seen.add((long) c << 32 | (r & 0xffffffffL))) queue.add(new int[] {c, r});
            }
        }
        int dc = minC, dr = minR;
        out.replaceAll(m -> new Member(m.silo, m.col - dc, m.row - dr));
        return out;
    }

    private boolean selected(Member m) { return !excluded.contains(m.silo.getBlockPos().asLong()); }

    private int x() { return hasTarget ? targetX : worldPosition.getX(); }

    private int z() { return hasTarget ? targetZ : worldPosition.getZ(); }

    /** Schickt den Stand an den Spieler; {@code open} öffnet das Fenster. */
    public void send(ServerPlayer player, boolean open) {
        List<Member> list = members();
        byte[] cells = new byte[MAX_SIDE * MAX_SIDE];
        int cols = 0, rows = 0;
        for (Member m : list) {
            cols = Math.max(cols, m.col + 1);
            rows = Math.max(rows, m.row + 1);
        }
        for (Member m : list) {
            // 0 = leer, sonst Zustand + 1, Bit 3 = angewählt
            cells[m.col + m.row * MAX_SIDE] = (byte) (m.silo.status(x(), z()) + 1 | (selected(m) ? 8 : 0));
        }
        BioweaponsMod.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new MasterStatusPacket(worldPosition, open, x(), z(), cols, rows, cells));
    }

    public void setTarget(int x, int z, UUID by) {
        targetX = x;
        targetZ = z;
        hasTarget = true;
        owner = by;
        setChanged();
    }

    /** Anlage auf der Karte an- oder abwählen. */
    public void toggle(int col, int row) {
        for (Member m : members()) {
            if (m.col != col || m.row != row) continue;
            long key = m.silo.getBlockPos().asLong();
            if (!excluded.remove(key)) excluded.add(key);
            setChanged();
        }
    }

    public void selectAll(boolean on) {
        excluded.clear();
        if (!on) for (Member m : members()) excluded.add(m.silo.getBlockPos().asLong());
        setChanged();
    }

    /** Startet alle angewählten, bereiten Anlagen im selben Augenblick auf dasselbe Ziel. */
    public Component launch() {
        if (!(level instanceof ServerLevel)) return Component.empty();
        if (!hasTarget) return Component.translatable("msg.gpz_bioweapons.no_target");
        List<Member> ready = new ArrayList<>();
        int chosen = 0;
        for (Member m : members()) {
            if (!selected(m)) continue;
            chosen++;
            if (m.silo.status(targetX, targetZ) == LaunchStationBlockEntity.READY) ready.add(m);
        }
        int started = 0;
        Component problem = null;
        for (Member m : ready) {
            m.silo.setTarget(targetX, targetZ, owner);
            int before = m.silo.items.getItem(LaunchStationBlockEntity.WARHEAD).getCount();
            Component answer = m.silo.launch();
            if (m.silo.items.getItem(LaunchStationBlockEntity.WARHEAD).getCount() < before) started++;
            else problem = answer;
        }
        if (started == 0 && problem != null) return problem;
        return Component.translatable("msg.gpz_bioweapons.salvo", started, chosen, targetX, targetZ);
    }

    /** Belädt alle angewählten Anlagen aus dem Inventar des Spielers. */
    public Component load(ServerPlayer player) {
        boolean creative = player.getAbilities().instabuild;
        int loaded = 0;
        for (Member m : members()) {
            if (!selected(m)) continue;
            LaunchStationBlockEntity silo = m.silo;
            double distance = Math.hypot((double) x() - silo.getBlockPos().getX(), (double) z() - silo.getBlockPos().getZ());
            int need = LaunchStationBlockEntity.fuelNeeded(Math.min(distance, LaunchStationBlockEntity.MAX_RANGE));
            for (ItemStack stack : player.getInventory().items) {
                if (stack.isEmpty()) continue;
                if (LaunchStationBlockEntity.isWarhead(stack) && silo.items.getItem(LaunchStationBlockEntity.WARHEAD).isEmpty()) {
                    silo.insert(stack, creative);
                    loaded++;
                } else if (stack.is(Items.GUNPOWDER)) {
                    silo.topUpFuel(stack, need - silo.items.getItem(LaunchStationBlockEntity.FUEL).getCount(), creative);
                }
            }
        }
        return Component.translatable("msg.gpz_bioweapons.loaded", loaded);
    }

    /** Nur für die Test-Energiezelle. */
    public int fillAll() {
        List<Member> list = members();
        for (Member m : list) m.silo.fill();
        return list.size();
    }

    public void redstone(boolean now) {
        if (now && !powered) launch();
        if (now != powered) {
            powered = now;
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("targetX", targetX);
        tag.putInt("targetZ", targetZ);
        tag.putBoolean("hasTarget", hasTarget);
        tag.putBoolean("powered", powered);
        tag.putLongArray("excluded", excluded.stream().mapToLong(Long::longValue).toArray());
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        targetX = tag.getInt("targetX");
        targetZ = tag.getInt("targetZ");
        hasTarget = tag.getBoolean("hasTarget");
        powered = tag.getBoolean("powered");
        excluded.clear();
        for (long l : tag.getLongArray("excluded")) excluded.add(l);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Verbund finden, Ziel und Auswahl merken, Salve starten
 */
