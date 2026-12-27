package dev.legendgear.gametest;

import dev.legendgear.LegendGear;
import dev.legendgear.item.IcarusWingsItem;
import dev.legendgear.player.Stamina;
import dev.legendgear.player.Vessels;
import dev.legendgear.registry.ModItems;
import dev.legendgear.world.SanctumPiece;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LegendGear.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VesselTests {
    private static final String FLOOR = "gametest_floor";

    private static void use(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    }

    @GameTest(template = FLOOR)
    public static void vesselsRaiseTheMaximumUpToALimit(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setHealth(3);
        use(helper, player, ModItems.HEART_CONTAINER.toStack());
        helper.assertValueEqual(player.getMaxHealth(), 22F, "health after one container");
        helper.assertValueEqual(player.getHealth(), 22F, "a container also heals");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the container should be used up");

        ItemStack many = ModItems.HEART_CONTAINER.toStack(12);
        for (int i = 0; i < 12; i++) {
            use(helper, player, many);
        }
        helper.assertValueEqual(player.getMaxHealth(), 40F, "health at the limit");
        helper.assertValueEqual(many.getCount(), 3, "containers beyond the limit are kept");

        ItemStack vessels = ModItems.STAMINA_VESSEL.toStack(12);
        for (int i = 0; i < 12; i++) {
            use(helper, player, vessels);
        }
        helper.assertValueEqual(Stamina.max(player), 300F, "stamina at the limit");
        helper.assertValueEqual(vessels.getCount(), 2, "vessels beyond the limit are kept");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void extraHealthSurvivesSaving(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int i = 0; i < 4; i++) {
            Vessels.add(player, Vessels.Kind.HEART);
        }
        Vessels.add(player, Vessels.Kind.STAMINA);
        player.setHealth(27);
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        Player loaded = helper.makeMockPlayer(GameType.SURVIVAL);
        loaded.load(saved);
        Vessels.apply(loaded);
        helper.assertValueEqual(loaded.getHealth(), 27F, "health after loading");
        helper.assertValueEqual(loaded.getMaxHealth(), 28F, "most health after loading");
        helper.assertValueEqual(Stamina.max(loaded), 120F, "stamina after loading");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void staminaRunsOutAndReturns(GameTestHelper helper) {
        Stamina stamina = new Stamina();
        float max = Stamina.WHEEL;
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(stamina.spend(IcarusWingsItem.FLAP_COST, max), "flap " + i);
        }
        helper.assertFalse(stamina.spend(IcarusWingsItem.FLAP_COST, max), "a fourth flap");
        for (int i = 0; i < 200; i++) {
            stamina.rest(false, max);
        }
        helper.assertValueEqual(stamina.left(max), 4F, "nothing returns in midair");
        for (int i = 0; i < 60; i++) {
            stamina.rest(true, max);
        }
        helper.assertTrue(stamina.isFull(), "three seconds on the ground are enough");

        int ticks = 0;
        while (!stamina.isExhausted()) {
            stamina.drain(0.5F, max);
            ticks++;
        }
        helper.assertValueEqual(ticks, 200, "ticks of sprinting");
        for (int i = 0; i < 25; i++) {
            stamina.rest(true, max);
        }
        helper.assertTrue(stamina.isExhausted() && !stamina.spend(1, max), "still out of breath");
        for (int i = 0; i < 25; i++) {
            stamina.rest(true, max);
        }
        helper.assertFalse(stamina.isExhausted(), "recovered");
        helper.assertTrue(new Stamina().spend(290, 300), "vessels allow greater efforts");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void guardianAlwaysLeavesALight(GameTestHelper helper) {
        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(SanctumPiece.GUARDIAN_REWARD);
        for (int i = 0; i < 20; i++) {
            List<Item> items = table.getRandomItems(new LootParams.Builder(helper.getLevel())
                    .create(LootContextParamSets.EMPTY), i).stream().map(ItemStack::getItem).toList();
            helper.assertTrue(items.size() == 2 && items.contains(ModItems.GOLD_KEY.get())
                    && items.contains(ModItems.SANCTUM_LIGHT.get()), "guardian reward was " + items);
        }
        helper.succeed();
    }

    private VesselTests() {}
}
