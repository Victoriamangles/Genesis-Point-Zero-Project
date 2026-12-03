package com.victoriamangles.genesisbio;

import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.core.LabRecipes;
import com.victoriamangles.genesis.machine.LabMachineBlock;
import com.victoriamangles.genesis.pathogen.Bioagents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Kampfstoffe und Warheads-Tisch. Die IDs bleiben „genesis:...“, damit vorhandene
 * Welten und Rezepte weiter passen. Sie werden in die Listen der Hauptmod eingetragen, deren Maschinen sie nutzen.
 */
public final class BioContent {

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, GenesisIds.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GenesisIds.MODID);


    static {
        for (GenesisIds.Entry e : GenesisIds.BLOCKS) {
            if (!GenesisMod.isAddonContent(e) || e.id().equals("bioagent_dispenser")) continue;
            RegistryObject<Block> block = BLOCKS.register(e.id(), () -> {
                BlockBehaviour.Properties p = BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion();
                return e.id().equals("military_warheads_table") ? new WarheadTableBlock(p)
                        : new LabMachineBlock(p, LabRecipes.Machine.byId(e.id()));
            });
            GenesisMod.BLOCK_MAP.put(e.id(), block);
            GenesisMod.ITEM_MAP.put(e.id(), ITEMS.register(e.id(), () -> new BlockItem(block.get(), new Item.Properties())));
        }
        for (GenesisIds.Entry e : GenesisIds.ITEMS) {
            if (GenesisMod.isAddonContent(e) && !removed(e.id())) GenesisMod.ITEM_MAP.put(e.id(), ITEMS.register(e.id(), () -> create(e)));
        }
    }

    /** Gestrichen: Werfer, Kampfstoff-Pfeile (später Munition für Waffen-Mods) und ihre Hülle. */
    private static boolean removed(String id) {
        return id.equals("bioagent_launcher") || id.startsWith("bioagent_arrow_") || id.equals("bioagent_casing_arrow");
    }

    private static Item create(GenesisIds.Entry e) {
        Item.Properties props = new Item.Properties();
        if (e.id().startsWith("bioagent_grenade_")) return new Bioagents.GrenadeAgent(props.stacksTo(e.maxStack()));
        return new Item(props.stacksTo(e.maxStack()));
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    private BioContent() {}
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Registrierung der Kampfstoff-Inhalte im Add-on
 */
