package dev.legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.legendgear.registry.ModItems;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Shows gear worn in Curios slots. Never load it unless Curios is installed. */
final class CuriosRenderers {
    static void register() {
        show(ModItems.AERO_AMULET, WornModels.Piece.AERO_AMULET);
        show(ModItems.GEO_AMULET, WornModels.Piece.GEO_AMULET);
        show(ModItems.PYRO_AMULET, WornModels.Piece.PYRO_AMULET);
        show(ModItems.QUIVER, WornModels.Piece.QUIVER);
        show(ModItems.BOMB_BAG, WornModels.Piece.BOMB_BAG);
        show(ModItems.TITAN_BAND, WornModels.Piece.TITAN_BAND);
        show(ModItems.PHOENIX_FEATHER, WornModels.Piece.PHOENIX_FEATHER);
        show(ModItems.ICARUS_WINGS, WornModels.Piece.ICARUS_WINGS);
    }

    private static void show(ItemLike item, WornModels.Piece piece) {
        CuriosRendererRegistry.register(item.asItem(), () -> new Renderer(piece));
    }

    private record Renderer(WornModels.Piece piece) implements ICurioRenderer {
        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot,
                PoseStack pose, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float limbSwing,
                float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            if (parent.getModel() instanceof HumanoidModel<?> wearer) {
                WornModels.render(piece, wearer, slot.entity(), age, pose, buffers, light);
            }
        }
    }

    private CuriosRenderers() {}
}
