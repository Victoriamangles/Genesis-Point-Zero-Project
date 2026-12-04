package com.victoriamangles.genesis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.victoriamangles.genesis.core.GenesisIds;
import com.victoriamangles.genesis.machine.CentrifugeBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.registries.ForgeRegistries;

/** Bewegte Teile der Labormaschinen (erzeugt von patch_labanim.py). */
@OnlyIn(Dist.CLIENT)
public class LabAnimRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {

    private enum Motion { SPIN, SLIDE, ORBIT }

    private record Part(String machine, String name, Motion motion, float px, float py, float pz, char axis,
                        float amount, float fast, float idle) {
        ResourceLocation model() {
            return ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "block/" + machine + "_" + name);
        }
    }

    private static final Part[] PARTS = {
            new Part("centrifuge", "rotor", Motion.SPIN, 8f, 11f, 8f, 'y', 0f, 42.0f, 0.0f),
            new Part("incubator", "fan", Motion.SPIN, 8f, 16f, 8f, 'y', 0f, 28.0f, 3.0f),
            new Part("dna_analyser", "ring", Motion.SLIDE, 0f, 0f, 0f, 'y', 2.8f, 0.22f, 0.0f),
            new Part("dna_analyser", "head", Motion.SLIDE, 0f, 0f, 0f, 'y', -0.9f, 0.35f, 0.03f),
            new Part("dna_breeder", "pipette", Motion.SLIDE, 0f, 0f, 0f, 'x', 9.2f, 0.16f, 0.02f),
            new Part("dna_breeder", "valve1", Motion.SPIN, 8f, 16f, 7.9f, 'y', 0f, 12.0f, 0.0f),
            new Part("desinfector", "beacon", Motion.SPIN, 8f, 16.5f, 8f, 'y', 0f, 24.0f, 0.0f),
            new Part("galenica_table", "pestle", Motion.ORBIT, 0f, 0f, 0f, 'y', 0.8f, 0.45f, 0.0f),
            new Part("galenica_table", "press", Motion.SLIDE, 0f, 0f, 0f, 'y', -1.1f, 0.5f, 0.0f)
    };

    public static void registerModels(net.minecraftforge.client.event.ModelEvent.RegisterAdditional event) {
        for (Part p : PARTS) event.register(p.model());
    }

    @Override
    public void render(T machine, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = machine.getBlockState();
        if (machine.getLevel() == null || !state.hasProperty(CentrifugeBlock.ACTIVE)) return;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null) return;
        boolean active = state.getValue(CentrifugeBlock.ACTIVE);
        float time = machine.getLevel().getGameTime() % 24000 + partial;
        float turn = switch (state.getValue(HorizontalDirectionalBlock.FACING)) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-turn));
        pose.translate(-0.5, 0, -0.5);
        for (Part part : PARTS) {
            if (!part.machine.equals(id.getPath())) continue;
            float speed = active ? part.fast : part.idle;
            pose.pushPose();
            if (part.motion == Motion.SPIN) {
                pose.translate(part.px / 16, part.py / 16, part.pz / 16);
                pose.mulPose(Axis.YP.rotationDegrees(speed == 0 ? 0 : (time * speed) % 360));
                pose.translate(-part.px / 16, -part.py / 16, -part.pz / 16);
            } else if (speed != 0) {
                if (part.motion == Motion.SLIDE) {
                    float way = part.amount / 16 * (0.5f - 0.5f * (float) Math.cos(time * speed));
                    pose.translate(part.axis == 'x' ? way : 0, part.axis == 'y' ? way : 0, part.axis == 'z' ? way : 0);
                } else {
                    pose.translate(part.amount / 16 * Math.cos(time * speed), 0, part.amount / 16 * Math.sin(time * speed));
                }
            }
            BakedModel model = Minecraft.getInstance().getModelManager().getModel(part.model());
            Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                    buffers.getBuffer(RenderType.cutout()), state, model, 1f, 1f, 1f, light, overlay, ModelData.EMPTY, RenderType.cutout());
            pose.popPose();
        }
        pose.popPose();
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Animationen der Labormaschinen (Client)
 */
