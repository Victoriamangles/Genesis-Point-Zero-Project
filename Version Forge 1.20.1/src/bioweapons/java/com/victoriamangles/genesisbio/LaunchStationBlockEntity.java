package com.victoriamangles.genesisbio;

import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.warhead.WarheadPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Nur die Datenzelle hält Rakete und Strom. Der Stromanschluss jedes Teils speist den ganzen Verbund:
 * ein 2×2-Silo fasst und braucht also 4 × 15.000 RF.
 */
public class LaunchStationBlockEntity extends BlockEntity {

    public static final int MAX_RANGE = 1000;
    public static final int COOLDOWN = 200;
    /** Strom (FE/RF), den jede gestartete Rakete verbraucht. */
    public static final int ENERGY_PER_LAUNCH = 15_000;
    private static final int MAX_INPUT = 1_000;
    public static final int WARHEAD = 0;
    /** Zustände für das Terminal. */
    public static final int NOTHING = 0, NO_POWER = 1, NOT_LOADED = 2, READY = 3;

    public enum Result { LAUNCHED, NO_ROCKET, NO_POWER, BLOCKED, WAIT, TOO_FAR }

    /** Slot 0: die Rakete. Die weiteren Plätze bleiben nur für alte Welten (Inhalt fällt beim Abriss heraus). */
    public final SimpleContainer items = new SimpleContainer(3);
    private int energy, cooldown;
    private List<LaunchStationBlockEntity> group;
    private long groupTime;

    /** Strom des ganzen Verbunds, wie ihn Kabel sehen. */
    private final IEnergyStorage pooled = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int left = Math.max(0, amount);
            for (LaunchStationBlockEntity silo : group()) {
                int take = Math.min(Math.min(left, MAX_INPUT), ENERGY_PER_LAUNCH - silo.energy);
                if (take <= 0) continue;
                if (!simulate) {
                    silo.energy += take;
                    silo.setChanged();
                }
                left -= take;
            }
            return Math.max(0, amount) - left;
        }

        @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return group().stream().mapToInt(s -> s.energy).sum(); }
        @Override public int getMaxEnergyStored() { return group().size() * ENERGY_PER_LAUNCH; }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return true; }
    };
    private LazyOptional<IEnergyStorage> powerCapability = LazyOptional.of(() -> pooled);

    public LaunchStationBlockEntity(BlockPos pos, BlockState state) {
        super(BioweaponsMod.STATION_BE.get(), pos, state);
        items.addListener(c -> setChanged());
    }

    /** Anlagen des Verbunds, eine Sekunde lang gemerkt. */
    private List<LaunchStationBlockEntity> group() {
        if (level == null) return List.of(this);
        if (group == null || level.getGameTime() - groupTime >= 20 || group.stream().anyMatch(BlockEntity::isRemoved)) {
            group = new ArrayList<>();
            for (SiloGroup.Member m : SiloGroup.members(level, this, getBlockState().getValue(LaunchStationBlock.FACING))) group.add(m.silo());
            if (group.isEmpty()) group.add(this);
            groupTime = level.getGameTime();
        }
        return group;
    }

    public BlockPos pad() { return LaunchStationBlock.padCentre(getBlockState(), worldPosition); }

    public int energy() { return energy; }

    /** Nur für die Test-Energiezelle. */
    public void fill() {
        energy = ENERGY_PER_LAUNCH;
        setChanged();
    }

    public static boolean isWarhead(ItemStack stack) {
        return GenesisRegistries.payloadByRocket(stack) != null;
    }

    public boolean loaded() { return isWarhead(items.getItem(WARHEAD)); }

    /** Rot: weder Rakete noch Strom; grau: kein Strom; orange: keine Rakete (oder noch gesperrt); grün: startbereit. */
    public int status() {
        if (energy < ENERGY_PER_LAUNCH) return loaded() ? NO_POWER : NOTHING;
        return loaded() && cooldown == 0 && level.canSeeSky(pad().above(SiloLayout.HEIGHT)) ? READY : NOT_LOADED;
    }

    /** Legt eine Rakete aus dem Stapel ein, wenn der Platz frei ist. */
    public void insert(ItemStack stack, boolean creative) {
        if (isWarhead(stack) && items.getItem(WARHEAD).isEmpty()) {
            items.setItem(WARHEAD, creative ? stack.copyWithCount(1) : stack.split(1));
        }
    }

    /** @param combined true = {@code power} enthält die Ladung schon (summierte Salve) */
    public Result launch(int aimX, int aimZ, int x, int z, UUID owner, float power, boolean combined, int wait) {
        if (!(level instanceof ServerLevel server)) return Result.WAIT;
        ItemStack warhead = items.getItem(WARHEAD);
        if (!isWarhead(warhead)) return Result.NO_ROCKET;
        if (energy < ENERGY_PER_LAUNCH) return Result.NO_POWER;
        if (cooldown > 0) return Result.WAIT;
        double distance = Math.hypot((double) x - worldPosition.getX(), (double) z - worldPosition.getZ());
        // die Reichweite zählt bis zum Zielpunkt, nicht bis zur gestreuten Einschlagstelle
        if (Math.hypot((double) aimX - worldPosition.getX(), (double) aimZ - worldPosition.getZ()) > MAX_RANGE || !server.getWorldBorder().isWithinBounds(new BlockPos(x, 64, z))) return Result.TOO_FAR;
        BlockPos pad = pad();
        if (!server.canSeeSky(pad.above(SiloLayout.HEIGHT))) return Result.BLOCKED;

        String pathogen = GenesisRegistries.payloadByRocket(warhead).key();
        // mehr Pulver = größerer Einschlag; beim Totenkopf (power < 1) bleibt das Bild klein
        int powder = Yield.powder(warhead);
        if (power >= 1f && !combined) {
            power *= Yield.radiusFactor(powder);
            if (powder >= Yield.NUCLEAR) Strikes.get(server).expectMushroom(x, z);
        }
        warhead.shrink(1);
        energy -= ENERGY_PER_LAUNCH;
        cooldown = COOLDOWN;
        setChanged();
        Vec3 nozzle = new Vec3(pad.getX() + 0.5, pad.getY() + 0.625, pad.getZ() + 0.5);
        if (distance <= BioweaponsConfig.ARC_RANGE.get()) {
            // nahes Ziel: sichtbar im Bogen hinfliegen; der Zielchunk wird für die Bodenhöhe geladen
            server.getChunk(x >> 4, z >> 4);
            int ground = server.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            server.addFreshEntity(BioRocket.arc(server, nozzle, new Vec3(x + 0.5, ground, z + 0.5), pathogen, owner).power(power).fat(Yield.fat(powder)).wait(wait));
        } else {
            // weites Ziel: steigen, verschwinden, über dem Ziel herabstürzen
            Flights.get(server).add(x, z, pathogen, owner, 100 + (int) (distance / 2) + wait + FlightPath.LIFT_TICKS, power);
            server.addFreshEntity(BioRocket.ascending(server, nozzle.x, nozzle.y, nozzle.z, BioRocket.agentOf(pathogen)).fat(Yield.fat(powder)).wait(wait));
        }
        return Result.LAUNCHED;
    }

    public void tick() {
        if (cooldown > 0) cooldown--;
        ItemStack warhead = items.getItem(WARHEAD);
        WarheadPayload payload = GenesisRegistries.payloadByRocket(warhead);
        // 1..3 Sorte, je Dickenstufe um 3 versetzt
        int agent = payload == null ? 0 : BioRocket.agentOf(payload.key()) + BioRocket.AGENTS.length * Yield.fat(Yield.powder(warhead));
        if (level != null && shown != agent) showRocket(agent);
    }

    /** Welche Rakete in der Anlage steht (0 keine); der Client zeichnet sie. */
    private int shown;

    public int shown() { return shown; }

    private void showRocket(int agent) {
        shown = agent;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("shown", shown);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) { shown = tag.getInt("shown"); }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection,
                             net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition).inflate(6, 8, 6);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ForgeCapabilities.ENERGY && level != null && !isRemoved()
                && getBlockState().getBlock() instanceof LaunchStationBlock) {
            if (getBlockState().getValue(LaunchStationBlock.CELL) == SiloLayout.TERMINAL) return powerCapability.cast();
            BlockPos origin = LaunchStationBlock.terminal(getBlockState(), worldPosition);
            if (level.getBlockEntity(origin) instanceof LaunchStationBlockEntity anchor && anchor != this) {
                return anchor.getCapability(capability, side);
            }
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        powerCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        powerCapability = LazyOptional.of(() -> pooled);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < items.getContainerSize(); i++) tag.put("slot" + i, items.getItem(i).save(new CompoundTag()));
        tag.putInt("cooldown", cooldown);
        tag.putInt("energy", energy);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < items.getContainerSize(); i++) items.setItem(i, ItemStack.of(tag.getCompound("slot" + i)));
        cooldown = tag.getInt("cooldown");
        energy = Math.min(ENERGY_PER_LAUNCH, tag.getInt("energy"));
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Ein Startplatz: Rakete, Strom, Start
 */
