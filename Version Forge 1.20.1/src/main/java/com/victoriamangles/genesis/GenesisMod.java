package com.victoriamangles.genesis;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import com.mojang.logging.LogUtils;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.client.GenesisClient;
import com.victoriamangles.genesis.gene.GenePurgeItem;
import com.victoriamangles.genesis.lab.LabItem;
import com.victoriamangles.genesis.lab.SyringeItem;
import com.victoriamangles.genesis.machine.CentrifugeBlock;
import com.victoriamangles.genesis.machine.CentrifugeBlockEntity;
import com.victoriamangles.genesis.machine.LabMachineBlock;
import com.victoriamangles.genesis.machine.LabMachineBlockEntity;
import com.victoriamangles.genesis.machine.LabMachineMenu;
import com.victoriamangles.genesis.gene.GeneSyringeItem;
import com.victoriamangles.genesis.core.LabRecipes;
import com.victoriamangles.genesis.machine.CentrifugeMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.fml.loading.FMLEnvironment;
import com.victoriamangles.genesis.pathogen.MaskItem;
import com.victoriamangles.genesis.pathogen.MedicineItem;
import com.victoriamangles.genesis.pathogen.ThermometerItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Einstiegspunkt von Genesis Point Zero für Minecraft 1.20.1 / Forge 47.4.10.
 * Registriert alle Items und Blöcke aus der gemeinsamen Liste {@link GenesisIds},
 * den Creative Tab, die Config und die Spieler-Daten.
 */
@Mod(GenesisIds.MODID)
public final class GenesisMod {

    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GenesisIds.MODID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, GenesisIds.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GenesisIds.MODID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, GenesisIds.MODID);
    /** Marker for a herpes outbreak; effects are synced, so the client slows mining too. */
    public static final RegistryObject<MobEffect> HERPES_OUTBREAK = EFFECTS.register("herpes_outbreak",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0xB0405A) {});
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, GenesisIds.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, GenesisIds.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, GenesisIds.MODID);

    /** Husten bei Corona; Platzhalter-Klang in sounds.json, eigene .ogg später unter gleichem Namen. */
    public static final RegistryObject<SoundEvent> CORONA_COUGH = SOUNDS.register("corona_cough",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "corona_cough")));
    /** Kratzen beim Herpes-Ausbruch; Platzhalter-Klang in sounds.json. */
    public static final RegistryObject<SoundEvent> HERPES_SCRATCH = SOUNDS.register("herpes_scratch",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "herpes_scratch")));

    /** Alle registrierten Items in Listen-Reihenfolge (ID → Objekt). */
    public static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    /** Alle registrierten Blöcke (ID → Objekt). */
    public static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();

    /** Kampfstoffe und ihre Maschinen meldet das Add-on „GPZ Bioweapons“ an (gleiche IDs, unter „genesis“). */
    public static boolean isAddonContent(GenesisIds.Entry e) {
        return e.group() == GenesisIds.Group.BIOAGENT || e.id().equals("military_warheads_table") || e.id().equals("bioagent_dispenser");
    }

    static {
        // Maschinenblöcke: Zentrifuge, Labor-Maschinen (Inkubator/Analyser/Breeder), übrige vorerst einfache Metallblöcke
        for (GenesisIds.Entry e : GenesisIds.BLOCKS) {
            if (isAddonContent(e)) continue;
            RegistryObject<Block> block = BLOCKS.register(e.id(), () -> {
                BlockBehaviour.Properties p = BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion() /* eigene Modelle, keine vollen Würfel */;
                if (e.id().equals("centrifuge")) return new CentrifugeBlock(p);
                if (e.id().equals("vaccine_fridge")) return new com.victoriamangles.genesis.machine.VaccineFridgeBlock(p);
                if (java.util.Set.of("microscope", "hospital_bed", "prep_table", "electron_microscope", "pcr_cycler", "elisa_reader", "sequencer", "health_office").contains(e.id())) return new com.victoriamangles.genesis.machine.WardBlock(p, e.id());
                LabRecipes.Machine m = LabRecipes.Machine.byId(e.id());
                return m != null ? new LabMachineBlock(p, m) : new Block(p);
            });
            BLOCK_MAP.put(e.id(), block);
            ITEM_MAP.put(e.id(), ITEMS.register(e.id(), () -> new BlockItem(block.get(), new Item.Properties())));
        }
        for (GenesisIds.Entry e : GenesisIds.ITEMS) {
            if (isAddonContent(e)) continue;
            ITEM_MAP.put(e.id(), ITEMS.register(e.id(), () -> createItem(e)));
        }
    }

    public static final RegistryObject<BlockEntityType<CentrifugeBlockEntity>> CENTRIFUGE_BE = BLOCK_ENTITIES.register("centrifuge",
            () -> BlockEntityType.Builder.of(CentrifugeBlockEntity::new, BLOCK_MAP.get("centrifuge").get()).build(null));
    public static final RegistryObject<MenuType<CentrifugeMenu>> CENTRIFUGE_MENU = MENUS.register("centrifuge",
            () -> IForgeMenuType.create(CentrifugeMenu::new));
    /** Ein BlockEntity-Typ für alle Labor-Maschinen; die Maschine ergibt sich aus dem Block. */
    public static final RegistryObject<BlockEntityType<LabMachineBlockEntity>> LAB_MACHINE_BE = BLOCK_ENTITIES.register("lab_machine",
            () -> BlockEntityType.Builder.of(LabMachineBlockEntity::new, java.util.Arrays.stream(LabRecipes.Machine.values())
                    .filter(m -> BLOCK_MAP.containsKey(m.id)).map(m -> BLOCK_MAP.get(m.id).get()).toArray(Block[]::new)).build(null));
    public static final RegistryObject<BlockEntityType<com.victoriamangles.genesis.machine.VaccineFridgeBlockEntity>> VACCINE_FRIDGE_BE = BLOCK_ENTITIES.register("vaccine_fridge",
            () -> BlockEntityType.Builder.of(com.victoriamangles.genesis.machine.VaccineFridgeBlockEntity::new, BLOCK_MAP.get("vaccine_fridge").get()).build(null));
    public static final RegistryObject<MenuType<LabMachineMenu>> LAB_MACHINE_MENU = MENUS.register("lab_machine",
            () -> IForgeMenuType.create(LabMachineMenu::new));

    /** Labor-Items mit Proben-Daten und Tooltip. */
    private static final java.util.Set<String> LAB_ITEMS = java.util.Set.of("blood_sample_player", "blood_sample_mob",
            "plasma_clean", "plasma_infected", "plasma_viral_high", "plasma_concentrate", "lymph_fluid", "cerebrospinal_fluid",
            "gene_material_raw", "pathogen_sample_viral", "pathogen_sample_bacterial", "pathogen_concentrate", "serum_base",
            "pathogen_profile", "blood_smear", "blood_culture", "culture_grown", "gram_slide", "antibiogram_plate", "antibiogram_result", "swab_sample", "stool_sample", "stool_slide");

    /** Creative Tab „Genesis Point Zero“ mit allen Inhalten in Gruppen-Reihenfolge. */
    /** Medikamente der Daten-Erreger (vorerst nur 1.20.1). */
    public static final java.util.List<RegistryObject<Item>> DRUGS = java.util.stream.Stream
            .of("antibiotic", "antiviral", "antimycotic", "antiparasitic")
            .map(id -> ITEMS.register(id, () -> (Item) new MedicineItem(new Item.Properties().stacksTo(16), MedicineItem.Kind.DRUG)))
            .toList();

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.genesis.main"))
            .icon(() -> ITEM_MAP.get("syringe_empty").get().getDefaultInstance())
            .displayItems((params, output) -> {
                for (GenesisIds.Group g : GenesisIds.Group.values()) {
                    GenesisIds.ITEMS.stream().filter(e -> e.group() == g && ITEM_MAP.containsKey(e.id()) && !isAddonContent(e)).forEach(e -> output.accept(ITEM_MAP.get(e.id()).get()));
                    GenesisIds.BLOCKS.stream().filter(e -> e.group() == g && ITEM_MAP.containsKey(e.id()) && !isAddonContent(e)).forEach(e -> output.accept(ITEM_MAP.get(e.id()).get()));
                }
                DRUGS.forEach(drug -> output.accept(drug.get()));
            }).build());

    /** Items mit eigenem Verhalten; alle anderen sind vorerst einfache Items. */
    private static Item createItem(GenesisIds.Entry e) {
        Item.Properties props = new Item.Properties();
        MedicineItem.Kind kind = MedicineItem.kindOf(e.id());
        if (kind != null) return new MedicineItem(props.stacksTo(e.maxStack()), kind);
        if (LAB_ITEMS.contains(e.id())) return new LabItem(props.stacksTo(e.maxStack()));
        if (e.group() == GenesisIds.Group.GENE || e.id().equals("plasmid_syringe_filled")) return new GeneSyringeItem(props.stacksTo(e.maxStack()));
        return switch (e.id()) {
            case "genesis_kodex_pathogen" -> new com.victoriamangles.genesis.kodex.KodexItem(props.stacksTo(1), "pathogen");
            case "genesis_kodex_dna" -> new com.victoriamangles.genesis.kodex.KodexItem(props.stacksTo(1), "dna");
            case "plasmid_syringe_purge" -> new GenePurgeItem(props.stacksTo(e.maxStack()));
            case "syringe_empty" -> new SyringeItem(props.stacksTo(e.maxStack()));
            case "swab" -> new com.victoriamangles.genesis.lab.SwabItem(props.stacksTo(e.maxStack()), "swab_sample");
            case "stool_cup" -> new com.victoriamangles.genesis.lab.SwabItem(props.stacksTo(e.maxStack()), "stool_sample");
            case "patient_file" -> new com.victoriamangles.genesis.pathogen.PatientFileItem(props.stacksTo(1));
            case "isolation_sign" -> new com.victoriamangles.genesis.pathogen.IsolationItem(props.stacksTo(1));
            case "thermometer" -> new ThermometerItem(props.stacksTo(e.maxStack()));
            case "insect_repellent", "vaccine_viral", "vaccine_bacterial", "oral_rehydration", "wound_antiseptic", "water_filter" -> new com.victoriamangles.genesis.pathogen.PreventionItem(props.stacksTo(e.maxStack()), e.id());
            case "rapid_test" -> new com.victoriamangles.genesis.pathogen.DiagnosticItem(props.stacksTo(e.maxStack()), false);
            case "diagnostic_scanner" -> new com.victoriamangles.genesis.pathogen.DiagnosticItem(props.stacksTo(1), true);
            case "mask" -> new MaskItem(props); // Haltbarkeit = Tragezeit, daher kein stacksTo
            case "bioseal_helmet" -> new com.victoriamangles.genesis.pathogen.BioSealArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET, props);
            case "bioseal_chest" -> new com.victoriamangles.genesis.pathogen.BioSealArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, props);
            case "bioseal_legs" -> new com.victoriamangles.genesis.pathogen.BioSealArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, props);
            case "bioseal_boots" -> new com.victoriamangles.genesis.pathogen.BioSealArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS, props);
            // Curios-Teile (Slots hands/head per Daten-Tag); Haltbarkeit 210, Reparatur am Amboss mit Sterile Fabric
            case "bioseal_gloves", "bioseal_filter" -> new Item(props.durability(com.victoriamangles.genesis.core.BioSealRules.DURABILITY)) {
                @Override public boolean isValidRepairItem(net.minecraft.world.item.ItemStack s, net.minecraft.world.item.ItemStack r) {
                    return "sterile_fabric".equals(com.victoriamangles.genesis.lab.SampleData.path(r));
                }
            };
            default -> new Item(props.stacksTo(e.maxStack()));
        };
    }

    public GenesisMod(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        BLOCKS.register(modBus);
        com.victoriamangles.genesis.world.Doctor.register(modBus);
        MinecraftForge.EVENT_BUS.register(com.victoriamangles.genesis.world.Outbreaks.class);
        EFFECTS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        SOUNDS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        if (FMLEnvironment.dist == Dist.CLIENT) GenesisClient.register(modBus);
        modBus.addListener(PlayerDataEvents::registerCapabilities);
        modBus.addListener(GenesisContent::onLoadComplete);
        MinecraftForge.EVENT_BUS.register(PlayerDataEvents.class);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.AddReloadListenerEvent e) ->
                {
            e.addListener(new com.victoriamangles.genesis.machine.GalenicaLoader());
            e.addListener(new com.victoriamangles.genesis.compat.GeneSourceLoader());
        });
        MinecraftForge.EVENT_BUS.register(GenesisForgeEvents.class);
        MinecraftForge.EVENT_BUS.register(com.victoriamangles.genesis.pathogen.InfectionEvents.class);
        MinecraftForge.EVENT_BUS.register(com.victoriamangles.genesis.pathogen.Bioagents.class);
        MinecraftForge.EVENT_BUS.register(com.victoriamangles.genesis.pathogen.DataPathogens.class);
        GenesisContent.registerLaunchContent();
        context.registerConfig(ModConfig.Type.COMMON, GenesisConfig.SPEC, "genesis-common.toml");
        LOGGER.info("Genesis Point Zero geladen: {} Items, {} Bloecke", GenesisIds.ITEMS.size(), GenesisIds.BLOCKS.size());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Hauptklasse der Mod (1.20.1) – Registrierung von Items, Blöcken, Tab, Config, Spieler-Daten
 */
