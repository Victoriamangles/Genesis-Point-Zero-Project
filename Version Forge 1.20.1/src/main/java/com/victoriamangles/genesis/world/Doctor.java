package com.victoriamangles.genesis.world;

import com.google.common.collect.ImmutableSet;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.GenesisIds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Beruf „Arzt“: Arbeitsplatz ist der Desinfector; verkauft Tests, Medikamente und Impfstoffe. */
public final class Doctor {

    private Doctor() {}

    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(ForgeRegistries.POI_TYPES, GenesisIds.MODID);
    private static final DeferredRegister<VillagerProfession> JOBS =
            DeferredRegister.create(ForgeRegistries.VILLAGER_PROFESSIONS, GenesisIds.MODID);

    public static final RegistryObject<PoiType> SITE = POIS.register("doctor", () -> new PoiType(
            ImmutableSet.copyOf(GenesisMod.BLOCK_MAP.get("desinfector").get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final RegistryObject<VillagerProfession> PROFESSION = JOBS.register("doctor", () -> new VillagerProfession(
            "genesis:doctor", poi -> poi.is(SITE.getKey()), poi -> poi.is(SITE.getKey()),
            ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_CLERIC));

    public static void register(IEventBus modBus) {
        POIS.register(modBus);
        JOBS.register(modBus);
        MinecraftForge.EVENT_BUS.addListener(Doctor::trades);
    }

    private static void trades(VillagerTradesEvent event) {
        if (event.getType() != PROFESSION.get()) return;
        var t = event.getTrades();
        t.get(1).add(sell("rapid_test", 4, 3));
        t.get(1).add(buy("soap", 4, 1));
        t.get(2).add(sell("antipyretic", 4, 4));
        t.get(2).add(sell("insect_repellent", 2, 4));
        t.get(3).add(sell("antibiotic", 2, 8));
        t.get(3).add(sell("antiviral", 2, 8));
        t.get(4).add(sell("antimycotic", 2, 8));
        t.get(4).add(sell("antiparasitic", 2, 8));
        t.get(5).add(sell("vaccine_viral", 1, 16));
        t.get(5).add(sell("vaccine_bacterial", 1, 16));
    }

    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, id));
    }

    private static VillagerTrades.ItemListing sell(String id, int count, int emeralds) {
        return (entity, random) -> new MerchantOffer(new ItemStack(Items.EMERALD, emeralds), new ItemStack(item(id), count), 8, 5, 0.05f);
    }

    private static VillagerTrades.ItemListing buy(String id, int count, int emeralds) {
        return (entity, random) -> new MerchantOffer(new ItemStack(item(id), count), new ItemStack(Items.EMERALD, emeralds), 12, 3, 0.05f);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Dorfbewohner-Beruf Arzt mit Handelsangeboten (1.20.1)
 */
