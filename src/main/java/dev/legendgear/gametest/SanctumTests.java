package dev.legendgear.gametest;

import dev.legendgear.LegendGear;
import dev.legendgear.block.HeldItemBlockEntity;
import dev.legendgear.entity.Bomb;
import dev.legendgear.registry.ModBlocks;
import dev.legendgear.registry.ModItems;
import dev.legendgear.world.SanctumPiece;
import dev.legendgear.world.SanctumStructure;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Builds whole sanctums away from the other tests and walks through them. */
@GameTestHolder(LegendGear.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SanctumTests {
    private static final String FLOOR = "gametest_floor";
    private static final int CLIMB = 17;

    /** What a finished dungeon holds, by loot table or by name. */
    private record Dungeon(ServerLevel level, SanctumStructure.Layout layout, Map<Object, BlockPos> sites,
            List<BlockPos> jars, List<BlockPos> breakables) {}

    @GameTest(template = FLOOR, batch = "sanctum")
    public static void everyLayoutCanBeCleared(GameTestHelper helper) {
        int index = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (boolean flipped : new boolean[] {false, true}) {
                String name = direction + (flipped ? " flipped" : "");
                Dungeon dungeon = build(helper, index++, direction, flipped);
                BlockPos entrance = SanctumStructure.Layout.toWorld(dungeon.layout.shaft(), direction, 0, -7)
                        .above(CLIMB);
                BlockPos ironLock = dungeon.sites.get("iron_lock");

                Set<BlockPos> open = walk(dungeon.level, entrance);
                expect(helper, open, dungeon.sites.get(SanctumPiece.ARENA_REWARD), true, name + ": arena");
                expect(helper, open, dungeon.sites.get(SanctumPiece.ARMORY), false, name + ": armory while locked");
                expect(helper, open, dungeon.sites.get(SanctumPiece.CHASM), false, name + ": far ledge on foot");

                unlock(dungeon, ironLock);
                Set<BlockPos> unlocked = walk(dungeon.level, entrance);
                expect(helper, unlocked, dungeon.sites.get(SanctumPiece.ARMORY), true, name + ": armory");
                expect(helper, unlocked, dungeon.sites.get(SanctumPiece.GUARDIAN_REWARD), true, name + ": guardian");
                expect(helper, unlocked, dungeon.sites.get("gold_lock"), true, name + ": gold lock");
                expect(helper, unlocked, dungeon.sites.get("diamond_lock"), true, name + ": diamond lock");
                expect(helper, unlocked, dungeon.sites.get(SanctumPiece.SECRET), false, name + ": secret in plain sight");
                expect(helper, unlocked, dungeon.sites.get(SanctumPiece.VAULT), false, name + ": treasure in its cage");

                bombFragileWall(dungeon);
                unlock(dungeon, dungeon.sites.get("gold_lock"));
                expect(helper, walk(dungeon.level, entrance), dungeon.sites.get(SanctumPiece.SECRET), true,
                        name + ": secret after bombing");
                expect(helper, walk(dungeon.level, entrance), dungeon.sites.get(SanctumPiece.VAULT), true,
                        name + ": treasure once unlocked");
                helper.assertTrue(dungeon.level.getBlockState(dungeon.sites.get("diamond_lock"))
                        .is(ModBlocks.DIAMOND_LOCK.get()), name + ": the diamond cage should stay shut");
            }
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "sanctum")
    public static void cagesCannotBeMined(GameTestHelper helper) {
        Dungeon dungeon = build(helper, 10, Direction.NORTH, false);
        for (Object treasure : List.of(SanctumPiece.VAULT, "pedestal")) {
            BlockPos inside = dungeon.sites.get(treasure);
            for (BlockPos cell : List.of(inside, inside.above())) {
                for (Direction side : Direction.values()) {
                    BlockPos wall = cell.relative(side);
                    if (!wall.equals(inside) && !wall.equals(inside.above())) {
                        BlockState state = dungeon.level.getBlockState(wall);
                        helper.assertTrue(state.getDestroySpeed(dungeon.level, wall) < 0, "can mine " + state);
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "sanctum")
    public static void spawnersHandOutKeys(GameTestHelper helper) {
        Dungeon dungeon = build(helper, 11, Direction.EAST, false);
        ServerLevel level = dungeon.level;
        checkSpawner(helper, dungeon, SanctumPiece.ARENA_REWARD, 5);
        CompoundTag guardian = checkSpawner(helper, dungeon, SanctumPiece.GUARDIAN_REWARD, 1);
        var entity = EntityType.loadEntityRecursive(guardian, level, loaded -> loaded);
        helper.assertTrue(entity instanceof net.minecraft.world.entity.Mob mob && mob.getMaxHealth() == 60
                && mob.getHealth() == 60 && mob.getMainHandItem().is(Items.GOLDEN_SWORD)
                && mob.getLootTable() == SanctumPiece.GUARDIAN, "guardian should load with its gear");
        for (int i = 0; i < 20; i++) {
            helper.assertTrue(has(roll(level, SanctumPiece.ARENA_REWARD, i), ModItems.IRON_KEY.toStack()), "iron key");
            helper.assertTrue(has(roll(level, SanctumPiece.GUARDIAN_REWARD, i), ModItems.GOLD_KEY.toStack()), "gold key");
            helper.assertTrue(has(roll(level, SanctumPiece.CHASM, i), ModItems.DIAMOND_KEY.toStack()), "diamond key");
            List<ItemStack> armory = roll(level, SanctumPiece.ARMORY, i);
            helper.assertTrue(has(armory, ModItems.HOOKSHOT.toStack()) && has(armory, ModItems.BOMB.toStack()),
                    "armory should always hold the tools for the other rooms");
            helper.assertFalse(roll(level, SanctumPiece.VAULT, i).isEmpty(), "vault");
            helper.assertFalse(roll(level, SanctumPiece.SECRET, i).isEmpty(), "secret");
            helper.assertFalse(roll(level, SanctumPiece.JAR, i).isEmpty(), "jar");
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "sanctum")
    public static void dungeonJarKeepsItsPrizeSecret(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 2, 4);
        helper.setBlock(pos, ModBlocks.CLAY_JAR.get());
        HeldItemBlockEntity jar = helper.getBlockEntity(pos);
        var registries = helper.getLevel().registryAccess();
        var emptyJar = jar.getUpdateTag(registries);
        jar.setLootTable(SanctumPiece.JAR, 7);
        helper.assertTrue(jar.getUpdateTag(registries).equals(emptyJar), "clients should not learn about the prize");
        HeldItemBlockEntity copy = new HeldItemBlockEntity(jar.getBlockPos(), jar.getBlockState());
        copy.loadWithComponents(jar.saveWithoutMetadata(registries), registries);
        copy.setLevel(helper.getLevel());
        ItemStack prize = copy.getItem();
        helper.assertFalse(prize.isEmpty(), "the prize should survive saving");
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        helper.assertItemEntityPresent(prize.getItem());
        helper.succeed();
    }

    @GameTest(template = FLOOR, batch = "sanctum")
    public static void piecesSurviveSaving(GameTestHelper helper) {
        var context = StructurePieceSerializationContext.fromLevel(helper.getLevel());
        for (StructurePiece piece : layout(helper, 12, Direction.WEST, true).pieces()) {
            CompoundTag saved = piece.createTag(context);
            helper.assertValueEqual(new SanctumPiece(saved).createTag(context), saved, "saved piece");
        }
        helper.succeed();
    }

    private static CompoundTag checkSpawner(GameTestHelper helper, Dungeon dungeon, ResourceKey<LootTable> reward,
            int mobs) {
        var spawner = (TrialSpawnerBlockEntity) dungeon.level.getBlockEntity(dungeon.sites.get(reward));
        var config = spawner.getTrialSpawner().getNormalConfig();
        helper.assertValueEqual(config.calculateTargetTotalMobs(0), mobs, "mobs of " + reward.location());
        var foes = config.spawnPotentialsDefinition().unwrap();
        helper.assertValueEqual(foes.size(), 1, "kinds of foe");
        return foes.getFirst().data().getEntityToSpawn();
    }

    private static SanctumStructure.Layout layout(GameTestHelper helper, int index, Direction direction,
            boolean flipped) {
        BlockPos shaft = helper.absolutePos(BlockPos.ZERO).offset(2000 + index * 112, 0, 2000).atY(100);
        return new SanctumStructure.Layout(shaft, CLIMB, direction, flipped, index * 977L);
    }

    private static Dungeon build(GameTestHelper helper, int index, Direction direction, boolean flipped) {
        ServerLevel level = helper.getLevel();
        SanctumStructure.Layout layout = layout(helper, index, direction, flipped);
        List<StructurePiece> pieces = layout.pieces();
        for (StructurePiece piece : pieces) {
            // The way the game does it: one chunk at a time.
            BoundingBox box = piece.getBoundingBox();
            for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
                for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
                    ChunkPos chunk = new ChunkPos(x, z);
                    piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                            RandomSource.create(chunk.toLong()), new BoundingBox(chunk.getMinBlockX(),
                                    level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(),
                                    level.getMaxBuildHeight(), chunk.getMaxBlockZ()), chunk, layout.shaft());
                }
            }
        }
        Map<Object, BlockPos> sites = new HashMap<>();
        List<BlockPos> jars = new ArrayList<>();
        List<BlockPos> breakables = new ArrayList<>();
        for (StructurePiece piece : pieces) {
            BoundingBox box = piece.getBoundingBox();
            for (BlockPos cursor : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(),
                    box.maxZ())) {
                BlockPos pos = cursor.immutable();
                BlockState state = level.getBlockState(pos);
                if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) {
                    sites.put(chest.getLootTable(), pos);
                } else if (level.getBlockEntity(pos) instanceof TrialSpawnerBlockEntity spawner) {
                    sites.put(spawner.getTrialSpawner().getNormalConfig().lootTablesToEject().unwrap().getFirst()
                            .data(), pos);
                } else if (state.is(ModBlocks.CLAY_JAR.get())) {
                    jars.add(pos);
                } else if (state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE)) {
                    breakables.add(pos);
                } else if (state.is(ModBlocks.IRON_LOCK.get())) {
                    sites.put("iron_lock", pos);
                } else if (state.is(ModBlocks.GOLD_LOCK.get())) {
                    sites.put("gold_lock", pos);
                } else if (state.is(ModBlocks.DIAMOND_LOCK.get())) {
                    sites.put("diamond_lock", pos);
                } else if (state.is(ModBlocks.SWORD_PEDESTAL.get())) {
                    sites.put("pedestal", pos);
                }
            }
        }
        helper.assertValueEqual(sites.size(), 10, "landmarks " + sites.keySet());
        helper.assertValueEqual(jars.size(), 17, "jars");
        helper.assertValueEqual(breakables.size(), 9, "fragile wall");
        return new Dungeon(level, layout, sites, jars, breakables);
    }

    /** Sets a bomb off on the floor, right against the middle of the wall, on the armory's side. */
    private static void bombFragileWall(Dungeon dungeon) {
        BlockPos middle = dungeon.breakables.stream().reduce(BlockPos.ZERO, BlockPos::offset);
        int count = dungeon.breakables.size();
        BlockPos foot = new BlockPos(middle.getX() / count, middle.getY() / count - 1, middle.getZ() / count);
        BlockPos chest = dungeon.sites.get(SanctumPiece.ARMORY);
        Direction inside = Direction.getNearest(chest.getX() - foot.getX(), 0, chest.getZ() - foot.getZ());
        Bomb.explode(dungeon.level, Vec3.atCenterOf(foot.relative(inside)), null, null);
    }

    /** Same outcome as turning the key, without waiting for each block to vanish. */
    private static void unlock(Dungeon dungeon, BlockPos lock) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(lock));
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            if (pos.equals(lock) || dungeon.level.getBlockState(pos).is(ModBlocks.CHAINED_BLOCK.get())) {
                dungeon.level.removeBlock(pos, false);
                for (Direction side : Direction.values()) {
                    BlockPos next = pos.relative(side);
                    if (dungeon.level.getBlockState(next).is(ModBlocks.CHAINED_BLOCK.get())) {
                        queue.add(next);
                    }
                }
            }
        }
    }

    private static void expect(GameTestHelper helper, Set<BlockPos> walked, BlockPos site, boolean reachable,
            String what) {
        boolean beside = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int down = 0; down <= 1; down++) {
                beside |= walked.contains(site.relative(side).below(down));
            }
        }
        helper.assertTrue(beside == reachable, what + (reachable ? " should be reachable" : " should be out of reach"));
    }

    /** Every spot reachable by walking, jumping one block and dropping up to three. */
    private static Set<BlockPos> walk(ServerLevel level, BlockPos start) {
        Set<BlockPos> seen = new HashSet<>(Set.of(start));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(seen);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int rise = 1; rise >= -3; rise--) {
                    BlockPos next = pos.relative(side).above(rise);
                    if (!next.closerThan(start, 80) || !canStand(level, next)
                            || rise > 0 && !isFree(level, pos.above(2))
                            || rise < 0 && !isFree(level, pos.relative(side).above())) {
                        continue;
                    }
                    if (seen.add(next)) {
                        queue.add(next);
                    }
                    break;
                }
            }
        }
        return seen;
    }

    private static boolean canStand(ServerLevel level, BlockPos pos) {
        return isFree(level, pos) && isFree(level, pos.above()) && (isLowSlab(level, pos)
                || !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()
                && !isLowSlab(level, pos.below()));
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        return isLowSlab(level, pos) || level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static boolean isLowSlab(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.hasProperty(SlabBlock.TYPE) && state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM;
    }

    private static List<ItemStack> roll(ServerLevel level, ResourceKey<LootTable> table, long seed) {
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(
                new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                        .create(LootContextParamSets.CHEST), seed + 1);
    }

    private static boolean has(List<ItemStack> items, ItemStack wanted) {
        return items.stream().anyMatch(stack -> stack.is(wanted.getItem()));
    }

    private SanctumTests() {}
}
