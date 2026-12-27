package dev.legendgear.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Fullbright, additively blended, double-sided quads. Extends RenderStateShard only to reach its constants. */
final class GlowRenderType extends RenderStateShard {
    private static final Function<ResourceLocation, RenderType> CACHE = Util.memoize(texture -> RenderType.create(
            "legendgear_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    static RenderType of(ResourceLocation texture) {
        return CACHE.apply(texture);
    }

    private GlowRenderType() {
        super("unused", () -> {}, () -> {});
    }
}
