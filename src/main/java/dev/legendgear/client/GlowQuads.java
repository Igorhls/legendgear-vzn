package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Flat glowing shapes shared by the star effects. */
final class GlowQuads {
    /** A square centered on the origin, turned by {@code angle} degrees. */
    static void flare(VertexConsumer buffer, PoseStack pose, float size, float angle, int color) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        quad(buffer, pose, -size / 2, -size / 2, size / 2, size / 2, color);
        pose.popPose();
    }

    static void quad(VertexConsumer buffer, PoseStack pose, float x0, float y0, float x1, float y1, int color) {
        PoseStack.Pose last = pose.last();
        vertex(buffer, last, x0, y0, 0, 0, 1, color);
        vertex(buffer, last, x1, y0, 0, 1, 1, color);
        vertex(buffer, last, x1, y1, 0, 1, 0, color);
        vertex(buffer, last, x0, y1, 0, 0, 0, color);
    }

    static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            int color) {
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    private GlowQuads() {}
}
