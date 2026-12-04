package com.victoriamangles.genesisbio;

import com.mojang.blaze3d.vertex.PoseStack;
import com.victoriamangles.genesis.GenesisMod;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.EntityRenderersEvent;

@OnlyIn(Dist.CLIENT)
public class BioRocketRenderer extends EntityRenderer<BioRocket> {

    public BioRocketRenderer(EntityRendererProvider.Context context) { super(context); }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BioweaponsMod.ROCKET_ENTITY.get(), BioRocketRenderer::new);
    }

    @Override
    public void render(BioRocket rocket, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        Vec3 heading = rocket.heading(partial);
        // Rakete (im Modell: Spitze nach oben) um ihre Mitte in die Flugrichtung drehen
        Quaternionf turn = new Quaternionf().rotationTo(0, 1, 0, (float) heading.x, (float) heading.y, (float) heading.z);
        float width = Yield.width(rocket.fat());
        float grow = rocket.grow(partial);
        if (rocket.isFalling() || rocket.age() > 0) {
            pose.pushPose();
            pose.translate(0, BioRocket.HALF, 0);
            pose.scale(grow, grow, grow);
            pose.translate(0, -BioRocket.HALF, 0);
            flame(rocket, partial, pose, buffer, turn);
            pose.popPose();
        }
        pose.pushPose();
        // so groß wie die Rakete in der Anlage (4,5 Blöcke)
        pose.translate(0, 2.25, 0);
        pose.mulPose(turn);
        pose.scale(4.5f * grow, 4.5f * grow, 4.5f * grow);
        pose.scale(0.69f * width, 1f, 0.69f * width); // der Gegenstand ist etwas dicker als die Rakete in der Anlage
        String name = BioRocket.AGENTS[Math.max(0, Math.min(BioRocket.AGENTS.length - 1, rocket.agent() - 1))];
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(GenesisMod.ITEM_MAP.get("bioagent_rpg_" + name).get()), ItemDisplayContext.NONE,
                light, OverlayTexture.NO_OVERLAY, pose, buffer, rocket.level(), rocket.getId());
        pose.popPose();
        super.render(rocket, yaw, partial, pose, buffer, light);
    }

    /** Leuchtender, flackernder Feuerstrahl aus mehreren Schalen: heißer Kern, außen orange. */
    private static void flame(BioRocket rocket, float partial, PoseStack pose, MultiBufferSource buffer, Quaternionf turn) {
        float time = rocket.tickCount + partial;
        float flicker = 1f + 0.12f * (float) Math.sin(time * 2.3f) + 0.07f * (float) Math.sin(time * 5.7f);
        pose.pushPose();
        pose.translate(0, BioRocket.HALF, 0);
        pose.mulPose(turn);
        pose.translate(0, -BioRocket.HALF, 0);
        if (rocket.isFalling()) flicker *= 0.45f; // Wiedereintritt: Triebwerk fast ausgebrannt
        VertexConsumer out = buffer.getBuffer(RenderType.lightning());
        pose.translate(0, BioRocket.HALF, 0);
        pose.translate(0, -BioRocket.HALF, 0);
        float wide = Yield.width(rocket.fat());
        pose.scale(wide, 1f, wide);
        Matrix4f m = pose.last().pose();
        cone(out, m, 0.20f, 2.2f * flicker, 255, 250, 225, 230);
        cone(out, m, 0.34f, 3.6f * flicker, 255, 205, 70, 150);
        cone(out, m, 0.52f, 5.2f * flicker, 255, 120, 25, 90);
        cone(out, m, 0.75f, 6.4f * flicker, 220, 60, 10, 45);
        pose.popPose();
    }

    /** Tropfenförmig: an der Düse schmal, bauchig, unten spitz und durchsichtig. */
    private static void cone(VertexConsumer out, Matrix4f m, float radius, float length, int r, int g, int b, int a) {
        float[] ys = {0f, -0.18f * length, -length};
        float[] rs = {radius * 0.55f, radius, 0f};
        int[] as = {a, a, 0};
        int sides = 12;
        for (int ring = 0; ring < 2; ring++) {
            for (int i = 0; i < sides; i++) {
                float a0 = (float) (i * Math.PI * 2 / sides), a1 = (float) ((i + 1) * Math.PI * 2 / sides);
                float[][] quad = {
                        {(float) Math.cos(a0) * rs[ring], ys[ring], (float) Math.sin(a0) * rs[ring], as[ring]},
                        {(float) Math.cos(a1) * rs[ring], ys[ring], (float) Math.sin(a1) * rs[ring], as[ring]},
                        {(float) Math.cos(a1) * rs[ring + 1], ys[ring + 1], (float) Math.sin(a1) * rs[ring + 1], as[ring + 1]},
                        {(float) Math.cos(a0) * rs[ring + 1], ys[ring + 1], (float) Math.sin(a0) * rs[ring + 1], as[ring + 1]}};
                // beide Seiten, damit der Strahl von jedem Blickwinkel voll leuchtet
                for (int k = 0; k < 4; k++) vertex(out, m, quad[k], r, g, b);
                for (int k = 3; k >= 0; k--) vertex(out, m, quad[k], r, g, b);
            }
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float[] v, int r, int g, int b) {
        out.vertex(m, v[0], v[1], v[2]).color(r, g, b, (int) v[3]).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(BioRocket rocket) { return TextureAtlas.LOCATION_BLOCKS; }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Darstellung der Rakete (Client)
 */
