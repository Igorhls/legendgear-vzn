package dev.legendgear.gametest;

import dev.legendgear.LegendGear;
import dev.legendgear.event.LootEvents;
import dev.legendgear.registry.ModBiomes;
import dev.legendgear.registry.ModBlocks;
import dev.legendgear.registry.ModFeatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LegendGear.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StarFieldTests {
    private static final String FLOOR = "gametest_floor";
    private static final int CRATERS = 40;

    @GameTest(template = FLOOR, batch = "star_field")
    public static void cratersAreBowlsOfStarrySand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int stars = 0;
        for (int i = 0; i < CRATERS; i++) {
            // Over a hollow, as if above a cave.
            BlockPos center = helper.absolutePos(BlockPos.ZERO).offset(-1000, 0, -2000 + i * 24).atY(120);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -4, -8), center.offset(8, 0, 8))) {
                level.setBlock(pos, (pos.getY() == center.getY() ? Blocks.GRASS_BLOCK : Blocks.DIRT)
                        .defaultBlockState(), 2);
            }
            helper.assertTrue(ModFeatures.STAR_CRATER.get().place(NoneFeatureConfiguration.INSTANCE, level,
                    level.getChunkSource().getGenerator(), RandomSource.create(i), center.above()), "crater " + i);
            int sand = 0;
            int starsHere = 0;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -5, -8), center.offset(8, 1, 8))) {
                BlockState state = level.getBlockState(pos);
                if (state.is(ModBlocks.STARRY_SAND.get())) {
                    sand++;
                    helper.assertFalse(level.getBlockState(pos.below()).isAir(), "sand should rest on something");
                }
                starsHere += state.is(ModBlocks.STARSTONE.get()) ? 1 : 0;
            }
            helper.assertTrue(sand > 20, "sand in crater " + i + ": " + sand);
            helper.assertTrue(starsHere <= 1, "stars in crater " + i + ": " + starsHere);
            helper.assertTrue(level.getBlockState(center).isAir(), "the middle should be dug out");
            stars += starsHere;
        }
        helper.assertTrue(stars >= 4 && stars <= 22, "stars in " + CRATERS + " craters: " + stars);
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "star_field")
    public static void cratersSpareBuildings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(BlockPos.ZERO).offset(-1100, 0, -2000).atY(120);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, 0, -8), center.offset(8, 0, 8))) {
            level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), 2);
        }
        helper.assertFalse(ModFeatures.STAR_CRATER.get().place(NoneFeatureConfiguration.INSTANCE, level,
                level.getChunkSource().getGenerator(), RandomSource.create(1), center.above()), "crater in a floor");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "star_field")
    public static void starFieldAttractsStars(GameTestHelper helper) {
        var biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME)
                .getOrThrow(ModBiomes.STAR_FIELD);
        helper.assertTrue(biome.is(ModBiomes.FREQUENT_STARFALL), "starfall tag");
        helper.assertTrue(biome.is(net.minecraft.tags.BiomeTags.IS_OVERWORLD), "overworld tag");
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "star_field")
    public static void dropRatesKeepTheirAverage(GameTestHelper helper) {
        RandomSource random = RandomSource.create(5);
        for (double rate : new double[] {0, 0.25, 1, 2.5}) {
            int total = 0;
            for (int i = 0; i < 4000; i++) {
                total += LootEvents.scale(1, rate, random);
            }
            helper.assertTrue(Math.abs(total / 4000.0 - rate) < 0.04, "rate " + rate + " gave " + total / 4000.0);
        }
        helper.succeed();
    }

    private StarFieldTests() {}
}
