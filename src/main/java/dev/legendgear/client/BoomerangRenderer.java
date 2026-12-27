package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.legendgear.entity.Boomerang;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** Lies flat and spins quickly. */
class BoomerangRenderer extends EntityRenderer<Boomerang> {
    private static final float DEGREES_PER_TICK = 45;

    private final ItemRenderer items;

    BoomerangRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(Boomerang boomerang, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        pose.pushPose();
        pose.translate(0, boomerang.getBbHeight() / 2, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.mulPose(Axis.ZP.rotationDegrees((boomerang.tickCount + partialTick) * DEGREES_PER_TICK));
        items.renderStatic(boomerang.getItem(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose,
                buffers, boomerang.level(), boomerang.getId());
        pose.popPose();
        super.render(boomerang, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Boomerang boomerang) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
