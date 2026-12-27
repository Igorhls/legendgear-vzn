package dev.legendgear.gametest;

import dev.legendgear.LegendGear;
import dev.legendgear.block.BombFlowerBlock;
import dev.legendgear.block.HeldItemBlockEntity;
import dev.legendgear.block.MysticShrubBlock;
import dev.legendgear.block.SwordPedestalBlock;
import dev.legendgear.entity.Bomb;
import dev.legendgear.entity.Boomerang;
import dev.legendgear.entity.ElementalEffect;
import dev.legendgear.entity.GrindStar;
import dev.legendgear.entity.SpellBurst;
import dev.legendgear.entity.ThrownOrb;
import dev.legendgear.event.TitanBandEvents;
import dev.legendgear.item.CountedContainerItem;
import dev.legendgear.item.Element;
import dev.legendgear.item.MedallionItem;
import dev.legendgear.player.SpiritFavor;
import dev.legendgear.registry.ModBlocks;
import dev.legendgear.registry.ModComponents;
import dev.legendgear.registry.ModDataMaps;
import dev.legendgear.registry.ModEffects;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModItems;
import dev.legendgear.spell.SpellType;
import dev.legendgear.world.ShrubPatchFeature;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** One test per mechanic brought over from LegendGear 1 and 2. */
@GameTestHolder(LegendGear.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GearTests {
    private static final String FLOOR = "gametest_floor";
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = FLOOR)
    public static void bombBreaksOnlyFragileBlocks(GameTestHelper helper) {
        helper.setBlock(5, 2, 4, Blocks.COBBLESTONE);
        helper.setBlock(3, 2, 4, Blocks.BRICKS);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 6));
        spawnBomb(helper, 10);
        helper.runAfterDelay(20, () -> {
            helper.assertBlockPresent(Blocks.AIR, 5, 2, 4);
            helper.assertBlockPresent(Blocks.BRICKS, 3, 2, 4);
            helper.assertBlockPresent(Blocks.STONE, 4, 1, 4);
            helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "zombie should be hurt");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void waterPutsBombOut(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.WATER);
        Bomb bomb = spawnBomb(helper, 60);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(bomb.isRemoved(), "bomb should fizzle");
            helper.assertItemEntityPresent(ModItems.BOMB.get());
            helper.succeed();
        });
    }

    private static Bomb spawnBomb(GameTestHelper helper, int fuse) {
        Vec3 pos = helper.absoluteVec(new Vec3(4.5, 2, 4.5));
        Bomb bomb = new Bomb(helper.getLevel(), pos.x, pos.y, pos.z, fuse);
        helper.getLevel().addFreshEntity(bomb);
        return bomb;
    }

    @GameTest(template = FLOOR)
    public static void bombRidesArrowUntilItStops(GameTestHelper helper) {
        Vec3 from = helper.absoluteVec(new Vec3(4.5, 6, 4.5));
        Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.setDeltaMovement(0, -0.2, 0);
        helper.getLevel().addFreshEntity(arrow);
        Bomb bomb = new Bomb(helper.getLevel(), from.x, from.y, from.z, Bomb.LONG_FUSE);
        bomb.attachTo(arrow);
        helper.getLevel().addFreshEntity(bomb);
        helper.runAfterDelay(3, () -> helper.assertTrue(bomb.getVehicle() == arrow, "bomb should ride the arrow"));
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(bomb.isRemoved(), "bomb should explode when the arrow lands");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void boomerangCutsFetchesAndReturns(GameTestHelper helper) {
        Player player = playerAt(helper, new Vec3(4.5, 2, 1.5));
        player.getInventory().selected = 3;
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.MAGIC_BOOMERANG.toStack());
        helper.setBlock(4, 1, 5, Blocks.GRASS_BLOCK);
        helper.setBlock(4, 2, 5, Blocks.POPPY);
        helper.spawnItem(Items.DIAMOND, new Vec3(4.5, 2, 6.5));
        player.setXRot(5);
        player.setYRot(0);
        // The boomerang flies at eye height, so aim it at the flower.
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                helper.absoluteVec(new Vec3(4.5, 2.4, 6)));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(player.getInventory().getItem(3).is(ModItems.MAGIC_BOOMERANG),
                    "boomerang should return to its slot");
            helper.assertBlockPresent(Blocks.AIR, 4, 2, 5);
            List<ItemEntity> diamonds = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    player.getBoundingBox().inflate(1.5), item -> item.getItem().is(Items.DIAMOND));
            helper.assertTrue(!diamonds.isEmpty(), "boomerang should bring the diamond");
            helper.succeed();
        });
    }

    private static Player playerAt(GameTestHelper helper, Vec3 pos) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 absolute = helper.absoluteVec(pos);
        player.moveTo(absolute.x, absolute.y, absolute.z);
        return player;
    }

    @GameTest(template = FLOOR)
    public static void quiverFeedsBowAndFillsUp(GameTestHelper helper) {
        Player player = playerAt(helper, new Vec3(4.5, 2, 4.5));
        ItemStack quiver = ModItems.QUIVER.toStack();
        CountedContainerItem.setCount(quiver, 10);
        player.getInventory().setItem(5, quiver);
        ItemStack bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        player.setXRot(-90);
        bow.releaseUsing(helper.getLevel(), player, 72000 - 25);
        player.getProjectile(bow);
        helper.assertValueEqual(CountedContainerItem.count(quiver), 9, "arrows left in the quiver");

        ItemEntity arrows = helper.spawnItem(Items.ARROW, new Vec3(4.5, 2, 4.5));
        arrows.setItem(new ItemStack(Items.ARROW, 5));
        arrows.setNoPickUpDelay();
        arrows.playerTouch(player);
        helper.assertValueEqual(CountedContainerItem.count(quiver), 14, "arrows after picking up five");
        helper.assertTrue(arrows.isRemoved(), "picked up arrows should be gone");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void shrubLeavesStalkAndGivesPrizes(GameTestHelper helper) {
        helper.setBlock(4, 1, 4, Blocks.GRASS_BLOCK);
        BlockState charged = ModBlocks.MYSTIC_SHRUB.get().defaultBlockState()
                .setValue(MysticShrubBlock.STAGE, MysticShrubBlock.Stage.CHARGED);
        helper.setBlock(CENTER, charged);
        BlockPos pos = helper.absolutePos(CENTER);
        for (int i = 0; i < 50; i++) {
            List<ItemStack> drops = Block.getDrops(charged, helper.getLevel(), pos, null);
            helper.assertValueEqual(drops.size(), 1, "prizes from an energized shrub");
        }
        ((MysticShrubBlock) charged.getBlock()).harvest(helper.getLevel(), pos, charged, null);
        helper.assertBlockProperty(CENTER, MysticShrubBlock.STAGE, MysticShrubBlock.Stage.CUT);
        helper.assertTrue(Block.getDrops(helper.getBlockState(CENTER), helper.getLevel(), pos, null).isEmpty(),
                "a cut stalk drops nothing");
        useOn(helper, ModItems.MAGIC_POWDER.toStack(), CENTER);
        helper.assertBlockProperty(CENTER, MysticShrubBlock.STAGE, MysticShrubBlock.Stage.NORMAL);
        helper.succeed();
    }

    private static void useOn(GameTestHelper helper, ItemStack stack, BlockPos pos) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos absolute = helper.absolutePos(pos);
        stack.useOn(new net.minecraft.world.item.context.UseOnContext(helper.getLevel(), player,
                InteractionHand.MAIN_HAND, stack, new net.minecraft.world.phys.BlockHitResult(
                        Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
    }

    // Shrubs need open sky, which the usual arena covers with barriers.
    @GameTest(template = FLOOR, skyAccess = true)
    public static void shrubRingTakesRootOnSoilOnly(GameTestHelper helper) {
        BlockState shrub = ModBlocks.MYSTIC_SHRUB.get().defaultBlockState();
        BlockPos center = helper.absolutePos(CENTER);
        helper.assertValueEqual(ShrubPatchFeature.plantRing(helper.getLevel(), center, shrub), 0, "shrubs on stone");
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
            }
        }
        helper.assertValueEqual(ShrubPatchFeature.plantRing(helper.getLevel(), center, shrub), 12, "shrubs on grass");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void bombFlowerNeedsLavaAndDropsLitBomb(GameTestHelper helper) {
        helper.setBlock(5, 1, 4, Blocks.LAVA);
        helper.setBlock(CENTER, ModBlocks.BOMB_FLOWER.get());
        BlockState flower = helper.getBlockState(CENTER);
        helper.assertTrue(flower.canSurvive(helper.getLevel(), helper.absolutePos(CENTER)), "grows next to lava");
        helper.assertFalse(flower.canSurvive(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 4))),
                "does not grow away from lava");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        flower.onDestroyedByPlayer(helper.getLevel(), helper.absolutePos(CENTER), player, true,
                net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState());
        helper.assertBlockProperty(CENTER, BombFlowerBlock.RIPE, false);
        helper.assertEntityPresent(ModEntities.BOMB.get());
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void caltropsHurtOnceAndHobble(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.CALTROPS.get());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, CENTER);
        helper.runAfterDelay(5, () -> {
            helper.assertBlockPresent(Blocks.AIR, CENTER);
            helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "caltrops should hurt");
            helper.assertTrue(zombie.hasEffect(ModEffects.HOBBLED), "caltrops should hobble");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void keyOpensWholeStructure(GameTestHelper helper) {
        helper.setBlock(2, 2, 4, ModBlocks.IRON_LOCK.get());
        for (int x = 3; x < 7; x++) {
            helper.setBlock(x, 2, 4, ModBlocks.CHAINED_BLOCK.get());
        }
        helper.setBlock(2, 2, 6, ModBlocks.CHAINED_BLOCK.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.GOLD_KEY.toStack());
        helper.useBlock(new BlockPos(2, 2, 4), player);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "wrong keys should stay");
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.IRON_KEY.toStack());
        helper.useBlock(new BlockPos(2, 2, 4), player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the key should be used up");
        helper.runAfterDelay(80, () -> {
            for (int x = 2; x < 7; x++) {
                helper.assertBlockPresent(Blocks.AIR, x, 2, 4);
            }
            helper.assertBlockPresent(ModBlocks.CHAINED_BLOCK.get(), 2, 2, 6);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void jarSwallowsOneStackAndGivesItBack(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.CLAY_JAR.get());
        helper.spawnItem(Items.DIAMOND, new Vec3(4.5, 3.2, 4.5));
        helper.runAfterDelay(20, () -> {
            HeldItemBlockEntity jar = helper.getBlockEntity(CENTER);
            helper.assertTrue(jar.getItem().is(Items.DIAMOND), "jar should hold the diamond");
            helper.assertItemEntityNotPresent(Items.DIAMOND, CENTER, 3);
            helper.destroyBlock(CENTER);
            helper.assertItemEntityPresent(Items.DIAMOND);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void pedestalPowersBlockBelow(GameTestHelper helper) {
        BlockPos pedestal = CENTER.above();
        helper.setBlock(CENTER, Blocks.REDSTONE_LAMP);
        helper.setBlock(pedestal, ModBlocks.SWORD_PEDESTAL.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        helper.useBlock(pedestal, player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "sword should be on the pedestal");
        helper.assertBlockProperty(pedestal, SwordPedestalBlock.POWERED, true);
        helper.assertBlockProperty(CENTER, net.minecraft.world.level.block.RedstoneLampBlock.LIT, true);
        helper.useBlock(pedestal, player);
        helper.assertTrue(player.getMainHandItem().is(Items.IRON_SWORD), "sword should come back");
        helper.runAfterDelay(10, () -> {
            helper.assertBlockProperty(CENTER, net.minecraft.world.level.block.RedstoneLampBlock.LIT, false);
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void clientsSeeTheSwordLeaveThePedestal(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.SWORD_PEDESTAL.get());
        HeldItemBlockEntity pedestal = helper.getBlockEntity(CENTER);
        HeldItemBlockEntity client = new HeldItemBlockEntity(pedestal.getBlockPos(), pedestal.getBlockState());
        var registries = helper.getLevel().registryAccess();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        helper.useBlock(CENTER, player);
        client.onDataPacket(null, pedestal.getUpdatePacket(), registries);
        helper.assertTrue(client.getItem().is(Items.IRON_SWORD), "clients should see the sword");
        helper.useBlock(CENTER, player);
        client.onDataPacket(null, pedestal.getUpdatePacket(), registries);
        helper.assertTrue(client.getItem().isEmpty(), "clients should see an empty pedestal");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void everyEffectHasAnIcon(GameTestHelper helper) {
        for (var effect : ModEffects.EFFECTS.getEntries()) {
            String icon = "/assets/legendgear/textures/mob_effect/" + effect.getId().getPath() + ".png";
            helper.assertTrue(ModEffects.class.getResource(icon) != null, "missing " + icon);
        }
        helper.succeed();
    }

    /** Without its animation file, a strip of frames is squashed into a single picture. */
    @GameTest(template = FLOOR)
    public static void frameStripsAreAnimated(GameTestHelper helper) throws java.io.IOException {
        var mod = net.neoforged.fml.ModList.get().getModFileById("legendgear").getFile();
        int strips = 0;
        for (String folder : List.of("assets/legendgear/textures/block", "assets/legendgear/textures/item",
                "resourcepacks/legacy/assets/legendgear/textures/block",
                "resourcepacks/legacy/assets/legendgear/textures/item")) {
            try (var files = java.nio.file.Files.list(mod.findResource(folder.split("/")))) {
                for (var file : files.filter(path -> path.toString().endsWith(".png")).toList()) {
                    try (var in = java.nio.file.Files.newInputStream(file)) {
                        var image = javax.imageio.ImageIO.read(in);
                        if (image.getHeight() != image.getWidth()) {
                            strips++;
                            helper.assertTrue(java.nio.file.Files.exists(
                                    file.resolveSibling(file.getFileName() + ".mcmeta")), "not animated: " + file);
                        }
                    }
                }
            }
        }
        helper.assertTrue(strips > 0, "should find the animated textures");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void sugarCubeDissolvesInWater(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.SUGAR_CUBE.get());
        helper.setBlock(CENTER.east(), Blocks.WATER);
        helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.SUGAR));
    }

    @GameTest(template = FLOOR)
    public static void medallionChargesFromItsElement(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack earth = ModItems.EARTH_MEDALLION.toStack();
        earth.setDamageValue(4);
        ItemStack fire = ModItems.FIRE_MEDALLION.toStack();
        fire.setDamageValue(50);
        player.getInventory().setItem(2, earth);
        player.getInventory().setItem(3, fire);
        player.hurt(helper.getLevel().damageSources().fall(), 4);
        helper.assertTrue(MedallionItem.isCharged(earth), "earth medallion should be charged");
        helper.assertValueEqual(fire.getDamageValue(), 50, "fire medallion damage after a fall");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void medallionAugmentsSwordOnlyWhenCharged(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(7);
        ItemStack medallion = ModItems.WIND_MEDALLION.toStack();
        ItemStack result = craft(helper, sword, medallion);
        helper.assertTrue(result.get(ModComponents.AUGMENT) == Element.WIND, "sword should be augmented: " + result);
        helper.assertValueEqual(result.getDamageValue(), 7, "damage kept");
        medallion.setDamageValue(1);
        helper.assertTrue(craft(helper, sword, medallion).isEmpty(), "uncharged medallions should not work");
        helper.succeed();
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... stacks) {
        CraftingInput input = CraftingInput.of(stacks.length, 1, List.of(stacks));
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    @GameTest(template = FLOOR)
    public static void quakeSparesItsOwner(GameTestHelper helper) {
        Zombie owner = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 3.5));
        Zombie target = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 5.5));
        helper.runAfterDelay(5, () -> ElementalEffect.quake(helper.getLevel(), owner,
                helper.absoluteVec(new Vec3(4.5, 2, 4.5)), 3, 7, true));
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(target.getHealth() < target.getMaxHealth(), "target should be hurt");
            helper.assertTrue(owner.getHealth() == owner.getMaxHealth(), "owner should be safe");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void geoAmuletTurnsFallIntoQuake(GameTestHelper helper) {
        Player player = playerAt(helper, new Vec3(4.5, 2, 4.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.GEO_AMULET.toStack());
        player.startUsingItem(InteractionHand.MAIN_HAND);
        player.causeFallDamage(10, 1, helper.getLevel().damageSources().fall());
        helper.assertTrue(player.getHealth() == player.getMaxHealth(), "fall should not hurt");
        helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "amulet wear");
        helper.assertEntityPresent(ModEntities.ELEMENTAL_EFFECT.get());
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void titanBandLiftsAndThrows(GameTestHelper helper) {
        ServerPlayer player = joinPlayer(helper);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(5.5, 2, 4.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.TITAN_BAND.toStack());
        helper.assertTrue(TitanBandEvents.lift(player, pig, player.getMainHandItem()), "pig should be lifted");
        helper.assertTrue(pig.getVehicle() == player, "pig should ride the player");
        player.tickCount += 10;
        player.setXRot(0);
        TitanBandEvents.toss(player);
        boolean flying = !pig.isPassenger() && pig.getDeltaMovement().horizontalDistance() > 0.5;
        leave(player);
        helper.assertTrue(flying, "pig should be thrown");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void phoenixFeatherSavesFromDeath(GameTestHelper helper) {
        ServerPlayer player = joinPlayer(helper);
        player.getInventory().add(ModItems.PHOENIX_FEATHER.toStack());
        // Players cannot be hurt in the first three seconds after joining.
        helper.runAfterDelay(70, () -> {
            player.hurt(helper.getLevel().damageSources().magic(), 1000);
            boolean alive = player.isAlive();
            int feathers = player.getInventory().countItem(ModItems.PHOENIX_FEATHER.get());
            leave(player);
            helper.assertTrue(alive, "player should survive");
            helper.assertValueEqual(feathers, 0, "feathers left");
            helper.succeed();
        });
    }

    /** Like the vanilla helper, but with a connection that accepts packets from other mods, such as Curios. */
    private static ServerPlayer joinPlayer(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommonListenerCookie cookie =
                CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
        ServerPlayer player = new ServerPlayer(
                server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(4.5, 2, 4.5)));
        return player;
    }

    private static void leave(ServerPlayer player) {
        player.getServer().getPlayerList().remove(player);
    }

    @GameTest(template = FLOOR)
    public static void starglassSwordShattersOnCritical(GameTestHelper helper) {
        ServerPlayer player = joinPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.STARGLASS_SWORD.toStack());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(5.5, 2, 4.5));
        helper.runAfterDelay(2, () -> {
            for (int i = 0; i < 30; i++) {
                player.doTick();
            }
            player.setOnGround(false);
            player.fallDistance = 1;
            player.attack(zombie);
            boolean broken = player.getMainHandItem().isEmpty();
            leave(player);
            helper.assertTrue(broken, "sword should shatter");
            helper.assertTrue(zombie.getHealth() <= 2, "critical should be devastating: " + zombie.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void spellsHurtThroughArmorAndFreezeWater(GameTestHelper helper) {
        helper.setBlock(4, 1, 4, Blocks.WATER);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(5.5, 2, 4.5));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        SpellBurst.cast(helper.getLevel(), SpellType.ICE, null, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), 2, 4, false);
        helper.runAfterDelay(5, () -> {
            helper.assertBlockPresent(Blocks.ICE, 4, 1, 4);
            helper.assertTrue(Math.abs(zombie.getHealth() - 14) < 0.01, "ice damage: " + zombie.getHealth());
            helper.assertTrue(zombie.hasEffect(ModEffects.HOBBLED), "ice should root");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void staffCastsWhenFullyCharged(GameTestHelper helper) {
        Player player = playerAt(helper, new Vec3(4.5, 2, 1.5));
        ItemStack staff = ModItems.TWINKLE_STAFF.toStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        staff.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                (attribute, modifier) -> player.getAttribute(attribute).addTransientModifier(modifier));
        staff.releaseUsing(helper.getLevel(), player, 72000 - 10);
        helper.assertEntityNotPresent(ModEntities.SPELL_BURST.get());
        staff.releaseUsing(helper.getLevel(), player, 72000 - 26);
        helper.assertEntityPresent(ModEntities.SPELL_BURST.get());
        helper.assertValueEqual(staff.getDamageValue(), 1, "staff wear");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void waterOrbSplashes(GameTestHelper helper) {
        Vec3 pos = helper.absoluteVec(new Vec3(4.5, 4, 4.5));
        ThrownOrb orb = new ThrownOrb(helper.getLevel(), pos.x, pos.y, pos.z, ModItems.WATER_ORB.toStack());
        orb.setDeltaMovement(0, -0.5, 0);
        helper.getLevel().addFreshEntity(orb);
        helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.WATER, CENTER));
    }

    @GameTest(template = FLOOR)
    public static void grindStarFollowsTorches(GameTestHelper helper) {
        for (int z : new int[] {1, 4, 7}) {
            helper.setBlock(4, 2, z, ModBlocks.STARBEAM_TORCH.get());
        }
        ServerPlayer player = joinPlayer(helper);
        Vec3 start = helper.absoluteVec(new Vec3(4.5, 2.5, 1.5));
        player.moveTo(start.x, start.y, start.z, 0, 0);
        player.setShiftKeyDown(true);
        player.fallDistance = 1;
        GrindStar.tryBoard(helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 1)), player);
        boolean riding = player.getVehicle() instanceof GrindStar;
        GrindStar star = riding ? (GrindStar) player.getVehicle() : null;
        helper.runAfterDelay(13, () -> {
            if (star == null || !star.to().equals(helper.absolutePos(new BlockPos(4, 2, 7)))) {
                leave(player);
                helper.fail("star should be heading for the last torch, riding=" + riding);
            }
        });
        helper.runAfterDelay(40, () -> {
            boolean left = !player.isPassenger();
            leave(player);
            helper.assertTrue(left && star.isRemoved(), "the ride should end at the last torch");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void magicPowderMapIsReversible(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.PUMPKIN);
        useOn(helper, ModItems.MAGIC_POWDER.toStack(), CENTER);
        helper.assertBlockPresent(Blocks.MELON, CENTER);
        BlockState wool = Blocks.WHITE_WOOL.defaultBlockState();
        for (int i = 0; i < 16; i++) {
            wool = wool.getBlockHolder().getData(ModDataMaps.MAGIC_POWDER).defaultBlockState();
        }
        helper.assertTrue(wool.is(Blocks.WHITE_WOOL), "wool colors should cycle");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void repeatedOfferingsGoStale(GameTestHelper helper) {
        SpiritFavor first = new SpiritFavor().offered(50, 10_000);
        helper.assertValueEqual(first.favor(), 50, "first offering");
        SpiritFavor second = first.offered(50, 10_000);
        helper.assertValueEqual(second.favor(), 56, "same offering right away");
        helper.assertValueEqual(second.offered(50, 20_000).favor(), 106, "same offering after a rest");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void hookshotLatchesOntoWood(GameTestHelper helper) {
        ServerPlayer player = joinPlayer(helper);
        Vec3 start = helper.absoluteVec(new Vec3(4.5, 2, 1.5));
        player.moveTo(start.x, start.y, start.z, 0, 0);
        helper.setBlock(4, 3, 7, Blocks.OAK_PLANKS);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.HOOKSHOT.toStack());
        player.startUsingItem(InteractionHand.MAIN_HAND);
        var hook = new dev.legendgear.entity.HookshotHook(player);
        helper.getLevel().addFreshEntity(hook);
        helper.runAfterDelay(8, () -> {
            boolean latched = hook.isLatched();
            player.stopUsingItem();
            helper.runAfterDelay(3, () -> {
                leave(player);
                helper.assertTrue(latched, "hook should grab the planks");
                helper.assertTrue(hook.isRemoved(), "hook should vanish once released");
                helper.succeed();
            });
        });
    }

    private GearTests() {}
}
