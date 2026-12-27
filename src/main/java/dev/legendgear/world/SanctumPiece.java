package dev.legendgear.world;

import dev.legendgear.LegendGear;
import dev.legendgear.block.HeldItemBlockEntity;
import dev.legendgear.block.SkybeamBlock;
import dev.legendgear.block.SwordPedestalBlock;
import dev.legendgear.item.Element;
import dev.legendgear.registry.ModBlocks;
import dev.legendgear.registry.ModComponents;
import dev.legendgear.registry.ModStructures;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** One room of the sanctum. Each room brings its own walls, so caves never leak in. */
public class SanctumPiece extends StructurePiece {
    public static final ResourceKey<LootTable> JAR = loot("jar");
    public static final ResourceKey<LootTable> ARMORY = loot("armory");
    public static final ResourceKey<LootTable> CHASM = loot("chasm");
    public static final ResourceKey<LootTable> SECRET = loot("secret");
    public static final ResourceKey<LootTable> VAULT = loot("vault");
    public static final ResourceKey<LootTable> ARENA_REWARD = loot("arena_reward");
    public static final ResourceKey<LootTable> GUARDIAN_REWARD = loot("guardian_reward");
    public static final ResourceKey<LootTable> GUARDIAN = loot("guardian");

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState PILLAR = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState CARVED = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
    private static final int GUARDIAN_HEALTH = 60;
    /** Cells around the stairwell's pillar, from the hall's door onwards. */
    private static final int[][] SPIRAL = {{2, 3}, {3, 3}, {3, 2}, {3, 1}, {2, 1}, {1, 1}, {1, 2}, {1, 3}};
    /** Floor of the chasm room, whose box also holds the pit below. */
    private static final int LEDGE = 4;

    public enum Room {
        RUIN(9, 9), SHAFT(5, 5), HALL(11, 11), ARENA(13, 13), CHASM(17, 9), ARMORY(9, 9), SECRET(7, 7), VAULT(17, 17);

        final int width;
        final int depth;

        Room(int width, int depth) {
            this.width = width;
            this.depth = depth;
        }
    }

    private final Room room;
    private final boolean flipped;
    /** Shared by the whole dungeon. Rooms are built chunk by chunk, so big choices must not use the chunk's random. */
    private final long seed;

    public SanctumPiece(Room room, BoundingBox box, Direction direction, boolean flipped, long seed) {
        super(ModStructures.SANCTUM_PIECE.get(), 0, box);
        this.room = room;
        this.flipped = flipped;
        this.seed = seed;
        setOrientation(direction);
    }

    public SanctumPiece(CompoundTag tag) {
        super(ModStructures.SANCTUM_PIECE.get(), tag);
        room = Room.valueOf(tag.getString("room").toUpperCase(Locale.ROOT));
        flipped = tag.getBoolean("flipped");
        seed = tag.getLong("seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("room", room.name().toLowerCase(Locale.ROOT));
        tag.putBoolean("flipped", flipped);
        tag.putLong("seed", seed);
    }

    public Room room() {
        return room;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pos) {
        Builder builder = new Builder(level, random, chunkBox);
        switch (room) {
            case RUIN -> ruin(builder);
            case SHAFT -> shaft(builder);
            case HALL -> hall(builder);
            case ARENA -> arena(builder);
            case CHASM -> chasm(builder);
            case ARMORY -> armory(builder);
            case SECRET -> secret(builder);
            case VAULT -> vault(builder);
        }
    }

    private void ruin(Builder b) {
        int floor = 3;
        for (int x = 0; x < room.width; x++) {
            for (int z = 0; z < room.depth; z++) {
                b.foundation(x, z);
                b.weathered(x, floor, z);
                b.fill(x, floor + 1, z, x, b.top(), z, AIR);
            }
        }
        for (int x = 0; x <= 8; x += 8) {
            for (int z = 0; z <= 8; z += 8) {
                int height = 3 + Math.floorMod(seed >> (x / 4 + z / 8), 2);
                b.fill(x, floor + 1, z, x, floor + height, z, PILLAR);
                b.set(x, floor + height + 1, z, CARVED);
                if (z == 0) {
                    b.set(x, floor + height + 2, z, ModBlocks.STARBEAM_TORCH.get().defaultBlockState());
                }
            }
            for (int z = 2; z <= 6; z += 2) {
                b.set(x, floor + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }
        // The beam can be seen from afar.
        b.set(4, floor - 1, 8, Blocks.REDSTONE_BLOCK.defaultBlockState());
        b.set(4, floor, 8, ModBlocks.SKYBEAM.get().defaultBlockState().setValue(SkybeamBlock.POWERED, true));
    }

    private void shaft(Builder b) {
        int ground = b.top() - 2;
        for (int y = 0; y <= ground; y++) {
            for (int x = 0; x < room.width; x++) {
                for (int z = 0; z < room.depth; z++) {
                    boolean inside = x > 0 && x < 4 && z > 0 && z < 4;
                    if (!inside) {
                        b.weathered(x, y, z);
                    } else if (y == 0) {
                        b.set(x, y, z, TILES);
                    } else if (x == 2 && z == 2) {
                        b.set(x, y, z, y % 4 == 3 && y < ground ? Blocks.SEA_LANTERN.defaultBlockState() : PILLAR);
                    } else {
                        b.set(x, y, z, AIR);
                    }
                }
            }
        }
        b.fill(1, ground + 1, 1, 3, ground + 2, 3, AIR);
        BlockState slab = Blocks.STONE_BRICK_SLAB.defaultBlockState();
        for (int step = 1; step <= ground * 2; step++) {
            int[] cell = SPIRAL[step % SPIRAL.length];
            boolean half = step % 2 == 1;
            b.set(cell[0], half ? (step + 1) / 2 : step / 2, cell[1],
                    slab.setValue(SlabBlock.TYPE, half ? SlabType.BOTTOM : SlabType.TOP));
        }
        b.fill(2, 1, 4, 2, 3, 4, AIR);
    }

    private void hall(Builder b) {
        b.shell(0);
        b.fill(5, 1, 0, 5, 3, 0, AIR);
        b.doorway(0, 1, 5, false);
        b.doorway(10, 1, 5, false);
        b.chains(4, 1, 10, 6, 3, 10, ModBlocks.IRON_LOCK.get().defaultBlockState(), 5, 2, 10);
        for (int x = 2; x <= 8; x += 6) {
            for (int z = 2; z <= 8; z += 6) {
                b.pillar(x, 0, z);
            }
        }
        b.jar(1, 1, 1);
        b.jar(9, 1, 1);
        b.jar(1, 1, 9);
        b.jar(9, 1, 9);
        b.lantern(5, 5);
        b.set(5, 0, 5, CARVED);
    }

    private void arena(Builder b) {
        b.shell(0);
        b.doorway(12, 1, 6, false);
        for (int x = 3; x <= 9; x += 6) {
            for (int z = 3; z <= 9; z += 6) {
                b.pillar(x, 0, z);
                b.lantern(x == 3 ? 2 : 10, z == 3 ? 2 : 10);
            }
        }
        b.jar(1, 1, 1);
        b.jar(1, 1, 11);
        b.jar(2, 1, 11);
        b.jar(11, 1, 1);
        EntityType<?>[] foes = {EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.HUSK};
        CompoundTag foe = new CompoundTag();
        foe.putString("id", EntityType.getKey(foes[Math.floorMod(seed, foes.length)]).toString());
        b.spawner(6, 1, 6, new TrialSpawnerConfig(4, 5, 3, 2, 1, 40, single(new SpawnData(foe,
                Optional.empty(), Optional.empty())), single(ARENA_REWARD),
                TrialSpawnerConfig.DEFAULT.itemsToDropWhenOminous()), 9);
    }

    private void chasm(Builder b) {
        b.shell(LEDGE);
        b.fill(4, 1, 1, 12, LEDGE, 7, AIR);
        b.fill(1, 1, 1, 3, LEDGE - 1, 7, BRICKS);
        b.fill(13, 1, 1, 15, LEDGE - 1, 7, BRICKS);
        b.fill(4, 1, 1, 12, 2, 7, Blocks.WATER.defaultBlockState());
        for (int y = 1; y <= LEDGE; y++) {
            b.set(4, y, 4, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST)
                    .setValue(LadderBlock.WATERLOGGED, y <= 2));
        }
        b.doorway(0, LEDGE + 1, 4, false);
        // Something for the hookshot to bite.
        b.fill(16, LEDGE + 2, 3, 16, LEDGE + 4, 5, Blocks.OAK_PLANKS.defaultBlockState());
        b.set(16, LEDGE + 3, 4, Blocks.TARGET.defaultBlockState());
        b.chest(14, LEDGE + 1, 1, Direction.NORTH, CHASM);
        b.jar(14, LEDGE + 1, 7);
        b.lantern(2, 4);
        b.lantern(14, 4);
    }

    private void armory(Builder b) {
        b.shell(0);
        b.doorway(4, 1, 0, true);
        b.doorway(4, 1, 8, true);
        // Rough stone among the bricks gives the hidden room away.
        b.fill(0, 1, 3, 0, 3, 5, Blocks.COBBLESTONE.defaultBlockState());
        b.set(0, 2, 5, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        b.set(0, 1, 3, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        b.chest(7, 1, 4, Direction.WEST, ARMORY);
        b.jar(7, 1, 1);
        b.jar(7, 1, 7);
        b.lantern(4, 4);
    }

    private void secret(Builder b) {
        b.shell(0);
        b.doorway(6, 1, 3, false);
        b.chest(1, 1, 3, Direction.EAST, SECRET);
        b.jar(1, 1, 1);
        b.jar(1, 1, 5);
        for (int z = 1; z <= 5; z += 2) {
            b.set(0, 3, z, ModBlocks.AZURITE_ORE.get().defaultBlockState());
        }
        b.lantern(3, 3);
    }

    private void vault(Builder b) {
        b.shell(0);
        b.doorway(8, 1, 0, true);
        for (int x = 3; x <= 13; x += 10) {
            for (int z = 4; z <= 9; z += 5) {
                b.pillar(x, 0, z);
                b.lantern(x == 3 ? 5 : 11, z);
            }
        }
        b.jar(1, 1, 1);
        b.jar(15, 1, 1);
        b.jar(1, 1, 15);
        b.jar(15, 1, 15);
        b.spawner(8, 1, 6, new TrialSpawnerConfig(3, 1, 1, 0.5F, 0.5F, 40, single(new SpawnData(guardian(),
                Optional.empty(), Optional.empty())), single(GUARDIAN_REWARD),
                TrialSpawnerConfig.DEFAULT.itemsToDropWhenOminous()), 9);

        b.cage(5, 13, ModBlocks.GOLD_LOCK.get().defaultBlockState());
        b.chest(5, 1, 13, Direction.SOUTH, VAULT);
        b.cage(11, 13, ModBlocks.DIAMOND_LOCK.get().defaultBlockState());
        b.pedestal(11, 1, 13);
    }

    private static CompoundTag guardian() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:wither_skeleton");
        tag.putString("CustomName", "{\"translate\":\"entity.legendgear.sanctum_guardian\"}");
        tag.putBoolean("CustomNameVisible", true);
        tag.putFloat("Health", GUARDIAN_HEALTH);
        tag.putString("DeathLootTable", GUARDIAN.location().toString());
        ListTag attributes = new ListTag();
        attributes.add(attribute("generic.max_health", GUARDIAN_HEALTH));
        attributes.add(attribute("generic.knockback_resistance", 0.6));
        attributes.add(attribute("generic.movement_speed", 0.23));
        attributes.add(attribute("generic.follow_range", 24));
        attributes.add(attribute("generic.scale", 1.15));
        tag.put("attributes", attributes);
        ListTag hands = new ListTag();
        hands.add(item("golden_sword"));
        hands.add(new CompoundTag());
        tag.put("HandItems", hands);
        ListTag armor = new ListTag();
        armor.add(new CompoundTag());
        armor.add(new CompoundTag());
        armor.add(item("golden_chestplate"));
        armor.add(item("golden_helmet"));
        tag.put("ArmorItems", armor);
        return tag;
    }

    private static CompoundTag attribute(String name, double base) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:" + name);
        tag.putDouble("base", base);
        return tag;
    }

    private static CompoundTag item(String name) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:" + name);
        tag.putInt("count", 1);
        return tag;
    }

    private static <T> SimpleWeightedRandomList<T> single(T value) {
        return SimpleWeightedRandomList.single(value);
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, LegendGear.id("sanctum/" + name));
    }

    /** Places blocks in the room's own coordinates, skipping what lies outside the chunk being generated. */
    private final class Builder {
        private final WorldGenLevel level;
        private final RandomSource random;
        private final BoundingBox chunkBox;

        Builder(WorldGenLevel level, RandomSource random, BoundingBox chunkBox) {
            this.level = level;
            this.random = random;
            this.chunkBox = chunkBox;
        }

        int top() {
            return boundingBox.getYSpan() - 1;
        }

        BlockPos worldPos(int x, int y, int z) {
            return getWorldPos(flipped ? room.width - 1 - x : x, y, z);
        }

        void set(int x, int y, int z, BlockState state) {
            placeBlock(level, flipped ? state.mirror(Mirror.FRONT_BACK) : state,
                    flipped ? room.width - 1 - x : x, y, z, chunkBox);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
            for (int y = y1; y <= y2; y++) {
                for (int x = x1; x <= x2; x++) {
                    for (int z = z1; z <= z2; z++) {
                        set(x, y, z, state);
                    }
                }
            }
        }

        void weathered(int x, int y, int z) {
            int roll = random.nextInt(10);
            set(x, y, z, roll < 6 ? BRICKS : roll < 9 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                    : Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
        }

        void foundation(int x, int z) {
            fill(x, 0, z, x, 2, z, BRICKS);
            fillColumnDown(level, BRICKS, flipped ? room.width - 1 - x : x, -1, z, chunkBox);
        }

        void shell(int floor) {
            for (int y = 0; y <= top(); y++) {
                for (int x = 0; x < room.width; x++) {
                    for (int z = 0; z < room.depth; z++) {
                        boolean wall = x == 0 || x == room.width - 1 || z == 0 || z == room.depth - 1;
                        if (wall || y == 0 || y == top()) {
                            weathered(x, y, z);
                        } else {
                            set(x, y, z, AIR);
                        }
                        if (y == floor && !wall) {
                            set(x, y, z, TILES);
                        }
                    }
                }
            }
        }

        /** Three blocks wide and tall, in a wall that runs along x or along z. */
        void doorway(int x, int y, int z, boolean alongX) {
            int side = alongX ? 1 : 0;
            fill(x - side, y, z - 1 + side, x + side, y + 2, z + 1 - side, AIR);
        }

        void pillar(int x, int floor, int z) {
            fill(x, floor + 1, z, x, top() - 1, z, PILLAR);
            set(x, floor + 1, z, CARVED);
            set(x, top() - 1, z, CARVED);
        }

        void lantern(int x, int z) {
            set(x, top() - 1, z, Blocks.CHAIN.defaultBlockState());
            set(x, top() - 2, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }

        void chains(int x1, int y1, int z1, int x2, int y2, int z2, BlockState lock, int lockX, int lockY, int lockZ) {
            fill(x1, y1, z1, x2, y2, z2, ModBlocks.CHAINED_BLOCK.get().defaultBlockState());
            set(lockX, lockY, lockZ, lock);
        }

        /** Unbreakable on all sides, so only the key gets the treasure out. */
        void cage(int x, int z, BlockState lock) {
            chains(x - 1, 1, z - 1, x + 1, 3, z + 1, lock, x, 2, z - 1);
            fill(x, 1, z, x, 2, z, AIR);
            set(x, 0, z, Blocks.BEDROCK.defaultBlockState());
        }

        void chest(int x, int y, int z, Direction facing, ResourceKey<LootTable> table) {
            BlockPos pos = worldPos(x, y, z);
            if (chunkBox.isInside(pos)) {
                set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
                RandomizableContainer.setBlockEntityLootTable(level, random, pos, table);
            }
        }

        void jar(int x, int y, int z) {
            BlockPos pos = worldPos(x, y, z);
            if (chunkBox.isInside(pos)) {
                set(x, y, z, ModBlocks.CLAY_JAR.get().defaultBlockState());
                if (level.getBlockEntity(pos) instanceof HeldItemBlockEntity jar) {
                    jar.setLootTable(JAR, random.nextLong());
                }
            }
        }

        void pedestal(int x, int y, int z) {
            BlockPos pos = worldPos(x, y, z);
            if (!chunkBox.isInside(pos)) {
                return;
            }
            set(x, y, z, ModBlocks.SWORD_PEDESTAL.get().defaultBlockState()
                    .setValue(SwordPedestalBlock.AXIS, Direction.Axis.X).setValue(SwordPedestalBlock.POWERED, true));
            if (level.getBlockEntity(pos) instanceof HeldItemBlockEntity pedestal) {
                pedestal.setItem(legendarySword());
            }
        }

        private ItemStack legendarySword() {
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.set(DataComponents.ITEM_NAME,
                    Component.translatable("item.legendgear.sanctum_blade").withStyle(ChatFormatting.AQUA));
            Element[] elements = Element.values();
            sword.set(ModComponents.AUGMENT, elements[Math.floorMod(seed >> 8, elements.length)]);
            var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            sword.enchant(enchantments.getOrThrow(Enchantments.SHARPNESS), 4);
            sword.enchant(enchantments.getOrThrow(Enchantments.UNBREAKING), 3);
            return sword;
        }

        void spawner(int x, int y, int z, TrialSpawnerConfig config, int range) {
            BlockPos pos = worldPos(x, y, z);
            if (!chunkBox.isInside(pos)) {
                return;
            }
            set(x, y, z, Blocks.TRIAL_SPAWNER.defaultBlockState());
            if (level.getBlockEntity(pos) instanceof TrialSpawnerBlockEntity spawner) {
                CompoundTag tag = new CompoundTag();
                tag.put("normal_config",
                        TrialSpawnerConfig.CODEC.encodeStart(NbtOps.INSTANCE, config).getOrThrow());
                tag.putInt("required_player_range", range);
                spawner.loadWithComponents(tag, level.registryAccess());
            }
        }
    }
}
