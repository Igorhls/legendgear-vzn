package dev.legendgear.block;

import com.mojang.serialization.MapCodec;
import dev.legendgear.registry.ModSounds;
import dev.legendgear.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Displays a sword, and powers the block below while it holds one. */
public class SwordPedestalBlock extends BaseEntityBlock {
    public static final MapCodec<SwordPedestalBlock> CODEC = simpleCodec(SwordPedestalBlock::new);
    /** Direction the wide side of the stone runs along. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape ALONG_Z = box(4, 0, 0, 12, 8, 16);
    private static final VoxelShape ALONG_X = box(0, 0, 4, 16, 8, 12);
    private static final VoxelShape SWORD_ALONG_Z = box(7, 8, 4, 9, 24, 12);
    private static final VoxelShape SWORD_ALONG_X = box(4, 8, 7, 12, 24, 9);

    public SwordPedestalBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<SwordPedestalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // The wide side faces the player.
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
                ? state.cycle(AXIS) : state;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeldItemBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
        VoxelShape base = alongX ? ALONG_X : ALONG_Z;
        return state.getValue(POWERED) ? Shapes.or(base, alongX ? SWORD_ALONG_X : SWORD_ALONG_Z) : base;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(POWERED) || !stack.is(ModTags.PEDESTAL_SWORDS)
                || !(level.getBlockEntity(pos) instanceof HeldItemBlockEntity pedestal)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            pedestal.setItem(stack.split(1));
            setPowered(state, level, pos, true);
            level.playSound(null, pos, ModSounds.SWORD_PLACE.get(), SoundSource.BLOCKS, 1, 1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!state.getValue(POWERED) || !player.getMainHandItem().isEmpty()
                || !(level.getBlockEntity(pos) instanceof HeldItemBlockEntity pedestal)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.setItemInHand(InteractionHand.MAIN_HAND, pedestal.getItem());
            pedestal.setItem(ItemStack.EMPTY);
            setPowered(state, level, pos, false);
            level.playSound(null, pos, ModSounds.SWORD_TAKE.get(), SoundSource.BLOCKS, 1, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void setPowered(BlockState state, Level level, BlockPos pos, boolean powered) {
        level.setBlockAndUpdate(pos, state.setValue(POWERED, powered));
        level.updateNeighborsAt(pos.below(), this);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) && direction == Direction.UP ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof HeldItemBlockEntity pedestal) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), pedestal.getItem());
            }
            if (state.getValue(POWERED)) {
                level.updateNeighborsAt(pos.below(), this);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
