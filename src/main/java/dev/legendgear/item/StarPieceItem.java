package dev.legendgear.item;

import dev.legendgear.Config;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Hold use to spend experience levels and infuse one piece. */
public class StarPieceItem extends Item {
    private static final int INFUSE_TICKS = 64;
    private static final int SOUND_AT_REMAINING = 56;

    public StarPieceItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return INFUSE_TICKS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canInfuse(player)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide) {
            level.addParticle(ParticleTypes.ENCHANT, entity.getRandomX(1.0), entity.getEyeY() + 0.5,
                    entity.getRandomZ(1.0), 0, 0, 0);
        } else if (remaining == SOUND_AT_REMAINING) {
            playSound(level, entity, ModSounds.INFUSE_START.get());
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof Player player) || !canInfuse(player)) {
            return stack;
        }
        if (!player.hasInfiniteMaterials()) {
            player.giveExperienceLevels(-Config.INFUSE_LEVELS.get());
        }
        stack.shrink(1);
        playSound(level, player, ModSounds.INFUSE_FINISH.get());

        ItemStack infused = ModItems.INFUSED_STAR_PIECE.toStack();
        if (stack.isEmpty()) {
            return infused;
        }
        if (!player.addItem(infused)) {
            player.drop(infused, false);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.legendgear.star_piece.infuse",
                Config.getOrDefault(Config.INFUSE_LEVELS)).withStyle(ChatFormatting.GRAY));
    }

    private static boolean canInfuse(Player player) {
        return player.hasInfiniteMaterials() || player.experienceLevel >= Config.INFUSE_LEVELS.get();
    }

    private static void playSound(Level level, LivingEntity entity, SoundEvent sound) {
        level.playSound(null, entity.blockPosition(), sound, SoundSource.PLAYERS, 0.2F, 1.0F);
    }
}
