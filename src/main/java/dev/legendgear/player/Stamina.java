package dev.legendgear.player;

import dev.legendgear.registry.ModAttachments;
import dev.legendgear.registry.ModAttributes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * What a player has left for great efforts. Both sides count along, so that the client can react at once, and the
 * server corrects it now and then.
 */
public final class Stamina {
    /** One full turn of the stamina wheel. */
    public static final float WHEEL = 100;
    static final float REGENERATION = 2;
    static final int REST_TICKS = 10;
    /** After running out, this much has to come back first. */
    static final float RECOVERED = 50;

    private float spent;
    private int restDelay;
    private boolean exhausted;

    public static Stamina of(Player player) {
        return player.getData(ModAttachments.STAMINA);
    }

    public static float max(Player player) {
        return (float) player.getAttributeValue(ModAttributes.MAX_STAMINA);
    }

    public float left(float max) {
        return Math.max(0, max - spent);
    }

    public boolean isFull() {
        return spent == 0;
    }

    public boolean isExhausted() {
        return exhausted;
    }

    /** Makes one great effort, or returns false if there is not enough left for it. */
    public boolean spend(float cost, float max) {
        if (exhausted || spent + cost > max) {
            return false;
        }
        use(cost, max);
        return true;
    }

    /** Like {@link #spend}, but lets the client be a few ticks ahead. */
    public boolean spendLeniently(float cost, float max) {
        if (exhausted || spent + cost / 2 > max) {
            return false;
        }
        use(cost, max);
        return true;
    }

    /** One tick of an effort that goes on until the player gives up or runs out. */
    public void drain(float cost, float max) {
        use(cost, max);
        exhausted |= spent >= max;
    }

    private void use(float cost, float max) {
        spent = Mth.clamp(spent + cost, 0, max);
        restDelay = REST_TICKS;
    }

    /** One tick without any effort. Strength only comes back to those with something to stand, swim or sit on. */
    public void rest(boolean supported, float max) {
        spent = Math.min(spent, max);
        if (restDelay > 0) {
            restDelay--;
        } else if (supported) {
            spent = Math.max(0, spent - REGENERATION);
        }
        if (left(max) >= Math.min(RECOVERED, max)) {
            exhausted = false;
        }
    }

    public float spent() {
        return spent;
    }

    public void correct(float spent, boolean exhausted) {
        this.spent = spent;
        this.exhausted = exhausted;
    }
}
