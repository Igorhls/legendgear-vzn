package dev.legendgear.world;

import com.mojang.serialization.Codec;
import dev.legendgear.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Twelve mystic shrubs, sometimes in a ring around empty ground, sometimes scattered. */
public class ShrubPatchFeature extends Feature<NoneFeatureConfiguration> {
    private static final int SHRUBS = 12;
    private static final float RING_CHANCE = 0.3F;
    private static final int[][] RING = {
            {3, 1}, {3, -1}, {-3, 1}, {-3, -1}, {1, 3}, {-1, 3}, {1, -3}, {-1, -3}, {2, 2}, {2, -2}, {-2, 2}, {-2, -2}};

    public ShrubPatchFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockState shrub = ModBlocks.MYSTIC_SHRUB.get().defaultBlockState();
        RandomSource random = context.random();
        if (random.nextFloat() < RING_CHANCE) {
            return plantRing(context.level(), context.origin(), shrub) > 0;
        }
        int planted = 0;
        for (int i = 0; i < SHRUBS * 3 && planted < SHRUBS; i++) {
            BlockPos pos = context.origin().offset(random.nextInt(4) - random.nextInt(4), 0,
                    random.nextInt(4) - random.nextInt(4));
            planted += plant(context.level(), pos, shrub) ? 1 : 0;
        }
        return planted > 0;
    }

    /** Plants wherever the ring finds soil; returns how many shrubs took root. */
    public static int plantRing(LevelAccessor level, BlockPos center, BlockState shrub) {
        int planted = 0;
        for (int[] offset : RING) {
            planted += plant(level, center.offset(offset[0], 0, offset[1]), shrub) ? 1 : 0;
        }
        return planted;
    }

    private static boolean plant(LevelAccessor level, BlockPos column, BlockState shrub) {
        for (int dy = 2; dy >= -2; dy--) {
            BlockPos pos = column.above(dy);
            BlockState current = level.getBlockState(pos);
            if (current.canBeReplaced() && current.getFluidState().isEmpty() && !current.is(shrub.getBlock())
                    && shrub.canSurvive(level, pos)) {
                return level.setBlock(pos, shrub, Block.UPDATE_CLIENTS);
            }
        }
        return false;
    }
}
