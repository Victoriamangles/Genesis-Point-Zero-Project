package com.victoriamangles.genesisbio;

import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.warhead.WarheadPayload;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Add-on „GPZ Bioweapons“: Kampfstoffe, ihre Maschinen und die Startanlage von Genesis Point Zero.
 * Läuft ohne fremde Mods.
 */
@Mod(BioweaponsMod.MODID)
public final class BioweaponsMod {

    public static final String MODID = "gpz_bioweapons";

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Block> STATION = BLOCKS.register("launch_station", () -> new LaunchStationBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL).strength(4f).requiresCorrectToolForDrops().noOcclusion()
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final RegistryObject<Item> STATION_ITEM = ITEMS.register("launch_station", () -> new BlockItem(STATION.get(), new Item.Properties()));
    public static final RegistryObject<Item> TARGETER = ITEMS.register("targeter", () -> new TargeterItem(new Item.Properties().stacksTo(1)));
    /** Nur im Kreativmodus: füllt die Anlage, solange keine Strom-Mod installiert ist. */
    public static final RegistryObject<Item> TEST_CELL = ITEMS.register("test_cell", () -> new Item(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<MenuType<WarheadMenu>> WARHEAD_MENU = MENUS.register("warhead_table",
            () -> IForgeMenuType.create(WarheadMenu::new));

    private record Card(String name, String pathogen, int colour, RegistryObject<Item> item) {}

    /** Die Sprengkopf-Spitzen der eingebauten Erreger. */
    private static final java.util.List<Card> CARDS = new java.util.ArrayList<>();

    static {
        card("herpes", com.victoriamangles.genesis.core.PathogenDefinitions.HERPES, 0x783E9C);
        card("zombie", com.victoriamangles.genesis.core.PathogenDefinitions.INFECTED, 0x427A3E);
        card("corona", com.victoriamangles.genesis.core.PathogenDefinitions.CORONA, 0xD06A18);
        card("spore", "spore_fever", 0xB5A642);
        card("frost", "frost_blight", 0x4FC3F7);
        card("ender", "ender_resonance", 0xD5379E);
    }

    /** Meldet die eingebauten Nutzlasten bei GLibs an; andere Mods machen es genauso. */
    private static void registerPayloads() {
        var items = com.victoriamangles.genesis.GenesisMod.ITEM_MAP;
        for (Card c : CARDS) {
            GenesisRegistries.registerPayload(new WarheadPayload(
                    ResourceLocation.fromNamespaceAndPath("genesis", c.name()),
                    ResourceLocation.fromNamespaceAndPath("genesis", c.pathogen()), c.colour(), c.item(),
                    items.get("bioagent_rpg_" + c.name()), items.get("bioagent_grenade_" + c.name())));
        }
    }

    private static void card(String name, String pathogen, int colour) {
        CARDS.add(new Card(name, pathogen, colour,
                ITEMS.register("pathogen_card_" + name, () -> new Item(new Item.Properties().stacksTo(16)))));
    }

    static {
        for (String name : Powder.NAMES) Powder.PACKS.add(ITEMS.register(name, () -> new Item(new Item.Properties())));
    }

    private static final java.util.List<RegistryObject<Item>> DOCK_ITEMS = new java.util.ArrayList<>();

    private static RegistryObject<Block> dock(String name, DockBlock.Kind kind) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new DockBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL).sound(SoundType.METAL).strength(4f).requiresCorrectToolForDrops().noOcclusion(), kind));
        DOCK_ITEMS.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    public static final RegistryObject<Block> FUEL_TANK = dock("fuel_tank", DockBlock.Kind.TANK);
    public static final RegistryObject<Block> ENERGY_PORT = dock("energy_port", DockBlock.Kind.ENERGY);
    public static final RegistryObject<Block> ITEM_PORT = dock("item_port", DockBlock.Kind.ITEM);
    public static final RegistryObject<Block> FLUID_PORT = dock("fluid_port", DockBlock.Kind.FLUID);
    public static final RegistryObject<BlockEntityType<FuelTankBlockEntity>> TANK_BE = BLOCK_ENTITIES.register("fuel_tank",
            () -> BlockEntityType.Builder.of(FuelTankBlockEntity::new, FUEL_TANK.get()).build(null));
    public static final RegistryObject<BlockEntityType<PortBlockEntity>> PORT_BE = BLOCK_ENTITIES.register("port",
            () -> BlockEntityType.Builder.of(PortBlockEntity::new, ENERGY_PORT.get(), ITEM_PORT.get(), FLUID_PORT.get()).build(null));

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL).strength(4f).requiresCorrectToolForDrops().noOcclusion();
    }

    public static final RegistryObject<Block> TERMINAL = BLOCKS.register("launch_terminal", () -> new TerminalBlock(metal()));
    public static final RegistryObject<Item> TERMINAL_ITEM = ITEMS.register("launch_terminal", () -> new BlockItem(TERMINAL.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<WarheadTableBlockEntity>> TABLE_BE = BLOCK_ENTITIES.register("warhead_table",
            () -> BlockEntityType.Builder.of(WarheadTableBlockEntity::new,
                    com.victoriamangles.genesis.GenesisMod.BLOCK_MAP.get("military_warheads_table").get()).build(null));
    public static final RegistryObject<BlockEntityType<TerminalBlockEntity>> TERMINAL_BE = BLOCK_ENTITIES.register("launch_terminal",
            () -> BlockEntityType.Builder.of(TerminalBlockEntity::new, TERMINAL.get()).build(null));

    public static final RegistryObject<BlockEntityType<LaunchStationBlockEntity>> STATION_BE = BLOCK_ENTITIES.register("launch_station",
            () -> BlockEntityType.Builder.of(LaunchStationBlockEntity::new, STATION.get()).build(null));
    public static final RegistryObject<MenuType<TerminalMenu>> TERMINAL_MENU = MENUS.register("launch_terminal",
            () -> IForgeMenuType.create(TerminalMenu::new));
    public static final RegistryObject<EntityType<BioRocket>> ROCKET_ENTITY = ENTITIES.register("rocket", () -> EntityType.Builder
            .<BioRocket>of(BioRocket::new, MobCategory.MISC).fireImmune().sized(0.8f, 4.5f).clientTrackingRange(16).updateInterval(1)
            .build("rocket"));

    private static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.gpz_bioweapons.main"))
            .icon(() -> STATION_ITEM.get().getDefaultInstance())
            .displayItems((params, output) -> {
                output.accept(STATION_ITEM.get());
                output.accept(TERMINAL_ITEM.get());
                output.accept(TARGETER.get());
                output.accept(TEST_CELL.get());
                DOCK_ITEMS.forEach(item -> output.accept(item.get()));
                output.accept(RocketFuel.BUCKET.get());
                Powder.PACKS.forEach(pack -> output.accept(pack.get()));
                // fertige Monsterraketen mit 1.000.000 Pulver zum Testen
                for (WarheadPayload payload : GenesisRegistries.PAYLOADS.values()) {
                    var monster = new net.minecraft.world.item.ItemStack(payload.rocket().get());
                    Yield.set(monster, Yield.MAX);
                    output.accept(monster);
                }
                for (WarheadPayload payload : GenesisRegistries.PAYLOADS.values()) {
                    output.accept(payload.card().get());
                    // fertig beschriftetes Konzentrat je Erreger, zum Testen
                    var concentrate = com.victoriamangles.genesis.GenesisMod.ITEM_MAP.get("pathogen_concentrate");
                    if (concentrate != null) {
                        var stack = new net.minecraft.world.item.ItemStack(concentrate.get());
                        var info = new com.victoriamangles.genesis.core.SampleInfo();
                        info.pathogen = payload.key();
                        com.victoriamangles.genesis.lab.SampleData.write(stack, info);
                        output.accept(stack);
                    }
                }
                for (var e : com.victoriamangles.genesis.core.GenesisIds.BLOCKS)
                    if (com.victoriamangles.genesis.GenesisMod.isAddonContent(e)
                            && com.victoriamangles.genesis.GenesisMod.ITEM_MAP.containsKey(e.id()))
                        output.accept(com.victoriamangles.genesis.GenesisMod.ITEM_MAP.get(e.id()).get());
                for (var e : com.victoriamangles.genesis.core.GenesisIds.ITEMS)
                    if (com.victoriamangles.genesis.GenesisMod.isAddonContent(e)
                            && com.victoriamangles.genesis.GenesisMod.ITEM_MAP.containsKey(e.id()))
                        output.accept(com.victoriamangles.genesis.GenesisMod.ITEM_MAP.get(e.id()).get());
            }).build());

    private static final String PROTOCOL = "8";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath(MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public BioweaponsMod(FMLJavaModLoadingContext context) {
        IEventBus bus = context.getModEventBus();
        BioContent.register(bus);
        RocketFuel.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        ENTITIES.register(bus);
        MushroomParticles.register(bus);
        RocketSounds.register(bus);
        TABS.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> {
            e.enqueueWork(BioweaponsMod::registerPayloads);
            CHANNEL.registerMessage(0, StatusPacket.class, StatusPacket::write, StatusPacket::read, StatusPacket::handle);
            CHANNEL.registerMessage(1, CommandPacket.class, CommandPacket::write, CommandPacket::read, CommandPacket::handle);
        });
        MinecraftForge.EVENT_BUS.register(Flights.class);
        MinecraftForge.EVENT_BUS.register(Strikes.class);
        MinecraftForge.EVENT_BUS.register(SiloMerge.class);
        MinecraftForge.EVENT_BUS.register(RocketTooltips.class);
        context.registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, BioweaponsConfig.SPEC, "gpz_bioweapons-common.toml");
        if (FMLEnvironment.dist == Dist.CLIENT) {
            bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> MenuScreens.register(TERMINAL_MENU.get(), TerminalScreen::new)));
            bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> MenuScreens.register(WARHEAD_MENU.get(), WarheadScreen::new)));
            bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> BioRocketRenderer.register(e));
            bus.addListener((net.minecraftforge.client.event.RegisterParticleProvidersEvent e) -> MushroomCloudParticle.register(e));
            bus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                    e.registerBlockEntityRenderer(TABLE_BE.get(), context2 -> new WarheadTableRenderer()));
            bus.addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) ->
                    e.registerBlockEntityRenderer(STATION_BE.get(), context3 -> new SiloRocketRenderer()));
            bus.addListener((net.minecraftforge.client.event.ModelEvent.RegisterAdditional e) -> {
                for (var model : SiloRocketRenderer.models()) e.register(model);
            });
            bus.addListener((net.minecraftforge.client.event.ModelEvent.RegisterAdditional e) -> {
                for (ResourceLocation model : WarheadTableRenderer.MODELS) e.register(model);
            });
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Hauptklasse des Add-ons GPZ Bioweapons (1.20.1)
 */
