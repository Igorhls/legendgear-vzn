package dev.legendgear.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Dissolves back into sugar when it touches water or gets rained on. */
public class SugarCubeBlock extends Block {
    public static final MapCodec<SugarCubeBlock> CODEC = simpleCodec(SugarCubeBlock::new);

    public SugarCubeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SugarCubeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        dissolveIfWet(level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos,
            boolean moved) {
        dissolveIfWet(level, pos);
    }

    @Override
    public void handlePrecipitation(BlockState state, Level level, BlockPos pos, Biome.Precipitation precipitation) {
        if (precipitation == Biome.Precipitation.RAIN) {
            level.destroyBlock(pos, true);
        }
    }

    private static void dissolveIfWet(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (direction != Direction.DOWN && level.getFluidState(pos.relative(direction)).is(FluidTags.WATER)) {
                level.destroyBlock(pos, true);
                return;
            }
        }
    }
}
