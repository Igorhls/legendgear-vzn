package dev.legendgear.gametest;

import dev.legendgear.LegendGear;
import dev.legendgear.entity.FallingStar;
import dev.legendgear.player.StarStats;
import dev.legendgear.registry.ModAttachments;
import dev.legendgear.registry.ModBlocks;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LegendGear.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LegendGearTests {
    private static final String FLOOR = "gametest_floor";
    private static final int CHARGE_COST = 10_000;

    // Stars explode on landing, so each of these runs in a batch of its own.
    @GameTest(template = FLOOR, batch = "star_fades", timeoutTicks = 600)
    public static void starLandsThenFadesIntoStardust(GameTestHelper helper) {
        FallingStar star = helper.spawn(ModEntities.FALLING_STAR.get(), new Vec3(4.5, 7, 4.5));
        helper.assertFalse(star.hasLanded(), "star should start in the air");
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(star.hasLanded(), "star should have landed");
            helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.STONE, 4, 1, 4);
        });
        helper.runAfterDelay(300, () -> helper.assertTrue(star.isAlive(), "star should still be twinkling"));
        helper.runAfterDelay(520, () -> {
            helper.assertTrue(star.isRemoved(), "star should have faded");
            helper.assertItemEntityPresent(ModItems.STARDUST.get());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void catchingStarGivesPiece(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        FallingStar star = helper.spawn(ModEntities.FALLING_STAR.get(), new Vec3(4.5, 7, 4.5));
        star.playerTouch(player);
        star.playerTouch(player);
        helper.assertTrue(star.isRemoved(), "caught star should be gone");
        helper.assertValueEqual(player.getInventory().countItem(ModItems.STAR_PIECE.get()), 1, "star pieces");
        helper.assertValueEqual(player.getData(ModAttachments.STAR_STATS).starsCollected(), 1, "stars collected");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void nightSkyEventuallyDropsStars(GameTestHelper helper) {
        StarStats stats = new StarStats();
        RandomSource random = RandomSource.create(1);
        int first = ticksUntilStar(stats, 1, random);
        helper.assertValueEqual(first, CHARGE_COST + 599, "ticks until first star");
        int second = ticksUntilStar(stats, 1, random);
        helper.assertTrue(second >= CHARGE_COST - 600 && second <= CHARGE_COST + 900, "second star after " + second);
        int hurried = ticksUntilStar(new StarStats(), 3, random);
        helper.assertValueEqual(hurried, CHARGE_COST / 3 + 600, "ticks until first star in a star field");
        helper.succeed();
    }

    private static int ticksUntilStar(StarStats stats, int rate, RandomSource random) {
        for (int tick = 1; tick < 50_000; tick++) {
            if (stats.tickUnderNightSky(CHARGE_COST, rate, random)) {
                return tick;
            }
        }
        return -1;
    }

    @GameTest(template = FLOOR)
    public static void infusingSpendsLevels(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack pieces = ModItems.STAR_PIECE.toStack(2);
        player.giveExperienceLevels(2);
        pieces.finishUsingItem(helper.getLevel(), player);
        helper.assertValueEqual(pieces.getCount(), 2, "pieces left with too few levels");
        player.giveExperienceLevels(2);
        pieces.finishUsingItem(helper.getLevel(), player);
        helper.assertValueEqual(pieces.getCount(), 1, "pieces left");
        helper.assertValueEqual(player.experienceLevel, 1, "levels left");
        helper.assertValueEqual(player.getInventory().countItem(ModItems.INFUSED_STAR_PIECE.get()), 1, "infused pieces");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void shardsMergeOnUse(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.EMERALD_SHARD.toStack(9));
        ItemStack held = player.getMainHandItem();
        held.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(held.getCount(), 1, "shards left");
        helper.assertValueEqual(player.getInventory().countItem(ModItems.EMERALD_PIECE.get()), 1, "pieces");
        ItemStack exact = ModItems.EMERALD_PIECE.toStack(8);
        player.setItemInHand(InteractionHand.MAIN_HAND, exact);
        ItemStack result = exact.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getObject();
        helper.assertTrue(result.is(Items.EMERALD), "8 pieces should become an emerald");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void heartHealsInsteadOfBeingCollected(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setHealth(10);
        ItemEntity heart = helper.spawnItem(ModItems.RECOVERY_HEART.get(), 4, 2, 4);
        heart.setNoPickUpDelay();
        heart.playerTouch(player);
        helper.assertValueEqual(player.getHealth(), 12.0F, "health");
        helper.assertTrue(heart.isRemoved(), "heart should be consumed");
        helper.assertValueEqual(player.getInventory().countItem(ModItems.RECOVERY_HEART.get()), 0, "hearts held");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void killsDropShardsUntilBankRunsOut(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        player.setPos(Vec3.atBottomCenterOf(pos));
        for (int i = 0; i < 12; i++) {
            Zombie zombie = helper.spawn(EntityType.ZOMBIE, 4, 2, 4);
            zombie.setBaby(false);
            zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 1000);
        }
        int drops = helper.getEntities(EntityType.ITEM).stream()
                .filter(item -> item.getItem().is(ModItems.EMERALD_SHARD)).mapToInt(item -> 1).sum();
        // Shards may merge into fewer entities, but 12 kills on one spot can never pay out more than the bank of 6.
        helper.assertTrue(drops >= 1 && drops <= 6, "shard drops: " + drops);
        helper.assertFalse(player.getData(ModAttachments.STAR_STATS).spendMobEmerald(), "bank should be empty");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void blocksDropLoot(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        for (Block block : List.of(ModBlocks.STARSTONE.get(), ModBlocks.INFUSED_STARSTONE.get())) {
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), pos, null);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), block + " drops " + drops);
        }
        int dust = 0;
        for (int i = 0; i < 400; i++) {
            List<ItemStack> drops =
                    Block.getDrops(ModBlocks.STARRY_SAND.get().defaultBlockState(), helper.getLevel(), pos, null);
            helper.assertTrue(drops.getFirst().is(Items.SAND), "starry sand should drop sand");
            dust += drops.size() - 1;
        }
        helper.assertTrue(dust > 140 && dust < 260, "stardust from 400 starry sand: " + dust);
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void recipesLoadAndConvert(GameTestHelper helper) {
        long recipes = helper.getLevel().getRecipeManager().getRecipeIds()
                .filter(id -> id.getNamespace().equals(LegendGear.MOD_ID)).count();
        helper.assertValueEqual(recipes, 71L, "recipes loaded");
        assertCrafts(helper, ModItems.EMERALD_SHARD.toStack(), 8, ModItems.EMERALD_PIECE.toStack());
        assertCrafts(helper, ModItems.EMERALD_PIECE.toStack(), 8, new ItemStack(Items.EMERALD));
        assertCrafts(helper, ModItems.STAR_PIECE.toStack(), 1, ModItems.STARDUST.toStack(3));
        assertCrafts(helper, ModItems.STAR_PIECE.toStack(), 9, ModItems.STARSTONE.toStack());
        assertCrafts(helper, ModItems.INFUSED_STAR_PIECE.toStack(), 9, ModItems.INFUSED_STARSTONE.toStack());
        helper.succeed();
    }

    private static void assertCrafts(GameTestHelper helper, ItemStack input, int count, ItemStack expected) {
        List<ItemStack> grid = java.util.stream.IntStream.range(0, 9)
                .mapToObj(i -> i < count ? input.copy() : ItemStack.EMPTY).toList();
        CraftingInput craftingInput = CraftingInput.of(3, 3, grid);
        ItemStack result = helper.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, craftingInput, helper.getLevel())
                .map(recipe -> recipe.value().assemble(craftingInput, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(ItemStack.matches(result, expected),
                count + "x " + BuiltInRegistries.ITEM.getKey(input.getItem()) + " crafted " + result);
    }

    private LegendGearTests() {}
}
