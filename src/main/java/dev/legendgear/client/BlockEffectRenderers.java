package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.legendgear.LegendGear;
import dev.legendgear.block.HeldItemBlockEntity;
import dev.legendgear.block.InfusedStarstoneBlock;
import dev.legendgear.block.SkybeamBlockEntity;
import dev.legendgear.block.SwordPedestalBlock;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

/** What sword pedestals, skybeams and infused starstone draw besides their block models. */
final class BlockEffectRenderers {
    /** The sword, point down in the stone. */
    static final class Pedestal implements BlockEntityRenderer<HeldItemBlockEntity> {
        @Override
        public void render(HeldItemBlockEntity pedestal, float partialTick, PoseStack pose, MultiBufferSource buffers,
                int light, int overlay) {
            // Clay jars share the block entity, but keep their contents hidden.
            if (pedestal.getItem().isEmpty()
                    || !(pedestal.getBlockState().getBlock() instanceof SwordPedestalBlock)) {
                return;
            }
            pose.pushPose();
            pose.translate(0.5, 0.95, 0.5);
            if (pedestal.getBlockState().getValue(SwordPedestalBlock.AXIS) == Direction.Axis.Z) {
                pose.mulPose(Axis.YP.rotationDegrees(90));
            }
            // Sword sprites point to the upper right corner.
            pose.mulPose(Axis.ZP.rotationDegrees(225));
            Minecraft.getInstance().getItemRenderer().renderStatic(pedestal.getItem(), ItemDisplayContext.NONE, light,
                    overlay, pose, buffers, pedestal.getLevel(), 0);
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(HeldItemBlockEntity pedestal) {
            return new AABB(pedestal.getBlockPos()).expandTowards(0, 1, 0);
        }
    }

    /** Crossed sheets of light that rise far above the block. */
    static final class Skybeam implements BlockEntityRenderer<SkybeamBlockEntity> {
        private static final ResourceLocation BEAM = LegendGear.id("textures/entity/falling_star_beam.png");
        private static final int SHEETS = 8;
        private static final float HEIGHT = 60;

        @Override
        public void render(SkybeamBlockEntity beam, float partialTick, PoseStack pose, MultiBufferSource buffers,
                int light, int overlay) {
            float power = beam.power(partialTick);
            if (power <= 0) {
                return;
            }
            float phase = Util.getMillis() % 4000 / 4000F;
            VertexConsumer buffer = buffers.getBuffer(GlowRenderType.of(BEAM));
            for (int i = 0; i < SHEETS; i++) {
                pose.pushPose();
                pose.translate(0.5, 1, 0.5);
                pose.mulPose(Axis.YP.rotationDegrees(180F * i / SHEETS + 90 * phase));
                int color = FastColor.ARGB32.lerp(0.55F, Rainbow.color(phase + (float) i / SHEETS), 0xFF000000);
                GlowQuads.quad(buffer, pose, -power, 0, power, HEIGHT * power, color);
                pose.popPose();
            }
        }

        @Override
        public boolean shouldRenderOffScreen(SkybeamBlockEntity beam) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 256;
        }

        @Override
        public AABB getRenderBoundingBox(SkybeamBlockEntity beam) {
            return new AABB(beam.getBlockPos()).expandTowards(0, HEIGHT, 0).inflate(1, 0, 1);
        }
    }

    /** A rainbow that drifts across neighboring blocks as if they were one surface. */
    static final class Shimmer implements BlockEntityRenderer<InfusedStarstoneBlock.Shimmer> {
        private static final RenderType RAINBOW =
                RenderType.entityTranslucent(LegendGear.id("textures/entity/chaos_rainbow.png"));
        private static final int COLOR = 0x99FFFFFF;
        private static final float BLOCK_SPAN = 1 / 32F;
        private static final int CYCLE_MILLIS = 8000;
        private static final float OFFSET = 0.002F;

        @Override
        public void render(InfusedStarstoneBlock.Shimmer block, float partialTick, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            BlockPos pos = block.getBlockPos();
            float v = Math.floorMod(pos.getX() + pos.getY() + pos.getZ(), 64) / 64F
                    - Util.getMillis() % CYCLE_MILLIS / (float) CYCLE_MILLIS;
            VertexConsumer buffer = buffers.getBuffer(RAINBOW);
            for (Direction side : Direction.values()) {
                if (block.getLevel() != null && !Block.shouldRenderFace(block.getBlockState(), block.getLevel(), pos,
                        side, pos.relative(side))) {
                    continue;
                }
                pose.pushPose();
                pose.translate(0.5, 0.5, 0.5);
                pose.mulPose(side.getRotation());
                PoseStack.Pose last = pose.last();
                float y = 0.5F + OFFSET;
                GlowQuads.vertex(buffer, last, -0.5F, y, 0.5F, 0, v, COLOR);
                GlowQuads.vertex(buffer, last, 0.5F, y, 0.5F, BLOCK_SPAN, v, COLOR);
                GlowQuads.vertex(buffer, last, 0.5F, y, -0.5F, BLOCK_SPAN, v + BLOCK_SPAN, COLOR);
                GlowQuads.vertex(buffer, last, -0.5F, y, -0.5F, 0, v + BLOCK_SPAN, COLOR);
                pose.popPose();
            }
        }
    }

    private BlockEffectRenderers() {}
}
