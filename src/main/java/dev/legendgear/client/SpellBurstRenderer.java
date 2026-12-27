package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.legendgear.LegendGear;
import dev.legendgear.entity.SpellBurst;
import dev.legendgear.spell.SpellType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** A flare the size of the spell that swells and dies out. Particles do the rest. */
class SpellBurstRenderer extends EntityRenderer<SpellBurst> {
    private static final ResourceLocation STAR = LegendGear.id("textures/entity/falling_star.png");

    SpellBurstRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SpellBurst burst, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        SpellType spell = burst.spell();
        if (spell != SpellType.BLAST) {
            float progress = Mth.clamp((burst.tickCount + partialTick) / spell.duration, 0, 1);
            float size = burst.radius() * 2 * Mth.sqrt(progress);
            int color = switch (spell) {
                case FIRE -> 0xFFFF7A1A;
                case ZAP -> 0xFFFFF06A;
                case ICE -> 0xFF8AD8FF;
                default -> Rainbow.color(progress);
            };
            int faded = FastColor.ARGB32.lerp(progress, color, 0xFF000000);
            pose.pushPose();
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            VertexConsumer glow = buffers.getBuffer(GlowRenderType.of(STAR));
            GlowQuads.flare(glow, pose, size, progress * 90, faded);
            GlowQuads.flare(glow, pose, size * 0.7F, progress * -120, faded);
            pose.popPose();
        }
        super.render(burst, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellBurst burst) {
        return STAR;
    }
}
