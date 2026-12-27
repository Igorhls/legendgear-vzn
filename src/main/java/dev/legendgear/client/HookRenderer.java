package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.legendgear.entity.HookshotHook;
import dev.legendgear.registry.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** The barb, tied to its owner's hand by a line. */
class HookRenderer extends EntityRenderer<HookshotHook> {
    private static final int LINE_COLOR = 0xFF202020;

    private final ItemRenderer items;

    HookRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public void render(HookshotHook hook, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light) {
        Entity owner = hook.getOwner();
        if (owner instanceof LivingEntity living) {
            Vec3 line = handPosition(living, partialTick).subtract(hook.getPosition(partialTick));
            Vec3 normal = line.normalize();
            VertexConsumer buffer = buffers.getBuffer(RenderType.lines());
            PoseStack.Pose last = pose.last();
            buffer.addVertex(last, 0, 0, 0).setColor(LINE_COLOR)
                    .setNormal(last, (float) normal.x, (float) normal.y, (float) normal.z);
            buffer.addVertex(last, (float) line.x, (float) line.y, (float) line.z).setColor(LINE_COLOR)
                    .setNormal(last, (float) normal.x, (float) normal.y, (float) normal.z);

            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((float) (Mth.atan2(-line.x, -line.z) * Mth.RAD_TO_DEG)));
            pose.mulPose(Axis.XP.rotationDegrees((float) (Mth.atan2(line.y, line.horizontalDistance())
                    * Mth.RAD_TO_DEG)));
            pose.mulPose(Axis.YP.rotationDegrees(-90));
            pose.mulPose(Axis.ZP.rotationDegrees(-45));
            pose.scale(0.6F, 0.6F, 0.6F);
            items.render(ModItems.HOOKSHOT.toStack(), ItemDisplayContext.NONE, false, pose, buffers, light,
                    OverlayTexture.NO_OVERLAY, ExtraModels.get(ExtraModels.HOOKSHOT_BARB));
            pose.popPose();
        }
        super.render(hook, yaw, partialTick, pose, buffers, light);
    }

    /** Roughly where the item is held, both in first and third person. */
    private static Vec3 handPosition(LivingEntity owner, float partialTick) {
        float yaw = owner.getViewYRot(partialTick);
        return owner.getEyePosition(partialTick).add(Vec3.directionFromRotation(0, yaw).scale(0.4))
                .add(Vec3.directionFromRotation(0, yaw + 90).scale(0.3)).subtract(0, 0.4, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(HookshotHook hook) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
