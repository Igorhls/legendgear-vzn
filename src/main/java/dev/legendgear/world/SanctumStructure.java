package dev.legendgear.world;

import com.mojang.serialization.MapCodec;
import dev.legendgear.registry.ModStructures;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** An underground dungeon of locks and keys, below a small ruin that lights up the sky. */
public class SanctumStructure extends Structure {
    public static final MapCodec<SanctumStructure> CODEC = simpleCodec(SanctumStructure::new);
    /** Solid ground kept above the rooms, counted from their floor. The tallest room takes ten blocks. */
    private static final int MIN_DEPTH = 14;
    private static final int MAX_DEPTH = 40;
    private static final int BOTTOM_MARGIN = 12;
    private static final int MAX_RUIN_SLOPE = 3;
    private static final int[] SAMPLE_X = {-18, -6, 6, 22};
    private static final int[] SAMPLE_Z = {-7, 8, 22, 36};

    public SanctumStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        WorldgenRandom random = context.random();
        BlockPos middle = context.chunkPos().getMiddleBlockPosition(0);
        Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        boolean flipped = random.nextBoolean();
        long seed = random.nextLong();

        int surface = height(context, middle, Heightmap.Types.WORLD_SURFACE_WG);
        if (surface != height(context, middle, Heightmap.Types.OCEAN_FLOOR_WG)) {
            return Optional.empty();
        }
        for (int x = -4; x <= 4; x += 8) {
            for (int z = -7; z <= 1; z += 8) {
                int corner = height(context, Layout.toWorld(middle, direction, x, z), Heightmap.Types.WORLD_SURFACE_WG);
                if (Math.abs(corner - surface) > MAX_RUIN_SLOPE) {
                    return Optional.empty();
                }
            }
        }
        int lowest = surface;
        for (int x : SAMPLE_X) {
            for (int z : SAMPLE_Z) {
                BlockPos sample = Layout.toWorld(middle, direction, flipped ? -x : x, z);
                lowest = Math.min(lowest, height(context, sample, Heightmap.Types.OCEAN_FLOOR_WG));
            }
        }
        int floor = lowest - MIN_DEPTH;
        if (surface - floor > MAX_DEPTH || floor < context.heightAccessor().getMinBuildHeight() + BOTTOM_MARGIN) {
            return Optional.empty();
        }
        Layout layout = new Layout(middle.atY(floor), surface - floor, direction, flipped, seed);
        return Optional.of(new GenerationStub(middle.atY(surface),
                builder -> layout.pieces().forEach(builder::addPiece)));
    }

    private static int height(GenerationContext context, BlockPos pos, Heightmap.Types type) {
        return context.chunkGenerator().getFirstFreeHeight(pos.getX(), pos.getZ(), type, context.heightAccessor(),
                context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.SANCTUM.get();
    }

    /**
     * Where every room goes. Plans are drawn with x to the right and z ahead of someone walking in.
     *
     * @param shaft    middle of the stairwell, at the height of the dungeon floor
     * @param climb    blocks from the dungeon floor to the first free block at the surface
     * @param flipped  swaps left and right
     */
    public record Layout(BlockPos shaft, int climb, Direction direction, boolean flipped, long seed) {
        /** The plans put the origin at the hall's doorstep, three blocks past the middle of the stairwell. */
        private static final int SHAFT_Z = -3;

        public List<StructurePiece> pieces() {
            return List.of(
                    // The stairwell comes later because it cuts through the ruin.
                    piece(SanctumPiece.Room.RUIN, -4, climb - 4, -7, 11),
                    piece(SanctumPiece.Room.SHAFT, -2, 0, -5, climb + 2),
                    piece(SanctumPiece.Room.HALL, -5, 0, 0, 8),
                    piece(SanctumPiece.Room.ARENA, -18, 0, -1, 8),
                    piece(SanctumPiece.Room.CHASM, 6, -4, 1, 12),
                    piece(SanctumPiece.Room.ARMORY, -4, 0, 11, 8),
                    piece(SanctumPiece.Room.SECRET, -11, 0, 12, 6),
                    piece(SanctumPiece.Room.VAULT, -8, 0, 20, 10));
        }

        private StructurePiece piece(SanctumPiece.Room room, int x, int y, int z, int height) {
            int left = flipped ? -(x + room.width - 1) : x;
            BlockPos near = toWorld(shaft, direction, left, z).above(y);
            BlockPos far = toWorld(shaft, direction, left + room.width - 1, z + room.depth - 1).above(y + height - 1);
            return new SanctumPiece(room, BoundingBox.fromCorners(near, far), direction, flipped, seed);
        }

        /** Matches how structure pieces turn their own coordinates, which mirrors some directions. */
        public static BlockPos toWorld(BlockPos shaft, Direction direction, int x, int z) {
            int ahead = z - SHAFT_Z;
            return switch (direction) {
                case SOUTH -> shaft.offset(x, 0, ahead);
                case WEST -> shaft.offset(-ahead, 0, x);
                case EAST -> shaft.offset(ahead, 0, x);
                default -> shaft.offset(x, 0, -ahead);
            };
        }
    }
}
