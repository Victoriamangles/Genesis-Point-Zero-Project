package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.BioSealRules;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.lab.SampleData;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.GenesisTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * BioSeal-Schutzanzug (2.2): Material, Integrität, Schutz-Faktor. Handschuhe und Atemfilter sitzen in Curios-Slots,
 * wenn Curios installiert ist (angesprochen über Reflection, keine Pflicht-Abhängigkeit); sonst 4 Pflichtteile.
 */
public final class BioSeal {

    private BioSeal() {}

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Rüstungsmaterial: 210 Haltbarkeit je Teil, Werte wie Leder, Reparatur mit Sterile Fabric. */
    public static final ArmorMaterial MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return BioSealRules.DURABILITY; }
        @Override public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> BioSealRules.DEFENSE[0];
                case CHESTPLATE -> BioSealRules.DEFENSE[1];
                case LEGGINGS -> BioSealRules.DEFENSE[2];
                case BOOTS -> BioSealRules.DEFENSE[3];
            };
        }
        @Override public int getEnchantmentValue() { return BioSealRules.ENCHANTABILITY; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(GenesisMod.ITEM_MAP.get("sterile_fabric").get()); }
        @Override public String getName() { return GenesisIds.MODID + ":bioseal"; }
        @Override public float getToughness() { return 0f; }
        @Override public float getKnockbackResistance() { return 0f; }
    };

    // ---------------------------------------------------------------- Curios (optional)

    private static Boolean curios;
    private static Method getInventory, findFirst, slotStack;

    public static boolean curiosLoaded() {
        if (curios == null) {
            curios = ModList.get() != null && ModList.get().isLoaded("curios");
            if (curios) {
                try {
                    getInventory = Class.forName("top.theillusivec4.curios.api.CuriosApi").getMethod("getCuriosInventory", LivingEntity.class);
                    findFirst = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler").getMethod("findFirstCurio", Item.class);
                    slotStack = Class.forName("top.theillusivec4.curios.api.SlotResult").getMethod("stack");
                } catch (ReflectiveOperationException e) {
                    curios = false; // andere Curios-Version: wie ohne Curios (4 Pflichtteile)
                }
            }
        }
        return curios;
    }

    /** Getragenes Curio-Item (Handschuhe/Filter) oder leer. */
    private static ItemStack curio(LivingEntity entity, String id) {
        if (!curiosLoaded()) return ItemStack.EMPTY;
        try {
            Optional<?> handler = ((LazyOptional<?>) getInventory.invoke(null, entity)).resolve();
            if (handler.isEmpty()) return ItemStack.EMPTY;
            Optional<?> res = (Optional<?>) findFirst.invoke(handler.get(), GenesisMod.ITEM_MAP.get(id).get());
            return res.isPresent() ? (ItemStack) slotStack.invoke(res.get()) : ItemStack.EMPTY;
        } catch (ReflectiveOperationException | ClassCastException e) {
            return ItemStack.EMPTY;
        }
    }

    // ---------------------------------------------------------------- Integrität

    private static float fraction(ItemStack s, String id) {
        if (s.isEmpty() || !id.equals(SampleData.path(s))) return 0f;
        return s.isDamageableItem() ? 1f - s.getDamageValue() / (float) s.getMaxDamage() : 1f;
    }

    /** Neuberechnung bei Ausrüstungswechsel, Login und (mit Curios) alle 5 s. */
    public static void recalc(ServerPlayer player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null) return;
        boolean c = curiosLoaded();
        float[] f = new float[c ? 6 : 4];
        for (int i = 0; i < 4; i++) f[i] = fraction(player.getItemBySlot(SLOTS[i]), BioSealRules.ARMOR.get(i));
        if (c) for (int i = 0; i < 2; i++) f[4 + i] = fraction(curio(player, BioSealRules.CURIOS.get(i)), BioSealRules.CURIOS.get(i));
        d.biosealIntegrity = BioSealRules.integrity(f, BioSealRules.requiredParts(c));
        if (foreignSuit(player)) d.biosealIntegrity = 1f;
    }

    /** Kompletter Schutzanzug einer anderen Mod (Tags {@code genesis:hazmat/...}). */
    private static boolean foreignSuit(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.HEAD).is(GenesisTags.HAZMAT_HEAD)
                && e.getItemBySlot(EquipmentSlot.CHEST).is(GenesisTags.HAZMAT_CHEST)
                && e.getItemBySlot(EquipmentSlot.LEGS).is(GenesisTags.HAZMAT_LEGS)
                && e.getItemBySlot(EquipmentSlot.FEET).is(GenesisTags.HAZMAT_FEET);
    }

    public static float integrity(Player player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        return d == null ? 0f : d.biosealIntegrity;
    }

    /** Faktor auf eine Ansteckungschance (1 = kein Schutz). */
    public static float factor(Player player, boolean supervirus) {
        return BioSealRules.chanceFactor(integrity(player), supervirus, GenesisConfig.BIOSEAL_SUPERVIRUS.get().floatValue());
    }

    /** Sichere Blutabnahme: Handschuhe (mit Curios) bzw. Torso (ohne Curios, Handschuh-Funktion eingebaut). */
    public static boolean handsProtected(Player player) {
        if (foreignSuit(player)) return true;
        return curiosLoaded() ? fraction(curio(player, "bioseal_gloves"), "bioseal_gloves") > 0
                : fraction(player.getItemBySlot(EquipmentSlot.CHEST), "bioseal_chest") > 0;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: BioSeal-Anzug: Material, Curios-Anbindung, Integrität, Schutz (1.20.1)
 */
