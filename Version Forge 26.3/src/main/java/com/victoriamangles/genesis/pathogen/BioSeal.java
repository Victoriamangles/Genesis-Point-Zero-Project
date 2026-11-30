package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.GenesisConfig;
import com.victoriamangles.genesis.core.BioSealRules;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.lab.SampleData;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.Map;

/**
 * BioSeal-Schutzanzug (2.2) in 26.3: 4 Pflichtteile (kein Curios), der Helm enthält den Atemfilter,
 * der Torso die Handschuhe. Rüstungsbild über assets/genesis/equipment/bioseal.json.
 */
public final class BioSeal {

    private BioSeal() {}

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Material: Werte wie Leder, Reparatur über Tag genesis:repairs_bioseal (Sterile Fabric). Haltbarkeit setzt das Item (210). */
    public static final ArmorMaterial MATERIAL = new ArmorMaterial(15,
            Map.of(ArmorType.HELMET, BioSealRules.DEFENSE[0], ArmorType.CHESTPLATE, BioSealRules.DEFENSE[1],
                    ArmorType.LEGGINGS, BioSealRules.DEFENSE[2], ArmorType.BOOTS, BioSealRules.DEFENSE[3], ArmorType.BODY, BioSealRules.DEFENSE[1]),
            BioSealRules.ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f,
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(GenesisIds.MODID, "repairs_bioseal")),
            ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(GenesisIds.MODID, "bioseal")));

    public static ArmorType type(String id) {
        return switch (id) {
            case "bioseal_helmet" -> ArmorType.HELMET;
            case "bioseal_chest" -> ArmorType.CHESTPLATE;
            case "bioseal_legs" -> ArmorType.LEGGINGS;
            default -> ArmorType.BOOTS;
        };
    }

    public static boolean curiosLoaded() {
        return false; // Curios gibt es für 26.3 (Forge) nicht
    }

    private static float fraction(ItemStack s, String id) {
        if (s.isEmpty() || !id.equals(SampleData.path(s))) return 0f;
        return s.isDamageableItem() ? 1f - s.getDamageValue() / (float) s.getMaxDamage() : 1f;
    }

    /** Neuberechnung bei Ausrüstungswechsel, Login und Respawn. */
    public static void recalc(ServerPlayer player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        if (d == null) return;
        float[] f = new float[4];
        for (int i = 0; i < 4; i++) f[i] = fraction(player.getItemBySlot(SLOTS[i]), BioSealRules.ARMOR.get(i));
        d.biosealIntegrity = BioSealRules.integrity(f, BioSealRules.requiredParts(false));
    }

    public static float integrity(Player player) {
        GenesisPlayerData d = PlayerDataEvents.get(player);
        return d == null ? 0f : d.biosealIntegrity;
    }

    /** Faktor auf eine Ansteckungschance (1 = kein Schutz). */
    public static float factor(Player player, boolean supervirus) {
        return BioSealRules.chanceFactor(integrity(player), supervirus, GenesisConfig.BIOSEAL_SUPERVIRUS.get().floatValue());
    }

    /** Sichere Blutabnahme: Torso mit eingebauter Handschuh-Funktion. */
    public static boolean handsProtected(Player player) {
        return fraction(player.getItemBySlot(EquipmentSlot.CHEST), "bioseal_chest") > 0;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: BioSeal-Anzug: Material, Integrität, Schutz (26.3)
 */
