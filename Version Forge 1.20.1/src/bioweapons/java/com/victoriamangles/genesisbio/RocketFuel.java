package com.victoriamangles.genesisbio;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Consumer;

/** Nur in Tanks, Eimern und Leitungen; kein Block in der Welt. 1 mB zählt am Sprengkopf wie 1 Schießpulver. */
public final class RocketFuel {

    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, BioweaponsMod.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, BioweaponsMod.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BioweaponsMod.MODID);

    public static final RegistryObject<FluidType> TYPE = TYPES.register("rocket_fuel", () -> new FluidType(
            FluidType.Properties.create().density(800).viscosity(900)) {
        @Override
        public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
            consumer.accept(new IClientFluidTypeExtensions() {
                @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
                @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
                @Override public int getTintColor() { return 0xFFE8A020; }
            });
        }
    });
    public static final RegistryObject<ForgeFlowingFluid.Source> STILL = FLUIDS.register("rocket_fuel",
            () -> new ForgeFlowingFluid.Source(properties()));
    public static final RegistryObject<ForgeFlowingFluid.Flowing> FLOWING = FLUIDS.register("flowing_rocket_fuel",
            () -> new ForgeFlowingFluid.Flowing(properties()));
    public static final RegistryObject<Item> BUCKET = ITEMS.register("rocket_fuel_bucket",
            () -> new BucketItem(STILL, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    private static ForgeFlowingFluid.Properties properties() {
        return new ForgeFlowingFluid.Properties(TYPE, STILL, FLOWING).bucket(BUCKET);
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
        ITEMS.register(bus);
    }

    private RocketFuel() {}
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Fluessiger Raketentreibstoff
 */
