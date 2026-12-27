package dev.legendgear.client;

import dev.legendgear.LegendGear;
import dev.legendgear.event.VesselEvents;
import dev.legendgear.player.Stamina;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

/** The stamina wheel beside the crosshair, with another ring for each hundred points. It hides while full. */
@EventBusSubscriber(modid = LegendGear.MOD_ID, value = Dist.CLIENT)
final class StaminaHud {
    private static final int OFFSET = 32;
    private static final float FIRST_RADIUS = 5.5F;
    private static final float THICKNESS = 3;
    private static final float SPACING = 4;
    private static final long FADE_MILLIS = 600;
    /** Just too little to start sprinting. */
    private static final float TIRED_IMPULSE = 0.79F;

    private static final int TRACK = 0x000000;
    private static final int EXHAUSTED_TRACK = 0x7A1410;
    private static final int READY = 0x7BE04B;
    private static final int EXHAUSTED = 0xF04438;

    private static long lastSpent = -FADE_MILLIS;

    static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || player.isSpectator() || minecraft.options.hideGui) {
            return;
        }
        Stamina stamina = Stamina.of(player);
        long now = net.minecraft.Util.getMillis();
        if (!stamina.isFull()) {
            lastSpent = now;
        }
        float visible = 1 - Mth.clamp((float) (now - lastSpent) / FADE_MILLIS, 0, 1);
        if (visible <= 0.02F) {
            return;
        }
        float max = Stamina.max(player);
        float left = stamina.left(max);
        boolean bright = !stamina.isExhausted() || now / 200 % 2 == 0;
        int track = Math.round(0x90 * visible) << 24
                | (!stamina.isExhausted() ? TRACK : bright ? EXHAUSTED : EXHAUSTED_TRACK);
        int color = Math.round((bright ? 0xFF : 0x90) * visible) << 24 | (stamina.isExhausted() ? EXHAUSTED : READY);
        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() / 2F + OFFSET, graphics.guiHeight() / 2F, 0);
        for (int i = 0; i * Stamina.WHEEL < max; i++) {
            float size = Math.min(Stamina.WHEEL, max - i * Stamina.WHEEL) / Stamina.WHEEL * Mth.TWO_PI;
            float filled = Mth.clamp((left - i * Stamina.WHEEL) / Stamina.WHEEL * Mth.TWO_PI, 0, size);
            float inner = FIRST_RADIUS + i * SPACING;
            Rings.draw(graphics, 0, size, inner - 0.5F, inner + THICKNESS + 0.5F, 0, track);
            if (filled > 0) {
                Rings.draw(graphics, 0, filled, inner, inner + THICKNESS, 0, color);
            }
        }
        graphics.flush();
        graphics.pose().popPose();
    }

    /** Whoever ran out of breath can only walk until some of it comes back. */
    @SubscribeEvent
    static void onMove(MovementInputUpdateEvent event) {
        if (VesselEvents.isTiredBySprinting(event.getEntity()) && Stamina.of(event.getEntity()).isExhausted()) {
            event.getEntity().setSprinting(false);
            event.getInput().forwardImpulse = Math.min(event.getInput().forwardImpulse, TIRED_IMPULSE);
        }
    }

    private StaminaHud() {}
}
