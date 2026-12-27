package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.legendgear.LegendGear;
import dev.legendgear.entity.FallingStar;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Three counter-rotating rainbow flares, plus a tall beam of light while the star is falling. */
public class FallingStarRenderer extends EntityRenderer<FallingStar> {
    private static final ResourceLocation STAR = LegendGear.id("textures/entity/falling_star.png");
    private static final ResourceLocation BEAM = LegendGear.id("textures/entity/falling_star_beam.png");
    private static final float MAX_SIZE = 3.0F;
    private static final float BEAM_HEIGHT = 30.0F;

    public FallingStarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FallingStar star, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        float phase = Util.getMillis() % 1000 / 1000.0F;
        float size = star.brightness() * MAX_SIZE;

        pose.pushPose();
        pose.translate(0, star.getBbHeight() / 2, 0);

        float beam = star.beamScale(partialTick);
        if (beam > 0) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-entityRenderDispatcher.camera.getYRot()));
            pose.scale(beam, beam, beam);
            float halfWidth = size * 0.3F;
            GlowQuads.quad(buffers.getBuffer(GlowRenderType.of(BEAM)), pose, -halfWidth, 0, halfWidth, BEAM_HEIGHT,
                    Rainbow.color(phase));
            pose.popPose();
        }

        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        VertexConsumer buffer = buffers.getBuffer(GlowRenderType.of(STAR));
        GlowQuads.flare(buffer, pose, size, 180 * phase, Rainbow.color(phase));
        GlowQuads.flare(buffer, pose, size * 0.8F, -270 * phase, Rainbow.color(phase + 1 / 3.0F));
        GlowQuads.flare(buffer, pose, size * 0.64F, 90 * phase, Rainbow.color(phase + 2 / 3.0F));
        pose.popPose();

        super.render(star, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(FallingStar star) {
        return STAR;
    }
}
