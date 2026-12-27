package dev.legendgear.item;

import dev.legendgear.player.Vessels;
import dev.legendgear.registry.ModSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Makes whoever uses it stronger for good. */
public class VesselItem extends Item {
    private static final int PARTICLES = 12;
    private static final double PARTICLE_DISTANCE = 1.3;

    private final Vessels.Kind kind;

    public VesselItem(Vessels.Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.consume(stack);
        }
        if (!Vessels.add(player, kind)) {
            player.displayClientMessage(Component.translatable("item.legendgear.vessel.full", kind.limit()), true);
            return InteractionResultHolder.fail(stack);
        }
        stack.consume(1, player);
        boolean heart = kind == Vessels.Kind.HEART;
        if (heart) {
            player.setHealth(player.getMaxHealth());
        }
        ParticleOptions particle = heart ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER;
        // A circle around the player, so that nothing appears right in front of their eyes.
        for (int i = 0; i < PARTICLES; i++) {
            double angle = Math.TAU * i / PARTICLES;
            serverLevel.sendParticles(particle, player.getX() + Math.cos(angle) * PARTICLE_DISTANCE,
                    player.getY(0.3 + 0.2 * (i % 3)), player.getZ() + Math.sin(angle) * PARTICLE_DISTANCE,
                    1, 0, 0, 0, 0);
        }
        level.playSound(null, player.blockPosition(), ModSounds.STAR_CAUGHT.get(), SoundSource.PLAYERS, 0.8F, 1);
        player.displayClientMessage(Component.translatable(getDescriptionId() + ".used", kind.used(player),
                kind.limit()), true);
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, false);
    }
}
