package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.legendgear.entity.Bomb;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The bomb sprite facing the camera, flashing and swelling as the fuse burns down. */
class BombRenderer extends EntityRenderer<Bomb> {
    private static final float SIZE = 0.75F;

    private final ItemRenderer items;

    BombRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
        shadowRadius = 0.2F;
    }

    @Override
    public void render(Bomb bomb, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack stack = bomb.getItem();
        boolean flashing = bomb.isFlashing();
        BakedModel model = flashing ? ExtraModels.get(ExtraModels.BOMB_FLASH)
                : items.getModel(stack, bomb.level(), null, bomb.getId());
        pose.pushPose();
        pose.translate(0, bomb.getBbHeight() / 2, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        float size = flashing ? SIZE * 1.1F : SIZE;
        pose.scale(size, size, size);
        items.render(stack, ItemDisplayContext.NONE, false, pose, buffers, flashing ? LightTexture.FULL_BRIGHT : light,
                OverlayTexture.NO_OVERLAY, model);
        pose.popPose();
        super.render(bomb, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Bomb bomb) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
