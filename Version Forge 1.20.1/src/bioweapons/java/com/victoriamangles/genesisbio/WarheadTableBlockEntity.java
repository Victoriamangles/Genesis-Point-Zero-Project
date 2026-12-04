package com.victoriamangles.genesisbio;

import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.warhead.WarheadPayload;
import com.victoriamangles.genesis.lab.SampleData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Hülle, TNT, Schießpulver (Zähler), Stahlplatten und ein Sprengkopf ergeben eine Rakete; aus 10 Konzentraten entsteht der Sprengkopf. */
public class WarheadTableBlockEntity extends BlockEntity implements MenuProvider {

    public static final int CARD = 0, CASING = 1, TNT = 2, POWDER = 3, STEEL = 4, AGENT = 5, OUTPUT = 6, SLOTS = 7;
    public static final int PLATES = 4, CLOSING_TICKS = 60, DOSES = 10, PRESS_TICKS = 50;

    public final SimpleContainer items = new SimpleContainer(SLOTS);

    /** Stahlbarren anderer Mods (Mekanism, Thermal, Create-Zusätze) gelten wie Eisen. */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> STEEL_TAG = net.minecraft.tags.ItemTags.create(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("forge", "ingots/steel"));

    /** Rohre, Kabel und AE2: einfüllen nach Slot-Regel, herausholen nur das fertige Stück. */
    private final class Automation extends net.minecraftforge.items.wrapper.InvWrapper {
        Automation() { super(items); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return slot != CARD && accepts(slot, stack); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }
    }

    private net.minecraftforge.common.util.LazyOptional<net.minecraftforge.items.IItemHandler> automation =
            net.minecraftforge.common.util.LazyOptional.of(Automation::new);

    @Override
    public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(
            net.minecraftforge.common.capabilities.Capability<T> capability, net.minecraft.core.Direction side) {
        if (capability == net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER && !isRemoved()) return automation.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        automation.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        automation = net.minecraftforge.common.util.LazyOptional.of(Automation::new);
    }
    private int powder, closing, doses, pressing;
    /** Erreger des gesammelten Konzentrats ("" = leer) */
    private String doseKey = "";
    private ItemStack pending = ItemStack.EMPTY, pressed = ItemStack.EMPTY;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) { return i == 0 ? powder & 0xFFFF : i == 1 ? closing : i == 2 ? powder >>> 16 : i == 3 ? doses : pressing; }
        @Override public void set(int i, int v) { }
        @Override public int getCount() { return 5; }
    };

    public WarheadTableBlockEntity(BlockPos pos, BlockState state) {
        super(BioweaponsMod.TABLE_BE.get(), pos, state);
        items.addListener(c -> setChanged());
    }

    private static boolean is(ItemStack stack, String id) { return id.equals(SampleData.path(stack)); }

    public static boolean accepts(int slot, ItemStack s) {
        return switch (slot) {
            case CARD -> GenesisRegistries.payloadByCard(s) != null;
            case CASING -> is(s, "bioagent_casing_rpg") || is(s, "bioagent_casing_grenade");
            case TNT -> s.is(Items.TNT);
            case POWDER -> Powder.value(s) > 0;
            case STEEL -> s.is(Items.IRON_INGOT) || s.is(STEEL_TAG);
            case AGENT -> is(s, "pathogen_concentrate");
            default -> false;
        };
    }

    /** Erreger eines Konzentrats oder "". */
    private static String keyOf(ItemStack s) {
        if (!is(s, "pathogen_concentrate")) return "";
        String key = SampleData.read(s).pathogen;
        return key == null ? "" : key;
    }

    /** Menü-Knöpfe: 0 = montieren, 1 = Pulver und Konzentrat zurück, 2 = Sprengkopf bauen. */
    public void button(int id, Player player) {
        if (id == 0) assemble(player);
        else if (id == 1 && closing == 0) {
            Powder.stacks(powder).forEach(s -> player.getInventory().placeItemBackInInventory(s));
            powder = 0;
            returnDoses().forEach(s -> player.getInventory().placeItemBackInInventory(s));
            setChanged();
        } else if (id == 2) press();
    }

    private java.util.List<ItemStack> returnDoses() {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        var item = com.victoriamangles.genesis.GenesisMod.ITEM_MAP.get("pathogen_concentrate");
        if (doses > 0 && item != null) {
            ItemStack stack = new ItemStack(item.get(), doses);
            var info = new com.victoriamangles.genesis.core.SampleInfo();
            info.pathogen = doseKey;
            SampleData.write(stack, info);
            out.add(stack);
        }
        doses = 0;
        doseKey = "";
        return out;
    }

    /** Aus {@link #DOSES} Konzentraten desselben Erregers wird die eingefärbte Raketenspitze. */
    private void press() {
        WarheadPayload payload = GenesisRegistries.payloadByKey(doseKey);
        if (payload == null || doses < DOSES || closing > 0 || pressing > 0 || !items.getItem(CARD).isEmpty()) return;
        doses = 0;
        doseKey = "";
        pressing = PRESS_TICKS;
        pressed = new ItemStack(payload.card().get());
        sound(SoundEvents.PISTON_EXTEND);
    }

    private void assemble(Player player) {
        if (closing > 0 || pressing > 0 || !items.getItem(OUTPUT).isEmpty()) return;
        boolean grenade = is(items.getItem(CASING), "bioagent_casing_grenade");
        WarheadPayload payload = grenade ? GenesisRegistries.payloadByKey(doseKey) : GenesisRegistries.payloadByCard(items.getItem(CARD));
        if (payload == null || items.getItem(CASING).isEmpty()
                || !grenade && (items.getItem(TNT).isEmpty() || powder < Yield.STEP || items.getItem(STEEL).getCount() < PLATES)) return;
        ItemStack made = new ItemStack((grenade ? payload.grenade() : payload.rocket()).get());
        items.removeItem(CASING, 1);
        if (grenade) {
            if (--doses <= 0) {
                doses = 0;
                doseKey = "";
            }
            items.setItem(OUTPUT, made);
            sound(SoundEvents.BREWING_STAND_BREW);
            return;
        }
        items.removeItem(CARD, 1);
        items.removeItem(TNT, 1);
        items.removeItem(STEEL, PLATES);
        Yield.set(made, powder);
        powder = 0;
        pending = made;
        closing = CLOSING_TICKS;
        sound(SoundEvents.BREWING_STAND_BREW);
    }

    private void sound(SoundEvent event) {
        level.playSound(null, worldPosition, event, SoundSource.BLOCKS, 0.7f, 1f);
        setChanged();
    }

    public void tick() {
        ItemStack feed = items.getItem(POWDER);
        if (!feed.isEmpty() && powder < Yield.MAX && closing == 0) {
            int value = Powder.value(feed);
            int n = Math.min(feed.getCount(), (Yield.MAX - powder + value - 1) / value);
            powder = (int) Math.min(Yield.MAX, powder + (long) n * value);
            items.removeItem(POWDER, n);
            sound(SoundEvents.SAND_PLACE);
        }
        ItemStack input = items.getItem(AGENT);
        String key = keyOf(input);
        if (doses < DOSES && GenesisRegistries.payloadByKey(key) != null && (doses == 0 || key.equals(doseKey))) {
            int n = Math.min(input.getCount(), DOSES - doses);
            doses += n;
            doseKey = key;
            items.removeItem(AGENT, n);
            sound(SoundEvents.BOTTLE_EMPTY);
        }
        if (pressing > 0 && --pressing == 0) {
            items.setItem(CARD, pressed);
            pressed = ItemStack.EMPTY;
            sound(SoundEvents.PISTON_CONTRACT);
        }
        if ((closing > 0 || pressing > 0) && level.getGameTime() % 3 == 0
                && level instanceof net.minecraft.server.level.ServerLevel server) sparks(server);
        if (closing > 0) {
            if (closing % 15 == 0) level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.2f, 1.6f);
            if (--closing == 0) {
                items.setItem(OUTPUT, pending);
                pending = ItemStack.EMPTY;
                sound(SoundEvents.PLAYER_LEVELUP);
            }
        }
        show();
    }

    /** Schweißfunken an den beiden Werkzeugspitzen. */
    private void sparks(net.minecraft.server.level.ServerLevel server) {
        net.minecraft.core.Direction facing = getBlockState().getValue(WarheadTableBlock.FACING);
        for (double[] tip : new double[][] {{-8.0 / 16, 31.0 / 16, 23.0 / 16}, {29.0 / 16, 30.5 / 16, 22.0 / 16}}) {
            double dx = tip[0] - 0.5, dz = tip[2] - 0.5;
            double x = switch (facing) { case EAST -> -dz; case SOUTH -> -dx; case WEST -> dz; default -> dx; };
            double z = switch (facing) { case EAST -> dx; case SOUTH -> -dz; case WEST -> -dx; default -> dz; };
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5 + x,
                    worldPosition.getY() + tip[1], worldPosition.getZ() + 0.5 + z, 4, 0.04, 0.03, 0.04, 0.15);
        }
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition).inflate(7, 4, 7);
    }

    /** Die Etappe auf dem Tisch folgt dem Inhalt. */
    private void show() {
        int stage = 0;
        String pathogen = null;
        WarheadPayload payload = GenesisRegistries.payloadByCard(items.getItem(CARD));
        WarheadPayload done = GenesisRegistries.payloadByRocket(items.getItem(OUTPUT));
        ItemStack casing = items.getItem(CASING);
        if (closing > 0) {
            stage = 5;
            WarheadPayload sealing = GenesisRegistries.payloadByRocket(pending);
            pathogen = sealing == null ? null : sealing.key();
        } else if (done != null) {
            stage = 6;
            pathogen = done.key();
        } else if (is(casing, "bioagent_casing_grenade")) {
            stage = 7;
        } else if (!casing.isEmpty()) {
            stage = 1;
            if (!items.getItem(TNT).isEmpty()) {
                stage = 2;
                if (powder >= Yield.STEP) {
                    stage = 3;
                    if (items.getItem(STEEL).getCount() >= PLATES) {
                        stage = 4;
                        if (payload != null) {
                            stage = 5;
                            pathogen = payload.key();
                        }
                    }
                }
            }
        }
        BlockState state = getBlockState();
        BlockState next = state.setValue(WarheadTableBlock.STAGE, stage)
                .setValue(WarheadTableBlock.AGENT, pathogen == null ? 0 : BioRocket.agentOf(pathogen))
                .setValue(WarheadTableBlock.WORKING, closing > 0 || pressing > 0);
        if (next != state) level.setBlock(worldPosition, next, 3);
    }

    /** Beim Abriss fällt alles heraus. */
    public void drop() {
        for (int i = 0; i < SLOTS; i++) Block.popResource(level, worldPosition, items.removeItemNoUpdate(i));
        Block.popResource(level, worldPosition, pending);
        Block.popResource(level, worldPosition, pressed);
        pressed = ItemStack.EMPTY;
        returnDoses().forEach(s -> Block.popResource(level, worldPosition, s));
        pending = ItemStack.EMPTY;
        Powder.stacks(powder).forEach(s -> Block.popResource(level, worldPosition, s));
        powder = 0;
    }

    @Override
    public Component getDisplayName() { return Component.translatable("block.genesis.military_warheads_table"); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new WarheadMenu(id, inventory, items, data, worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < SLOTS; i++) tag.put("slot" + i, items.getItem(i).save(new CompoundTag()));
        tag.put("pending", pending.save(new CompoundTag()));
        tag.putInt("powder", powder);
        tag.putInt("closing", closing);
        tag.put("pressed", pressed.save(new CompoundTag()));
        tag.putInt("pressing", pressing);
        tag.putInt("doses", doses);
        tag.putString("doseKey", doseKey);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < SLOTS; i++) items.setItem(i, ItemStack.of(tag.getCompound("slot" + i)));
        pending = ItemStack.of(tag.getCompound("pending"));
        powder = tag.getInt("powder");
        closing = tag.getInt("closing");
        pressed = ItemStack.of(tag.getCompound("pressed"));
        pressing = tag.getInt("pressing");
        doses = tag.getInt("doses");
        doseKey = tag.getString("doseKey");
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Montagetisch: Teile, Pulverzaehler, Montage
 */
