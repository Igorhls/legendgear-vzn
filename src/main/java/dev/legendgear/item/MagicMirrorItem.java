package dev.legendgear.item;

import dev.legendgear.registry.ModComponents;
import dev.legendgear.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Remembers the last place under the open sky, and returns there from underground. */
public class MagicMirrorItem extends Item {
    private static final int USE_DURATION = 70;
    private static final int SOUND_INTERVAL = 8;

    public MagicMirrorItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        // Standing still must not resend the item, so the point is only written when it changes.
        if (!level.isClientSide && entity.tickCount % 10 == 0 && level.dimensionType().natural()
                && entity.onGround() && level.canSeeSky(entity.blockPosition().above(2))) {
            GlobalPos here = GlobalPos.of(level.dimension(), entity.blockPosition());
            if (!here.equals(stack.get(ModComponents.MIRROR_POINT))) {
                stack.set(ModComponents.MIRROR_POINT, here);
            }
        }
    }

    /** Lit up while there is somewhere to return to. */
    public static boolean canReturn(ItemStack stack, Level level, Entity holder) {
        GlobalPos point = stack.get(ModComponents.MIRROR_POINT);
        return point != null && point.dimension() == level.dimension()
                && !level.canSeeSky(holder.blockPosition().above(2));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canReturn(stack, level, player)) {
            player.playSound(SoundEvents.FIRE_EXTINGUISH, 0.5F, 0.5F);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        int elapsed = USE_DURATION - remaining;
        if (level.isClientSide) {
            float progress = (float) elapsed / USE_DURATION;
            for (int arm = 0; arm < 3; arm++) {
                double angle = Math.PI * 6 * progress + arm * Mth.TWO_PI / 3;
                double radius = 2 * (1 - progress);
                level.addParticle(ParticleTypes.WITCH, entity.getX() + Math.cos(angle) * radius, entity.getY(),
                        entity.getZ() + Math.sin(angle) * radius, 0, 0.1, 0);
            }
        } else if (elapsed % SOUND_INTERVAL == 0) {
            level.playSound(null, entity.blockPosition(), ModSounds.MIRROR.get(), SoundSource.PLAYERS, 0.3F,
                    0.2F * (2 + (float) elapsed / SOUND_INTERVAL));
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel && canReturn(stack, level, entity)) {
            BlockPos target = stack.get(ModComponents.MIRROR_POINT).pos();
            while (!level.noCollision(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(
                    target.getBottomCenter())) && target.getY() < level.getMaxBuildHeight()) {
                target = target.above();
            }
            playTravel(serverLevel, entity);
            entity.stopRiding();
            entity.resetFallDistance();
            entity.teleportTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
            playTravel(serverLevel, entity);
        }
        return stack;
    }

    private static void playTravel(ServerLevel level, LivingEntity entity) {
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getY(0.5), entity.getZ(), 50, 0.3, 0.6,
                0.3, 0.1);
        level.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 1);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}
