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
import com.victoriamangles.genesis.machine.CentrifugeMenu;
import com.victoriamangles.genesis.machine.LabMachineBlock;
import com.victoriamangles.genesis.machine.LabMachineBlockEntity;
import com.victoriamangles.genesis.machine.LabMachineMenu;
import com.victoriamangles.genesis.gene.GeneSyringeItem;
import com.victoriamangles.genesis.core.LabRecipes;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.fml.loading.FMLEnvironment;
import java.util.Set;
import com.victoriamangles.genesis.pathogen.MaskItem;
import com.victoriamangles.genesis.pathogen.MedicineItem;
import com.victoriamangles.genesis.pathogen.ThermometerItem;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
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
 * Einstiegspunkt von Genesis Point Zero für Minecraft 26.3 / Forge 66.1.9.
 * Gleiche Inhalte wie die 1.20.1-Version (gemeinsame Liste {@link GenesisIds}),
 * angepasst an EventBus 7 und die neue Registrierung mit setId().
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
            () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(GenesisIds.MODID, "corona_cough")));
    /** Kratzen beim Herpes-Ausbruch; Platzhalter-Klang in sounds.json. */
    public static final RegistryObject<SoundEvent> HERPES_SCRATCH = SOUNDS.register("herpes_scratch",
            () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(GenesisIds.MODID, "herpes_scratch")));

    /** Alle registrierten Items in Listen-Reihenfolge (ID → Objekt). */
    public static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    /** Alle registrierten Blöcke (ID → Objekt). */
    public static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();

    static {
        for (GenesisIds.Entry e : GenesisIds.BLOCKS) {
            RegistryObject<Block> block = BLOCKS.register(e.id(), () -> {
                BlockBehaviour.Properties p = BlockBehaviour.Properties.of().setId(BLOCKS.key(e.id()))
                        .mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion() /* eigene Modelle, keine vollen Würfel */;
                if (e.id().equals("centrifuge")) return new CentrifugeBlock(p);
                if (e.id().equals("bioagent_dispenser")) return new com.victoriamangles.genesis.machine.BioagentDispenser.Block(p);
                LabRecipes.Machine m = LabRecipes.Machine.byId(e.id());
                return m != null ? new LabMachineBlock(p, m) : new Block(p);
            });
            BLOCK_MAP.put(e.id(), block);
            ITEM_MAP.put(e.id(), ITEMS.register(e.id(), () -> new BlockItem(block.get(),
                    new Item.Properties().setId(ITEMS.key(e.id())).useBlockDescriptionPrefix())));
        }
        for (GenesisIds.Entry e : GenesisIds.ITEMS) {
            ITEM_MAP.put(e.id(), ITEMS.register(e.id(), () -> createItem(e)));
        }
    }

    public static final RegistryObject<BlockEntityType<CentrifugeBlockEntity>> CENTRIFUGE_BE = BLOCK_ENTITIES.register("centrifuge",
            () -> new BlockEntityType<>(CentrifugeBlockEntity::new, Set.of(BLOCK_MAP.get("centrifuge").get())));
    public static final RegistryObject<MenuType<CentrifugeMenu>> CENTRIFUGE_MENU = MENUS.register("centrifuge",
            () -> IForgeMenuType.create(CentrifugeMenu::new));
    /** Ein BlockEntity-Typ für alle Labor-Maschinen; die Maschine ergibt sich aus dem Block. */
    public static final RegistryObject<BlockEntityType<LabMachineBlockEntity>> LAB_MACHINE_BE = BLOCK_ENTITIES.register("lab_machine",
            () -> new BlockEntityType<>(LabMachineBlockEntity::new, java.util.Arrays.stream(LabRecipes.Machine.values())
                    .map(m -> BLOCK_MAP.get(m.id).get()).collect(java.util.stream.Collectors.toSet())));
    public static final RegistryObject<BlockEntityType<com.victoriamangles.genesis.machine.BioagentDispenser.Entity>> BIOAGENT_DISPENSER_BE = BLOCK_ENTITIES.register("bioagent_dispenser",
            () -> new BlockEntityType<>(com.victoriamangles.genesis.machine.BioagentDispenser.Entity::new, Set.of(BLOCK_MAP.get("bioagent_dispenser").get())));
    public static final RegistryObject<MenuType<LabMachineMenu>> LAB_MACHINE_MENU = MENUS.register("lab_machine",
            () -> IForgeMenuType.create(LabMachineMenu::new));

    /** Labor-Items mit Proben-Daten und Tooltip. */
    private static final Set<String> LAB_ITEMS = Set.of("blood_sample_player", "blood_sample_mob",
            "plasma_clean", "plasma_infected", "plasma_viral_high", "plasma_concentrate", "lymph_fluid", "cerebrospinal_fluid",
            "gene_material_raw", "pathogen_sample_viral", "pathogen_sample_bacterial", "pathogen_concentrate", "serum_base",
            "pathogen_profile");

    /** Creative Tab „Genesis Point Zero“. */
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.genesis.main"))
            .icon(() -> ITEM_MAP.get("syringe_empty").get().getDefaultInstance())
            .displayItems((params, output) -> {
                for (GenesisIds.Group g : GenesisIds.Group.values()) {
                    GenesisIds.ITEMS.stream().filter(e -> e.group() == g).forEach(e -> output.accept(ITEM_MAP.get(e.id()).get()));
                    GenesisIds.BLOCKS.stream().filter(e -> e.group() == g).forEach(e -> output.accept(ITEM_MAP.get(e.id()).get()));
                }
            }).build());

    /** Items mit eigenem Verhalten; alle anderen sind vorerst einfache Items. */
    private static Item createItem(GenesisIds.Entry e) {
        Item.Properties props = new Item.Properties().setId(ITEMS.key(e.id()));
        MedicineItem.Kind kind = MedicineItem.kindOf(e.id());
        if (kind != null) return new MedicineItem(props.stacksTo(e.maxStack()), kind);
        if (LAB_ITEMS.contains(e.id())) return new LabItem(props.stacksTo(e.maxStack()));
        if (e.group() == GenesisIds.Group.GENE || e.id().equals("plasmid_syringe_filled")) return new GeneSyringeItem(props.stacksTo(e.maxStack()));
        return switch (e.id()) {
            case "genesis_kodex_pathogen" -> new com.victoriamangles.genesis.kodex.KodexItem(props.stacksTo(1), "pathogen");
            case "genesis_kodex_dna" -> new com.victoriamangles.genesis.kodex.KodexItem(props.stacksTo(1), "dna");
            case "bioagent_arrow_herpes", "bioagent_arrow_zombie", "bioagent_arrow_corona" -> new com.victoriamangles.genesis.pathogen.Bioagents.ArrowAgent(props.stacksTo(e.maxStack()));
            case "bioagent_grenade_herpes", "bioagent_grenade_zombie", "bioagent_grenade_corona" -> new com.victoriamangles.genesis.pathogen.Bioagents.GrenadeAgent(props.stacksTo(e.maxStack()));
            case "bioagent_launcher" -> new com.victoriamangles.genesis.pathogen.Bioagents.Launcher(props.durability(128));
            case "plasmid_syringe_purge" -> new GenePurgeItem(props.stacksTo(e.maxStack()));
            case "syringe_empty" -> new SyringeItem(props.stacksTo(e.maxStack()));
            case "thermometer" -> new ThermometerItem(props.stacksTo(e.maxStack()));
            case "mask" -> new MaskItem(props); // Haltbarkeit = Tragezeit, daher kein stacksTo
            case "bioseal_helmet", "bioseal_chest", "bioseal_legs", "bioseal_boots" -> new Item(props
                    .humanoidArmor(com.victoriamangles.genesis.pathogen.BioSeal.MATERIAL, com.victoriamangles.genesis.pathogen.BioSeal.type(e.id()))
                    .durability(com.victoriamangles.genesis.core.BioSealRules.DURABILITY));
            // 26.3 ohne Curios: Handschuhe/Filter ohne Funktion (im Torso bzw. Helm eingebaut, Entscheidung 20)
            case "bioseal_gloves", "bioseal_filter" -> new Item(props.durability(com.victoriamangles.genesis.core.BioSealRules.DURABILITY));
            default -> new Item(props.stacksTo(e.maxStack()));
        };
    }

    public GenesisMod(FMLJavaModLoadingContext context) {
        var modBus = context.getModBusGroup();
        BLOCKS.register(modBus);
        EFFECTS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        SOUNDS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        if (FMLEnvironment.dist == Dist.CLIENT) GenesisClient.register(modBus);
        PlayerDataEvents.register();
        net.minecraftforge.event.AddReloadListenerEvent.BUS.addListener(e ->
                {
            e.addListener(new com.victoriamangles.genesis.machine.GalenicaLoader());
            e.addListener(new com.victoriamangles.genesis.compat.GeneSourceLoader());
        });
        GenesisForgeEvents.register();
        com.victoriamangles.genesis.pathogen.InfectionEvents.register();
        com.victoriamangles.genesis.pathogen.Bioagents.register();
        FMLLoadCompleteEvent.getBus(modBus).addListener(GenesisContent::onLoadComplete);
        GenesisContent.registerLaunchContent();
        context.registerConfig(ModConfig.Type.COMMON, GenesisConfig.SPEC, "genesis-common.toml");
        LOGGER.info("Genesis Point Zero geladen: {} Items, {} Bloecke", GenesisIds.ITEMS.size(), GenesisIds.BLOCKS.size());
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Hauptklasse der Mod (26.3) – Registrierung von Items, Blöcken, Tab, Config, Spieler-Daten
 */
