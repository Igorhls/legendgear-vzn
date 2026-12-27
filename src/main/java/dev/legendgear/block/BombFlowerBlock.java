package dev.legendgear.block;

import com.mojang.serialization.MapCodec;
import dev.legendgear.entity.Bomb;
import dev.legendgear.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;

/** Grows beside lava and drops a lit bomb when disturbed. Shears collect the plant safely. */
public class BombFlowerBlock extends Block implements Harvestable {
    public static final MapCodec<BombFlowerBlock> CODEC = simpleCodec(BombFlowerBlock::new);
    public static final BooleanProperty RIPE = BooleanProperty.create("ripe");
    private static final VoxelShape RIPE_SHAPE = box(0, 0, 0, 16, 14, 16);
    private static final VoxelShape BARE_SHAPE = box(0, 0, 0, 16, 3, 16);
    private static final int FUSE_VARIATION = 5;

    public BombFlowerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(RIPE, true));
    }

    @Override
    protected MapCodec<BombFlowerBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RIPE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(RIPE) ? RIPE_SHAPE : BARE_SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!level.getBlockState(pos.below()).is(ModTags.BOMB_FLOWER_GROUND) || !level.isEmptyBlock(pos.above())) {
            return false;
        }
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (level.isEmptyBlock(near) && level.getFluidState(near.below()).is(FluidTags.LAVA)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (!canSurvive(state, level, pos)) {
            level.scheduleTick(pos, this, 1);
        }
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            level.removeBlock(pos, false);
            if (state.getValue(RIPE)) {
                dropBomb(level, pos, Bomb.LONG_FUSE, null);
            }
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tick(state, level, pos, random);
        if (!state.getValue(RIPE) && random.nextInt(5) == 0 && level.getBlockState(pos).is(this)) {
            level.setBlockAndUpdate(pos, state.setValue(RIPE, true));
        }
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(RIPE)
                ? super.getDestroyProgress(state, player, level, pos) : player.getDigSpeed(state, pos) / 30;
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest,
            FluidState fluid) {
        if (!state.getValue(RIPE) || player.isCreative()
                || player.getMainHandItem().canPerformAction(ItemAbilities.SHEARS_HARVEST)) {
            return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        }
        if (level instanceof ServerLevel serverLevel) {
            dropBomb(serverLevel, pos, Bomb.LONG_FUSE, player);
        }
        return level.setBlock(pos, state.setValue(RIPE, false), UPDATE_ALL_IMMEDIATE);
    }

    /** Explosions set off a chain reaction along a patch of flowers. */
    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (level instanceof ServerLevel serverLevel && state.getValue(RIPE)) {
            harvest(serverLevel, pos, state, explosion.getIndirectSourceEntity());
        }
    }

    @Override
    public void harvest(ServerLevel level, BlockPos pos, BlockState state, Entity cause) {
        if (state.getValue(RIPE)) {
            level.setBlockAndUpdate(pos, state.setValue(RIPE, false));
            dropBomb(level, pos, Bomb.SHORT_FUSE, cause);
        }
    }

    private static void dropBomb(ServerLevel level, BlockPos pos, int fuse, Entity cause) {
        int lit = fuse == Bomb.LONG_FUSE ? fuse - level.random.nextInt(FUSE_VARIATION) : fuse;
        Bomb bomb = new Bomb(level, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, lit);
        bomb.setOwner(cause instanceof LivingEntity ? cause : null);
        bomb.setDeltaMovement(0, 0.1, 0);
        level.addFreshEntity(bomb);
    }
}
