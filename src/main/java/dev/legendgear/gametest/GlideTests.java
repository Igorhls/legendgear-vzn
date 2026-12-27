package dev.legendgear.gametest;

import dev.legendgear.LegendGear;
import dev.legendgear.player.Gliding;
import dev.legendgear.player.Stamina;
import dev.legendgear.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LegendGear.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GlideTests {
    private static final String FLOOR = "gametest_floor";

    @GameTest(template = FLOOR)
    public static void glidingNeedsWingsAirAndStamina(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setOnGround(false);
        helper.assertFalse(Gliding.canGlide(player), "nobody glides without wings");
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.ICARUS_WINGS.toStack());
        helper.assertTrue(Gliding.canGlide(player), "wings on the chest");
        player.setOnGround(true);
        helper.assertFalse(Gliding.canGlide(player), "nobody glides on the ground");
        player.setOnGround(false);
        while (!Stamina.of(player).isExhausted()) {
            Stamina.of(player).drain(1, Stamina.max(player));
        }
        helper.assertFalse(Gliding.canGlide(player), "nobody glides out of breath");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        helper.succeed();
    }

    // High above the test, where nothing else gets in the way.
    @GameTest(template = FLOOR)
    public static void hotAirRisesFromFires(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos fire = helper.absolutePos(new BlockPos(4, 0, 4)).atY(150);
        level.setBlockAndUpdate(fire.below(), Blocks.STONE.defaultBlockState());
        helper.assertFalse(Gliding.isInUpdraft(level, fire.above(3)), "no fire yet");
        level.setBlockAndUpdate(fire, Blocks.CAMPFIRE.defaultBlockState());
        helper.assertTrue(Gliding.isInUpdraft(level, fire.above(3)), "close above a campfire");
        helper.assertTrue(Gliding.isInUpdraft(level, fire.above(Gliding.LIFT_HEIGHT)), "as high as it goes");
        helper.assertFalse(Gliding.isInUpdraft(level, fire.above(Gliding.LIFT_HEIGHT + 1)), "too high");
        helper.assertFalse(Gliding.isInUpdraft(level, fire.above(3).north()), "beside the campfire");
        level.setBlockAndUpdate(fire.above(), Blocks.STONE.defaultBlockState());
        helper.assertFalse(Gliding.isInUpdraft(level, fire.above(3)), "covered with stone");
        level.setBlockAndUpdate(fire.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.assertFalse(Gliding.isInUpdraft(level, fire.above(3)), "an unlit campfire");
        level.setBlockAndUpdate(fire, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(fire.below(), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    /** Servers that forbid flight kick players who stay in the air too long. */
    @GameTest(template = FLOOR)
    public static void serversDoNotKickWingedPlayers(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getAbilities().flying = false;
        player.setOnGround(false);
        player.connection.aboveGroundTickCount = 50;
        EventHooks.firePlayerTickPre(player);
        helper.assertValueEqual(player.connection.aboveGroundTickCount, 50, "time in the air without wings");
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.ICARUS_WINGS.toStack());
        EventHooks.firePlayerTickPre(player);
        helper.assertValueEqual(player.connection.aboveGroundTickCount, 0, "time in the air with wings");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        helper.succeed();
    }

    private GlideTests() {}
}
