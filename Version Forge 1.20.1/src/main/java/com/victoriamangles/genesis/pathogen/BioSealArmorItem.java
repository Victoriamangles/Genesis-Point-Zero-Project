package com.victoriamangles.genesis.pathogen;

import com.victoriamangles.genesis.client.BioSealModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** Teil des BioSeal-Anzugs: wird am Körper mit eigenem 3D-Modell gezeichnet. */
public class BioSealArmorItem extends ArmorItem {

    public BioSealArmorItem(Type type, Properties props) {
        super(BioSeal.MATERIAL, type, props);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                return BioSealModel.get(slot);
            }
        });
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: BioSeal-Ruestungsteil mit 3D-Modell (1.20.1)
 */
