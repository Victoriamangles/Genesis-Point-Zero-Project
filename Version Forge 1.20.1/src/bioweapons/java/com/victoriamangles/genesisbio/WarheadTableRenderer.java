package com.victoriamangles.genesisbio;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.data.ModelData;

/** Die zwei Roboterarme: im Leerlauf tasten sie langsam, beim Montieren tauchen sie schnell zur Rakete. */
@OnlyIn(Dist.CLIENT)
public class WarheadTableRenderer implements BlockEntityRenderer<WarheadTableBlockEntity> {

    private static ResourceLocation model(String name) {
        return ResourceLocation.fromNamespaceAndPath("gpz_bioweapons", "block/table/" + name);
    }

    public static final ResourceLocation[] MODELS = {model("arm_l_upper"), model("arm_l_fore"), model("arm_r_upper"), model("arm_r_fore")};

    /** Ellbogen in Blöcken, relativ zum Ankerblock bei Blickrichtung Norden. */
    private static final float[][] ELBOW = {{-24f / 16, 34f / 16, 38f / 16}, {42f / 16, 36f / 16, 37f / 16}};

    @Override
    public void render(WarheadTableBlockEntity table, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = table.getBlockState();
        if (table.getLevel() == null || !state.hasProperty(WarheadTableBlock.WORKING)) return;
        boolean working = state.getValue(WarheadTableBlock.WORKING);
        float time = table.getLevel().getGameTime() % 24000 + partial;
        float turn = switch (state.getValue(WarheadTableBlock.FACING)) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-turn));
        pose.translate(-0.5, 0, -0.5);
        for (int arm = 0; arm < 2; arm++) {
            float phase = arm * 2.4f;
            // nur nach oben ausschlagen, sonst steckt das Werkzeug in der Rakete
            float lift = working ? 9f * (0.5f + 0.5f * (float) Math.sin(time * 0.55f + phase))
                    : 5f * (0.5f + 0.5f * (float) Math.sin(time * 0.045f + phase));
            draw(pose, buffers, state, MODELS[arm * 2], light, overlay);
            float[] e = ELBOW[arm];
            pose.pushPose();
            pose.translate(e[0], e[1], e[2]);
            pose.mulPose(Axis.ZP.rotationDegrees(arm == 0 ? lift : -lift));
            pose.translate(-e[0], -e[1], -e[2]);
            draw(pose, buffers, state, MODELS[arm * 2 + 1], light, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, BlockState state, ResourceLocation id, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(RenderType.solid()), state, model, 1f, 1f, 1f, light, overlay, ModelData.EMPTY, RenderType.solid());
    }

    @Override
    public boolean shouldRenderOffScreen(WarheadTableBlockEntity table) { return true; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Animierte Roboterarme des Sprengkopftischs (Client)
 */
