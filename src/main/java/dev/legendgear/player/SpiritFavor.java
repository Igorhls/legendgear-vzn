package dev.legendgear.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.legendgear.entity.FallingStar;
import dev.legendgear.registry.ModAttachments;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModSounds;
import dev.legendgear.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * A player's standing with the Endchild. Repeated offerings lose value until the spirit's interest recovers.
 * The original only counted favor; here, every full measure of it calls down a star.
 */
public record SpiritFavor(int favor, int recentCharge, long lastOffering) {
    public static final Codec<SpiritFavor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("favor").forGetter(SpiritFavor::favor),
            Codec.INT.fieldOf("recent_charge").forGetter(SpiritFavor::recentCharge),
            Codec.LONG.fieldOf("last_offering").forGetter(SpiritFavor::lastOffering)
    ).apply(instance, SpiritFavor::new));

    public static final int FAVOR_PER_STAR = 300;
    private static final int COOLDOWN = 20 * 60 * 5;
    private static final float STALENESS = 0.125F;
    private static final int IMPRESSIVE = 50;
    private static final int CURIOSITY_VALUE = 30;
    private static final int CURIOSITY_COMMENTS = 4;
    private static final int GIFT_COMMENTS = 7;

    public SpiritFavor() {
        this(0, 0, 0);
    }

    /** Value of one item as an offering, or 0 if the spirit does not want it. */
    public static int valueOf(ItemStack stack) {
        if (stack.is(ModItems.STARDUST)) {
            return 10;
        } else if (stack.is(ModItems.INFUSED_STARDUST)) {
            return 20;
        } else if (stack.is(ModItems.STAR_PIECE)) {
            return 50;
        } else if (stack.is(ModItems.INFUSED_STAR_PIECE)) {
            return 100;
        } else if (stack.is(ModItems.STARSTONE)) {
            return 500;
        } else if (stack.is(ModItems.INFUSED_STARSTONE)) {
            return 1000;
        }
        return stack.is(ModTags.SPIRIT_OFFERINGS) ? CURIOSITY_VALUE : 0;
    }

    /** The state after offering {@code value} at {@code time}. */
    public SpiritFavor offered(int value, long time) {
        long elapsed = time - lastOffering;
        int charge = elapsed >= COOLDOWN ? 0 : (int) (recentCharge * (1 - (double) elapsed / COOLDOWN));
        int gained = charge >= value ? (int) (value * STALENESS) : (int) (value - charge + charge * STALENESS);
        return new SpiritFavor(favor + gained, charge + gained, time);
    }

    public static void offer(ServerPlayer player, ItemStack stack, BlockPos altar) {
        // Bigger stacks please the spirit more, with diminishing returns.
        int value = (int) (valueOf(stack) * Math.sqrt(stack.getCount()));
        SpiritFavor before = player.getData(ModAttachments.SPIRIT_FAVOR);
        SpiritFavor after = before.offered(value, player.level().getGameTime());
        player.setData(ModAttachments.SPIRIT_FAVOR, after);

        player.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, altar.getX() + 0.5, altar.getY() + 1,
                altar.getZ() + 0.5, 40, 0.2, 0.2, 0.2, 0.1);
        player.level().playSound(null, altar, ModSounds.TRANSFORM.get(), SoundSource.BLOCKS, 0.7F, 1.2F);

        String comments = stack.is(ModTags.SPIRIT_OFFERINGS) ? "curiosity" : value >= IMPRESSIVE ? "gift" : null;
        if (comments != null) {
            int variants = comments.equals("gift") ? GIFT_COMMENTS : CURIOSITY_COMMENTS;
            player.sendSystemMessage(Component.translatable(
                    "spirit.legendgear.endchild." + comments + "." + player.getRandom().nextInt(variants))
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        }
        stack.consume(stack.getCount(), player);
        for (int i = before.favor / FAVOR_PER_STAR; i < after.favor / FAVOR_PER_STAR; i++) {
            FallingStar.spawnNear(player);
        }
    }
}
