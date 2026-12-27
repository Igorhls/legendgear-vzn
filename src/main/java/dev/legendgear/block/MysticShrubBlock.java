package dev.legendgear.block;

import com.mojang.serialization.MapCodec;
import dev.legendgear.LegendGear;
import dev.legendgear.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.List;

/** Cut it for prizes; the stalk regrows, faster in the rain, and energized (with better prizes) in a thunderstorm. */
public class MysticShrubBlock extends Block implements Harvestable {
    public static final MapCodec<MysticShrubBlock> CODEC = simpleCodec(MysticShrubBlock::new);
    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);
    private static final ResourceKey<LootTable> JACKPOT =
            ResourceKey.create(Registries.LOOT_TABLE, LegendGear.id("gameplay/shrub_jackpot"));
    private static final VoxelShape GROWN_SHAPE = box(0, 0, 0, 16, 14, 16);
    private static final VoxelShape CUT_SHAPE = box(0, 0, 0, 16, 3, 16);
    private static final int JACKPOT_DROP_HEIGHT = 30;

    public MysticShrubBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STAGE, Stage.NORMAL));
    }

    @Override
    protected MapCodec<MysticShrubBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(STAGE) == Stage.CUT ? CUT_SHAPE : GROWN_SHAPE;
    }

    /** The plant needs soil and nothing above it. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(BlockTags.DIRT)
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            level.removeBlock(pos, false);
        } else if (state.getValue(STAGE) == Stage.CHARGED) {
            if (!level.isThundering()) {
                level.setBlockAndUpdate(pos, state.setValue(STAGE, Stage.NORMAL));
            }
        } else if (state.getValue(STAGE) == Stage.CUT && random.nextInt(level.isRaining() ? 4 : 20) == 0) {
            level.setBlockAndUpdate(pos, state.setValue(STAGE, stageFor(level)));
        }
    }

    public static Stage stageFor(Level level) {
        return level.isThundering() ? Stage.CHARGED : Stage.NORMAL;
    }

    /** A cut stalk is tougher than the plant, so sweeping through a patch does not uproot it by accident. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(STAGE) == Stage.CUT
                ? player.getDigSpeed(state, pos) / 30 : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest,
            FluidState fluid) {
        if (state.getValue(STAGE) == Stage.CUT || player.isCreative()) {
            return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        }
        return level.setBlock(pos, state.setValue(STAGE, Stage.CUT), UPDATE_ALL_IMMEDIATE);
    }

    @Override
    public void harvest(ServerLevel level, BlockPos pos, BlockState state, Entity cause) {
        if (state.getValue(STAGE) != Stage.CUT) {
            level.levelEvent(2001, pos, getId(state));
            dropResources(state, level, pos, null, cause, ItemStack.EMPTY);
            level.setBlockAndUpdate(pos, state.setValue(STAGE, Stage.CUT));
        }
    }

    /** Hitting an energized shrub sometimes calls down lightning, along with a prize... or an anvil. */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel serverLevel && state.getValue(STAGE) == Stage.CHARGED
                && level.isRainingAt(pos) && level.random.nextDouble() < Config.SHRUB_JACKPOT_CHANCE.get()) {
            strike(serverLevel, pos);
            LootTable table = serverLevel.getServer().reloadableRegistries().getLootTable(JACKPOT);
            List<ItemStack> prizes =
                    table.getRandomItems(new LootParams.Builder(serverLevel).create(LootContextParamSets.EMPTY));
            Vec3 above = Vec3.atCenterOf(pos).add(0, JACKPOT_DROP_HEIGHT, 0);
            for (ItemStack prize : prizes) {
                serverLevel.addFreshEntity(new ItemEntity(level, above.x, above.y, above.z, prize, 0, 0, 0));
            }
            if (prizes.isEmpty()) {
                BlockPos anvil = pos.above(JACKPOT_DROP_HEIGHT);
                if (level.isEmptyBlock(anvil)) {
                    FallingBlockEntity.fall(level, anvil, Blocks.ANVIL.defaultBlockState()).setHurtsEntities(2, 40);
                }
            }
        }
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level instanceof ServerLevel serverLevel && state.getValue(STAGE) == Stage.CHARGED
                && entity instanceof LivingEntity) {
            level.setBlockAndUpdate(pos, state.setValue(STAGE, Stage.NORMAL));
            if (level.isRainingAt(pos)) {
                strike(serverLevel, pos);
            }
        }
    }

    private static void strike(ServerLevel level, BlockPos pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(pos));
            level.addFreshEntity(bolt);
        }
    }

    public enum Stage implements StringRepresentable {
        NORMAL("normal"),
        CHARGED("charged"),
        CUT("cut");

        private final String name;

        Stage(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
