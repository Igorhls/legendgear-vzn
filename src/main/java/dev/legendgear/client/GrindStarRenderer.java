package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.legendgear.LegendGear;
import dev.legendgear.entity.GrindStar;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** A spinning flare on a rainbow line that joins the two torches it is moving between. */
class GrindStarRenderer extends EntityRenderer<GrindStar> {
    private static final ResourceLocation STAR = LegendGear.id("textures/entity/falling_star.png");

    GrindStarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(GrindStar star, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        float phase = Util.getMillis() % 1000 / 1000F;
        Vec3 position = star.getPosition(partialTick);
        Vec3 from = GrindStar.node(star.from()).subtract(position);
        Vec3 to = GrindStar.node(star.to()).subtract(position);
        Vec3 normal = to.subtract(from).normalize();
        VertexConsumer line = buffers.getBuffer(RenderType.lines());
        linePoint(line, pose, from, normal, Rainbow.color(phase));
        linePoint(line, pose, to, normal, Rainbow.color(phase + 0.5F));

        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        VertexConsumer glow = buffers.getBuffer(GlowRenderType.of(STAR));
        GlowQuads.flare(glow, pose, 1.6F, 180 * phase, Rainbow.color(phase));
        GlowQuads.flare(glow, pose, 1.2F, -270 * phase, Rainbow.color(phase + 1 / 3F));
        pose.popPose();
        super.render(star, yaw, partialTick, pose, buffers, light);
    }

    private static void linePoint(VertexConsumer buffer, PoseStack pose, Vec3 point, Vec3 normal, int color) {
        PoseStack.Pose last = pose.last();
        buffer.addVertex(last, (float) point.x, (float) point.y, (float) point.z).setColor(color)
                .setNormal(last, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    @Override
    public boolean shouldRender(GrindStar star, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(GrindStar star) {
        return STAR;
    }
}
