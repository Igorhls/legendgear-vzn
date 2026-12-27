package dev.legendgear.gametest;

import dev.legendgear.LegendGear;
import dev.legendgear.event.QuiverEvents;
import dev.legendgear.item.CountedContainerItem;
import dev.legendgear.item.QuiverContents;
import dev.legendgear.item.QuiverItem;
import dev.legendgear.registry.ModComponents;
import dev.legendgear.registry.ModItems;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LegendGear.MOD_ID)
@PrefixGameTestTemplate(false)
public final class QuiverTests {
    private static final String FLOOR = "gametest_floor";

    private static ItemStack poison(int count) {
        ItemStack stack = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.POISON);
        stack.setCount(count);
        return stack;
    }

    private static ItemStack quiver(ItemStack... arrows) {
        ItemStack quiver = ModItems.QUIVER.toStack();
        for (ItemStack stack : arrows) {
            ModItems.QUIVER.get().insert(quiver, stack);
        }
        return quiver;
    }

    private static Player archer(GameTestHelper helper, ItemStack quiver) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(4.5, 2, 4.5)));
        player.setXRot(-90);
        player.getInventory().setItem(5, quiver);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        return player;
    }

    /** Shoots once, and returns the arrow that flew. */
    private static AbstractArrow shoot(GameTestHelper helper, Player player) {
        player.getMainHandItem().releaseUsing(helper.getLevel(), player, 72000 - 25);
        List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class,
                player.getBoundingBox().inflate(4), arrow -> arrow.getOwner() == player);
        helper.assertValueEqual(arrows.size(), 1, "arrows in the air");
        arrows.getFirst().discard();
        // Looking for ammo again settles what the last shot used.
        player.getProjectile(player.getMainHandItem());
        return arrows.getFirst();
    }

    @GameTest(template = FLOOR)
    public static void bowShootsTheChosenArrow(GameTestHelper helper) {
        ItemStack quiver = quiver(new ItemStack(Items.ARROW, 10), poison(5), new ItemStack(Items.SPECTRAL_ARROW, 2));
        Player player = archer(helper, quiver);
        player.getInventory().setItem(6, new ItemStack(Items.ARROW, 7));
        helper.assertTrue(shoot(helper, player) instanceof Arrow, "the first kind is chosen at first");

        helper.assertTrue(QuiverItem.select(quiver, new ItemStack(Items.SPECTRAL_ARROW)), "choose spectral");
        helper.assertTrue(shoot(helper, player) instanceof SpectralArrow, "a spectral arrow");
        helper.assertTrue(QuiverItem.select(quiver, poison(1)), "choose poison");
        helper.assertTrue(shoot(helper, player).getPickupItemStackOrigin().has(DataComponents.POTION_CONTENTS),
                "a poison arrow");

        helper.assertValueEqual(QuiverItem.countOf(quiver, new ItemStack(Items.ARROW)), 9, "plain arrows left");
        helper.assertValueEqual(QuiverItem.countOf(quiver, poison(1)), 4, "poison arrows left");
        helper.assertValueEqual(QuiverItem.countOf(quiver, new ItemStack(Items.SPECTRAL_ARROW)), 1, "spectral left");
        helper.assertValueEqual(CountedContainerItem.count(quiver), 14, "total");
        helper.assertValueEqual(player.getInventory().getItem(6).getCount(), 7, "loose arrows are left alone");
        ItemStack absent = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.HARMING);
        helper.assertFalse(QuiverItem.select(quiver, absent),
                "a kind that is not there cannot be chosen");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void plainArrowsComeAfterTheLastSpecialOne(GameTestHelper helper) {
        ItemStack quiver = quiver(poison(5), new ItemStack(Items.SPECTRAL_ARROW, 1), new ItemStack(Items.ARROW, 3));
        Player player = archer(helper, quiver);
        QuiverItem.select(quiver, new ItemStack(Items.SPECTRAL_ARROW));
        shoot(helper, player);
        helper.assertTrue(QuiverItem.findArrow(quiver, arrow -> true).is(Items.ARROW), "plain arrows are next");
        helper.assertValueEqual(QuiverItem.contents(quiver).entries().size(), 2, "kinds left");
        // Taking away a kind stored earlier must not change the choice.
        QuiverItem.setContents(quiver, QuiverItem.contents(quiver).remove(poison(1), 5));
        helper.assertTrue(QuiverItem.findArrow(quiver, arrow -> true).is(Items.ARROW), "still plain arrows");
        player.setItemInHand(InteractionHand.OFF_HAND, poison(2));
        helper.assertTrue(player.getProjectile(player.getMainHandItem()) == player.getOffhandItem(),
                "arrows in the other hand come first");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void quiverHasLimits(GameTestHelper helper) {
        QuiverItem item = ModItems.QUIVER.get();
        ItemStack quiver = quiver();
        BuiltInRegistries.POTION.holders().filter(potion -> !potion.value().getEffects().isEmpty())
                .limit(QuiverContents.MAX_KINDS).forEach(potion ->
                        item.insert(quiver, PotionContents.createItemStack(Items.TIPPED_ARROW, potion)));
        helper.assertValueEqual(QuiverItem.contents(quiver).entries().size(), QuiverContents.MAX_KINDS, "kinds");
        ItemStack plain = new ItemStack(Items.ARROW, 10);
        helper.assertValueEqual(item.insert(quiver, plain), 0, "a ninth kind stored");
        helper.assertValueEqual(plain.getCount(), 10, "refused arrows");

        ItemStack nearlyFull = quiver(poison(1));
        for (int i = 0; i < 10; i++) {
            item.insert(nearlyFull, new ItemStack(Items.ARROW, 64));
        }
        helper.assertValueEqual(CountedContainerItem.count(nearlyFull), item.capacity(), "arrows in a full quiver");
        QuiverItem.select(nearlyFull, new ItemStack(Items.ARROW));
        helper.assertValueEqual(item.extract(nearlyFull).getCount(), 64, "arrows taken out");
        helper.assertValueEqual(item.insert(nearlyFull, new ItemStack(Items.STICK)), 0, "not an arrow");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void quiverSurvivesSavingAndUpdates(GameTestHelper helper) {
        ItemStack old = ModItems.QUIVER.toStack();
        CountedContainerItem.setCount(old, 42);
        helper.assertValueEqual(QuiverItem.countOf(old, new ItemStack(Items.ARROW)), 42, "arrows from an older version");
        ModItems.QUIVER.get().insert(old, poison(3));
        helper.assertValueEqual(QuiverItem.countOf(old, new ItemStack(Items.ARROW)), 42, "arrows after storing others");

        QuiverItem.select(old, poison(1));
        RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        ItemStack loaded = ItemStack.CODEC.parse(ops,
                ItemStack.CODEC.encodeStart(ops, old).getOrThrow()).getOrThrow();
        helper.assertTrue(ItemStack.matches(old, loaded), "a saved quiver should load unchanged");
        helper.assertValueEqual(loaded.get(ModComponents.QUIVER_CONTENTS).selected(), 1, "chosen kind");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void quiverPicksUpEveryKind(GameTestHelper helper) {
        ItemStack quiver = quiver();
        Player player = archer(helper, quiver);
        helper.assertTrue(QuiverEvents.findFilledQuiver(player).isEmpty(), "an empty quiver feeds nothing");
        for (ItemStack stack : new ItemStack[] {poison(6), new ItemStack(Items.SPECTRAL_ARROW, 4)}) {
            ItemEntity entity = helper.spawnItem(Items.ARROW, new Vec3(4.5, 2, 4.5));
            entity.setItem(stack);
            entity.setNoPickUpDelay();
            entity.playerTouch(player);
            helper.assertTrue(entity.isRemoved(), "picked up arrows should be gone");
        }
        helper.assertValueEqual(CountedContainerItem.count(quiver), 10, "arrows picked up");
        helper.assertValueEqual(QuiverItem.contents(quiver).entries().size(), 2, "kinds picked up");
        helper.succeed();
    }

    private QuiverTests() {}
}
