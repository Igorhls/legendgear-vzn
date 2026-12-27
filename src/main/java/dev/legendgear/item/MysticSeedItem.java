package dev.legendgear.item;

import dev.legendgear.block.MysticShrubBlock;
import dev.legendgear.registry.ModBlocks;
import dev.legendgear.registry.ModSounds;
import dev.legendgear.world.ShrubPatchFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Grows a ring of twelve mystic shrubs around the spot where it is planted. */
public class MysticSeedItem extends Item {
    public MysticSeedItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos center = context.getClickedPos().relative(context.getClickedFace());
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockState shrub = ModBlocks.MYSTIC_SHRUB.get().defaultBlockState()
                .setValue(MysticShrubBlock.STAGE, MysticShrubBlock.stageFor(level));
        if (ShrubPatchFeature.plantRing(level, center, shrub) == 0) {
            return InteractionResult.FAIL;
        }
        level.playSound(null, center, ModSounds.TRANSFORM.get(), SoundSource.PLAYERS, 1, 1);
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.CONSUME;
    }
}
