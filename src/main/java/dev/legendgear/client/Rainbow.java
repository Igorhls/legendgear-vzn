package dev.legendgear.client;

import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** The saturated, slightly pastel rainbow used by all of LegendGear's star effects. */
final class Rainbow {
    /** Opaque ARGB color for a phase between 0 and 1. */
    static int color(float phase) {
        float angle = phase * Mth.TWO_PI;
        float r = Mth.sin(angle) + 1;
        float g = Mth.sin(angle + Mth.TWO_PI / 3) + 1;
        float b = Mth.sin(angle + Mth.TWO_PI * 2 / 3) + 1;
        float min = Math.min(r, Math.min(g, b));
        float range = Math.max(r, Math.max(g, b)) - min;
        // The original only lifts green and blue towards white, which gives the effect its cool tint.
        return FastColor.ARGB32.colorFromFloat(1, (r - min) / range, lift((g - min) / range), lift((b - min) / range));
    }

    private static float lift(float channel) {
        return channel * 0.5F + 0.5F;
    }

    private Rainbow() {}
}
