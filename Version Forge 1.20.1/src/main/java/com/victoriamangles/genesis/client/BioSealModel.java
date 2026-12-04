package com.victoriamangles.genesis.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import java.util.EnumMap;
import java.util.Map;

/** Plastisches Trage-Modell des BioSeal-Anzugs: Visier, Filter, Luftflaschen, Gürtel, Knieschoner und Stiefel stehen ab. */
public final class BioSealModel {

    private BioSealModel() {}

    /** Farbfelder unterhalb der Rüstungsfläche (je 16 Zeilen, siehe Texturblatt). */
    private static final int YELLOW = 0, DARK = 1, SILVER = 2, BLUE = 3, GREEN = 4, GREY = 5, OCHRE = 6, SHINE = 7, BLACK = 8;

    private static final Map<EquipmentSlot, HumanoidModel<LivingEntity>> MODELS = new EnumMap<>(EquipmentSlot.class);

    public static HumanoidModel<?> get(EquipmentSlot slot) {
        return MODELS.computeIfAbsent(slot, BioSealModel::bake);
    }

    private static HumanoidModel<LivingEntity> bake(EquipmentSlot slot) {
        float grow = switch (slot) {
            case HEAD -> 1.2f;
            case CHEST -> 1.0f;
            case LEGS -> 0.55f;
            default -> 0.9f;
        };
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(grow), 0);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        switch (slot) {
            case HEAD -> head(root.getChild("head"));
            case CHEST -> chest(root.getChild("body"), root.getChild("right_arm"), root.getChild("left_arm"));
            case LEGS -> legs(root.getChild("body"), root.getChild("right_leg"), root.getChild("left_leg"));
            default -> boots(root.getChild("right_leg"), root.getChild("left_leg"));
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh, 64, 192).bakeRoot());
    }

    private static void cube(PartDefinition part, String name, int colour, float x, float y, float z, float w, float h, float d) {
        part.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 32 + colour * 16).addBox(x, y, z, w, h, d), PartPose.ZERO);
    }

    private static void head(PartDefinition p) {
        cube(p, "dome", YELLOW, -3, -10.2f, -3, 6, 1, 6);
        cube(p, "frame_top", DARK, -3.5f, -7.2f, -6.2f, 7, 1, 1.2f);
        cube(p, "frame_bottom", DARK, -3.5f, -2.8f, -6.2f, 7, 1, 1.2f);
        cube(p, "frame_right", DARK, -4.2f, -6.4f, -6.2f, 1.2f, 3.8f, 1.2f);
        cube(p, "frame_left", DARK, 3, -6.4f, -6.2f, 1.2f, 3.8f, 1.2f);
        cube(p, "glass", BLUE, -3, -6.2f, -5.7f, 6, 3.4f, 0.5f);
        cube(p, "glint_a", SHINE, -2.4f, -5.7f, -5.8f, 2, 0.4f, 0.1f);
        cube(p, "glint_b", SHINE, -1.4f, -5.2f, -5.8f, 1.6f, 0.4f, 0.1f);
        cube(p, "filter", SILVER, -1.6f, -2.2f, -7.4f, 3.2f, 2.6f, 2);
        cube(p, "filter_core", GREY, -0.8f, -1.6f, -7.8f, 1.6f, 1.4f, 0.4f);
        cube(p, "valve_right", DARK, -6, -5, -1.2f, 1, 2.4f, 2.4f);
        cube(p, "valve_left", DARK, 5, -5, -1.2f, 1, 2.4f, 2.4f);
        cube(p, "seal", DARK, -5, -0.2f, -5, 10, 1, 10);
    }

    private static void chest(PartDefinition body, PartDefinition right, PartDefinition left) {
        cube(body, "collar", DARK, -4.6f, -1.1f, -3.5f, 9.2f, 1.4f, 7);
        cube(body, "zipper", BLACK, -0.3f, 0.4f, -3.4f, 0.6f, 9, 0.5f);
        cube(body, "zipper_pull", SILVER, -0.6f, 0.4f, -3.7f, 1.2f, 0.8f, 0.5f);
        cube(body, "handle", DARK, -3.6f, 2, -4, 0.9f, 2.6f, 1);
        cube(body, "handle_grip", DARK, -2.8f, 2.8f, -4, 1.6f, 1, 1);
        cube(body, "badge", GREEN, 1, 1.8f, -3.7f, 2.8f, 3, 0.8f);
        cube(body, "cross_v", SHINE, 2.1f, 2.2f, -3.9f, 0.6f, 2.2f, 0.2f);
        cube(body, "cross_h", SHINE, 1.5f, 2.8f, -3.9f, 1.8f, 0.6f, 0.2f);
        cube(body, "belt", DARK, -5.2f, 9.6f, -3.5f, 10.4f, 1.6f, 7);
        cube(body, "buckle", SILVER, -1.2f, 9.3f, -4.2f, 2.4f, 2.2f, 0.8f);
        cube(body, "pack", DARK, -3.8f, 1, 2.8f, 7.6f, 7.8f, 1);
        cube(body, "tank_right", GREY, -3.3f, 1.4f, 3.6f, 3, 7, 2.6f);
        cube(body, "tank_left", GREY, 0.3f, 1.4f, 3.6f, 3, 7, 2.6f);
        cube(body, "cap_right", SILVER, -2.6f, 0.3f, 4.1f, 1.6f, 1.1f, 1.6f);
        cube(body, "cap_left", SILVER, 1, 0.3f, 4.1f, 1.6f, 1.1f, 1.6f);
        cube(right, "shoulder", YELLOW, -4.5f, -3.6f, -3.5f, 5.4f, 2, 7);
        cube(left, "shoulder", YELLOW, -0.9f, -3.6f, -3.5f, 5.4f, 2, 7);
        cube(right, "cuff", DARK, -4.4f, 5.8f, -3.4f, 6.8f, 1.5f, 6.8f);
        cube(left, "cuff", DARK, -2.4f, 5.8f, -3.4f, 6.8f, 1.5f, 6.8f);
    }

    private static void legs(PartDefinition body, PartDefinition right, PartDefinition left) {
        cube(body, "waist", DARK, -4.8f, 10.4f, -2.9f, 9.6f, 1.4f, 5.8f);
        cube(right, "pocket", OCHRE, -3.5f, 1.2f, -1.6f, 1.2f, 3.2f, 3.2f);
        cube(left, "pocket", OCHRE, 2.3f, 1.2f, -1.6f, 1.2f, 3.2f, 3.2f);
        cube(right, "knee", DARK, -1.8f, 4.2f, -3.5f, 3.6f, 3, 1.2f);
        cube(left, "knee", DARK, -1.8f, 4.2f, -3.5f, 3.6f, 3, 1.2f);
    }

    private static void boots(PartDefinition right, PartDefinition left) {
        for (PartDefinition leg : new PartDefinition[]{right, left}) {
            cube(leg, "rim", DARK, -3.2f, 6.6f, -3.2f, 6.4f, 1.3f, 6.4f);
            cube(leg, "strap", BLACK, -3.05f, 9, -3.05f, 6.1f, 0.6f, 6.1f);
            cube(leg, "buckle", SILVER, -0.8f, 8.6f, -3.5f, 1.6f, 1.4f, 0.5f);
            cube(leg, "toe", YELLOW, -2.6f, 10, -4.8f, 5.2f, 2.2f, 2);
            cube(leg, "sole", DARK, -3.1f, 12, -5.2f, 6.2f, 1.1f, 8.4f);
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: 3D-Trage-Modell des BioSeal-Anzugs (1.20.1, Client)
 */
