package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.legendgear.Config;
import dev.legendgear.LegendGear;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ExperienceOrbRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ExperienceOrb;

/** Experience orbs as rainbow gems. Falls back to the vanilla look when turned off in the config. */
class PrismaticOrbRenderer extends ExperienceOrbRenderer {
    private static final ResourceLocation TEXTURE = LegendGear.id("textures/entity/prismatic_orb.png");
    private static final RenderType RENDER_TYPE = RenderType.itemEntityTranslucentCull(TEXTURE);
    private static final float CYCLE_TICKS = 40;

    PrismaticOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ExperienceOrb orb, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        if (!Config.PRISMATIC_XP.get()) {
            super.render(orb, yaw, partialTick, pose, buffers, light);
            return;
        }
        // Bigger orbs use the later frames of the 4x4 sheet, as in vanilla.
        int icon = orb.getIcon();
        float u = icon % 4 / 4F;
        float v = icon / 4 / 4F;
        int color = Rainbow.color(((orb.tickCount + partialTick) / CYCLE_TICKS + orb.getId() * 0.37F) % 1);
        pose.pushPose();
        pose.translate(0, 0.1, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(0.3F, 0.3F, 0.3F);
        VertexConsumer buffer = buffers.getBuffer(RENDER_TYPE);
        PoseStack.Pose last = pose.last();
        GlowQuads.vertex(buffer, last, -0.5F, -0.25F, 0, u, v + 0.25F, color);
        GlowQuads.vertex(buffer, last, 0.5F, -0.25F, 0, u + 0.25F, v + 0.25F, color);
        GlowQuads.vertex(buffer, last, 0.5F, 0.75F, 0, u + 0.25F, v, color);
        GlowQuads.vertex(buffer, last, -0.5F, 0.75F, 0, u, v, color);
        pose.popPose();
    }
}
