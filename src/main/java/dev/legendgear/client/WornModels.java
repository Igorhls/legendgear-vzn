package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.legendgear.LegendGear;
import dev.legendgear.item.IcarusWingsItem;
import dev.legendgear.player.Gliding;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Gear drawn on the body of whoever wears it. Each piece hangs from a part of the wearer's own model. */
final class WornModels {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(LegendGear.id("worn"), "main");
    private static final RenderType TEXTURE =
            RenderType.entityCutoutNoCull(LegendGear.id("textures/entity/wearables.png"));
    private static final float FOLDED = 1.05F;
    private static final float SPREAD = 0.25F;
    private static final float FLAP = 0.35F;
    private static final float OPEN = 0.08F;
    private static final float RAISED = 0.45F;
    private static ModelPart root;

    /** What to draw, and the body part it follows. */
    enum Piece {
        AERO_AMULET, GEO_AMULET, PYRO_AMULET, QUIVER, BOMB_BAG, TITAN_BAND, PHOENIX_FEATHER, ICARUS_WINGS
    }

    static void bake(EntityModelSet models) {
        root = models.bakeLayer(LAYER);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("cord", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, 0, -2, 8, 6, 4, new CubeDeformation(0.35F)), PartPose.ZERO);
        String[] gems = {"aero", "geo", "pyro"};
        for (int i = 0; i < gems.length; i++) {
            root.addOrReplaceChild(gems[i], CubeListBuilder.create().texOffs(24 + i * 8, 0)
                    .addBox(-1.5F, 3.6F, -3.1F, 3, 3, 1), PartPose.ZERO);
        }
        root.addOrReplaceChild("strap", CubeListBuilder.create().texOffs(0, 24)
                .addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(0.4F)), PartPose.ZERO);
        root.addOrReplaceChild("quiver", CubeListBuilder.create().texOffs(0, 10).addBox(-2, 0, 0, 4, 10, 3)
                .texOffs(14, 10).addBox(-1.5F, -3, 0.5F, 3, 3, 2),
                PartPose.offsetAndRotation(-2.2F, 1.2F, 2.4F, 0, 0, -0.5F));
        root.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(24, 24)
                .addBox(-4, 9, -2, 8, 2, 4, new CubeDeformation(0.4F)), PartPose.ZERO);
        root.addOrReplaceChild("bag", CubeListBuilder.create().texOffs(28, 10).addBox(-2, 0, -1.5F, 4, 4, 3),
                PartPose.offsetAndRotation(4.6F, 9.6F, 0, 0, -Mth.HALF_PI, 0));
        root.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(24, 32)
                .addBox(-2, 6, -2, 4, 2, 4, new CubeDeformation(0.5F)), PartPose.ZERO);
        root.addOrReplaceChild("feather", CubeListBuilder.create().texOffs(48, 0).addBox(0, -8, 0, 0, 8, 5),
                PartPose.offsetAndRotation(4.4F, -2.5F, -1.5F, -0.75F, 0.45F, 0));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 40).addBox(0, 0, 0, 12, 14, 0),
                PartPose.offset(0.8F, 1, 2.6F));
        root.addOrReplaceChild("right_wing",
                CubeListBuilder.create().texOffs(0, 40).mirror().addBox(-12, 0, 0, 12, 14, 0),
                PartPose.offset(-0.8F, 1, 2.6F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static void render(Piece piece, HumanoidModel<?> wearer, LivingEntity entity, float age, PoseStack pose,
            MultiBufferSource buffers, int light) {
        if (root == null || entity.isInvisible()) {
            return;
        }
        pose.pushPose();
        switch (piece) {
            case AERO_AMULET -> hang(wearer.body, pose, buffers, light, "cord", "aero");
            case GEO_AMULET -> hang(wearer.body, pose, buffers, light, "cord", "geo");
            case PYRO_AMULET -> hang(wearer.body, pose, buffers, light, "cord", "pyro");
            case QUIVER -> hang(wearer.body, pose, buffers, light, "strap", "quiver");
            case BOMB_BAG -> hang(wearer.body, pose, buffers, light, "belt", "bag");
            case PHOENIX_FEATHER -> hang(wearer.head, pose, buffers, LightTexture.FULL_BRIGHT, "feather");
            case TITAN_BAND -> {
                wearer.rightArm.translateAndRotate(pose);
                boolean slim = entity instanceof AbstractClientPlayer player
                        && player.getSkin().model() == PlayerSkin.Model.SLIM;
                pose.translate(slim ? -0.5F / 16 : -1F / 16, 0, 0);
                pose.scale(slim ? 0.8F : 1, 1, 1);
                draw(pose, buffers, light, "cuff");
            }
            case ICARUS_WINGS -> {
                boolean gliding = entity instanceof Player player && Gliding.isGliding(player);
                boolean airborne = !entity.onGround() && !entity.isPassenger() && !entity.isInWater();
                float angle = gliding ? OPEN + Mth.sin(age * 0.15F) * 0.05F
                        : airborne ? SPREAD + Mth.sin(age * 0.6F) * FLAP : FOLDED + Mth.sin(age * 0.05F) * 0.04F;
                ModelPart left = root.getChild("left_wing");
                ModelPart right = root.getChild("right_wing");
                left.yRot = -angle;
                right.yRot = angle;
                left.zRot = gliding ? -RAISED : 0;
                right.zRot = gliding ? RAISED : 0;
                hang(wearer.body, pose, buffers, light, "left_wing", "right_wing");
            }
        }
        pose.popPose();
    }

    private static void hang(ModelPart from, PoseStack pose, MultiBufferSource buffers, int light, String... parts) {
        from.translateAndRotate(pose);
        draw(pose, buffers, light, parts);
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, String... parts) {
        VertexConsumer buffer = buffers.getBuffer(TEXTURE);
        for (String part : parts) {
            root.getChild(part).render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        }
    }

    static final class ChestWings extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        ChestWings(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof IcarusWingsItem) {
                WornModels.render(Piece.ICARUS_WINGS, getParentModel(), player, age, pose, buffers, light);
            }
        }
    }

    private WornModels() {}
}
