package com.victoriamangles.genesisbio;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;

/**
 * Die Rakete in der Startanlage. Als Blockzustand hätte jede Sorte und Dicke die Zustände aller Silo-Zellen
 * vervielfacht (Speicher beim Laden voll), darum zeichnet sie der Client.
 */
@OnlyIn(Dist.CLIENT)
public class SiloRocketRenderer implements BlockEntityRenderer<LaunchStationBlockEntity> {

    /** Zelle, auf die sich die Raketenmodelle beziehen. */
    private static final int ROCKET_CELL = 4;

    private static ResourceLocation model(int agent) {
        int index = (agent - 1) % BioRocket.AGENTS.length, fat = (agent - 1) / BioRocket.AGENTS.length;
        return ResourceLocation.fromNamespaceAndPath("gpz_bioweapons",
                "block/silo/rocket_" + BioRocket.AGENTS[index] + (fat == 0 ? "" : "_f" + fat));
    }

    public static List<ResourceLocation> models() {
        List<ResourceLocation> all = new ArrayList<>();
        for (int agent = 1; agent <= BioRocket.AGENTS.length * 4; agent++) all.add(model(agent));
        return all;
    }

    @Override
    public void render(LaunchStationBlockEntity silo, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = silo.getBlockState();
        if (silo.getLevel() == null || silo.shown() <= 0 || !(state.getBlock() instanceof LaunchStationBlock)
                || state.getValue(LaunchStationBlock.CELL) != SiloLayout.TERMINAL) return;
        BlockPos offset = LaunchStationBlock.offset(ROCKET_CELL, state.getValue(LaunchStationBlock.FACING));
        float turn = switch (state.getValue(LaunchStationBlock.FACING)) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        pose.pushPose();
        pose.translate(offset.getX() + 0.5, offset.getY(), offset.getZ() + 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-turn));
        pose.translate(-0.5, 0, -0.5);
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(model(silo.shown()));
        int lit = LevelRenderer.getLightColor(silo.getLevel(), silo.getBlockPos().offset(offset).above(2));
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(RenderType.solid()), state, model, 1f, 1f, 1f, lit, overlay, ModelData.EMPTY, RenderType.solid());
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(LaunchStationBlockEntity silo) { return true; }

    @Override
    public int getViewDistance() { return 256; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Rakete in der Startanlage (Client)
 */
