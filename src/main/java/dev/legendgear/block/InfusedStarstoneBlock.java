package dev.legendgear.block;

import dev.legendgear.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Has a block entity only so that a rainbow can be drawn over it. */
public class InfusedStarstoneBlock extends Block implements EntityBlock {
    public InfusedStarstoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Shimmer(pos, state);
    }

    public static final class Shimmer extends BlockEntity {
        public Shimmer(BlockPos pos, BlockState state) {
            super(ModBlockEntities.SHIMMER.get(), pos, state);
        }
    }
}
