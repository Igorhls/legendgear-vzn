package dev.legendgear.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Blinks the block it is used on to a random free spot nearby. */
public class CatalystItem extends Item {
    private static final int ATTEMPTS = 100;
    private static final int RANGE = 7;
    private static final int HEIGHT = 3;

    public CatalystItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0 || context.getPlayer() == null
                || !context.getPlayer().mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        RandomSource random = level.random;
        for (int i = 0; i < ATTEMPTS; i++) {
            BlockPos target = pos.offset(random.nextIntBetweenInclusive(-RANGE, RANGE),
                    random.nextIntBetweenInclusive(-HEIGHT, HEIGHT), random.nextIntBetweenInclusive(-RANGE, RANGE));
            if (level.isInWorldBounds(target) && level.isEmptyBlock(target) && state.canSurvive(level, target)) {
                level.removeBlock(pos, false);
                level.setBlockAndUpdate(target, state);
                playEffects(serverLevel, pos);
                playEffects(serverLevel, target);
                context.getItemInHand().consume(1, context.getPlayer());
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.FAIL;
    }

    private static void playEffects(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 30, 0.3, 0.3,
                0.3, 0.3);
        level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.7F, 1.3F);
    }
}
