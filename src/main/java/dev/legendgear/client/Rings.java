package dev.legendgear.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Draws parts of rings around the origin of the current pose. */
final class Rings {
    /** Angles are clockwise from the top. The gap is left free on both ends, unless the ring is whole. */
    static void draw(GuiGraphics graphics, float from, float to, float inner, float outer, float gap, int color) {
        boolean whole = to - from > Mth.TWO_PI - 0.01F;
        float innerGap = whole || inner == 0 ? 0 : gap / inner;
        float outerGap = whole ? 0 : gap / outer;
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        int parts = Math.max(1, Mth.ceil((to - from) * 14));
        for (int i = 0; i < parts; i++) {
            float start = (float) i / parts;
            float end = (float) (i + 1) / parts;
            vertex(graphics, buffer, Mth.lerp(start, from + outerGap, to - outerGap), outer, color);
            vertex(graphics, buffer, Mth.lerp(start, from + innerGap, to - innerGap), inner, color);
            vertex(graphics, buffer, Mth.lerp(end, from + innerGap, to - innerGap), inner, color);
            vertex(graphics, buffer, Mth.lerp(end, from + outerGap, to - outerGap), outer, color);
        }
    }

    private static void vertex(GuiGraphics graphics, VertexConsumer buffer, float angle, float radius, int color) {
        buffer.addVertex(graphics.pose().last(), Mth.sin(angle) * radius, -Mth.cos(angle) * radius, 0).setColor(color);
    }

    private Rings() {}
}
