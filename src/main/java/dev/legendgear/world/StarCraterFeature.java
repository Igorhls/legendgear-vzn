package dev.legendgear.world;

import com.mojang.serialization.Codec;
import dev.legendgear.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** The mark of a star that fell long ago: a bowl of starry sand, now and then with the star still in it. */
public class StarCraterFeature extends Feature<NoneFeatureConfiguration> {
    private static final int MIN_RADIUS = 3;
    private static final int RADIUS_FUZZ = 3;
    private static final int MAX_SLOPE = 2;
    private static final float STAR_CHANCE = 0.3F;
    private static final float RIM_ROCK_CHANCE = 0.35F;

    public StarCraterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int radius = MIN_RADIUS + random.nextInt(RADIUS_FUZZ);
        BlockPos center = ground(level, context.origin());
        for (int[] edge : new int[][] {{0, 0}, {radius, 0}, {-radius, 0}, {0, radius}, {0, -radius}}) {
            BlockPos pos = ground(level, center.offset(edge[0], 0, edge[1]));
            if (Math.abs(pos.getY() - center.getY()) > MAX_SLOPE || !level.getBlockState(pos).is(BlockTags.DIRT)) {
                return false;
            }
        }
        int depth = radius / 2 + 1;
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                BlockPos surface = ground(level, center.offset(x, 0, z));
                if (!level.getBlockState(surface).is(BlockTags.DIRT)) {
                    continue;
                }
                double distance = Math.sqrt(x * x + z * z) / radius;
                if (distance <= 1) {
                    dig(level, surface, center.getY() - (int) Math.round(depth * (1 - distance * distance)));
                } else if (distance <= 1 + 1.0 / radius && random.nextFloat() < RIM_ROCK_CHANCE) {
                    set(level, surface, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                }
            }
        }
        if (random.nextFloat() < STAR_CHANCE) {
            set(level, center.below(depth), ModBlocks.STARSTONE.get().defaultBlockState());
        }
        return true;
    }

    private void dig(WorldGenLevel level, BlockPos surface, int floor) {
        for (int y = surface.getY(); y > floor; y--) {
            set(level, surface.atY(y), Blocks.AIR.defaultBlockState());
        }
        BlockPos bottom = surface.atY(Math.min(floor, surface.getY()));
        if (!level.getBlockState(bottom.below()).isSolidRender(level, bottom.below())) {
            // Keeps the sand from pouring into a cave.
            set(level, bottom.below(), Blocks.DIRT.defaultBlockState());
        }
        set(level, bottom, ModBlocks.STARRY_SAND.get().defaultBlockState());
    }

    private static BlockPos ground(WorldGenLevel level, BlockPos column) {
        return level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, column).below();
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
