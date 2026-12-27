package dev.legendgear.world;

import com.mojang.serialization.Codec;
import dev.legendgear.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Bomb flowers on the banks of lava. */
public class BombFlowerFeature extends Feature<NoneFeatureConfiguration> {
    private static final int SPREAD = 4;

    public BombFlowerFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockState flower = ModBlocks.BOMB_FLOWER.get().defaultBlockState();
        boolean placed = false;
        for (BlockPos pos : BlockPos.betweenClosed(context.origin().offset(-SPREAD, -2, -SPREAD),
                context.origin().offset(SPREAD, 2, SPREAD))) {
            if (level.isEmptyBlock(pos) && flower.canSurvive(level, pos) && context.random().nextBoolean()) {
                placed |= level.setBlock(pos, flower, Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }
}
