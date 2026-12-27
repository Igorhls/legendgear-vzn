package dev.legendgear.item;

import dev.legendgear.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Hold use to play. Looking up or down picks the note, and sneaking switches to a second scale. */
public class ReedPipesItem extends Item {
    private static final int[] NOTES = {0, 3, 7, 9, 12};
    private static final int[] SNEAKING_NOTES = {-1, 2, 5, 8, 11};
    private static final int USE_DURATION = 72000;
    /** Length of a sustained sample at normal pitch. */
    private static final float SUSTAIN_TICKS = 5;

    public ReedPipesItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide) {
            return;
        }
        int elapsed = USE_DURATION - remaining;
        int note = noteFor(entity.getXRot(), entity.isShiftKeyDown());
        float pitch = pitchOf(note);
        if (elapsed == 0 || note != noteFor(entity.xRotO, entity.isShiftKeyDown())) {
            play(level, entity, ModSounds.FLUTE_ATTACK.get(), pitch);
        } else if (elapsed % Math.max(1, Math.round(SUSTAIN_TICKS / pitch)) == 0) {
            play(level, entity, ModSounds.FLUTE_SUSTAIN.get(), pitch);
        }
    }

    public static int noteFor(float xRot, boolean sneaking) {
        int[] notes = sneaking ? SNEAKING_NOTES : NOTES;
        int index = Mth.floor((90 - xRot) / 180 * (notes.length - 1) + 0.5F);
        return notes[Mth.clamp(index, 0, notes.length - 1)];
    }

    private static float pitchOf(int note) {
        return (float) Math.pow(2, (note - 11) / 12.0);
    }

    private static void play(Level level, LivingEntity entity, SoundEvent sound, float pitch) {
        level.playSound(null, entity.blockPosition(), sound, SoundSource.RECORDS, 1, pitch);
        if (level instanceof net.minecraft.server.level.ServerLevel server && sound == ModSounds.FLUTE_ATTACK.get()) {
            server.sendParticles(ParticleTypes.NOTE, entity.getX(), entity.getEyeY() + 0.4, entity.getZ(), 0,
                    pitch / 2, 0, 0, 1);
        }
    }
}
