package dev.legendgear.block;

import dev.legendgear.registry.ModSounds;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** An unbreakable block. Opening a lock that touches it makes the whole connected structure vanish, block by block. */
public class ChainedBlock extends Block {
    public static final BooleanProperty OPENED = BooleanProperty.create("opened");
    private static final int VANISH_TICKS = 10;

    /** The key that opens this block, or null for plain chained blocks. */
    @Nullable
    private final Supplier<? extends Item> key;

    public ChainedBlock(@Nullable Supplier<? extends Item> key, Properties properties) {
        super(properties);
        this.key = key;
        registerDefaultState(defaultBlockState().setValue(OPENED, false));
    }

    @Nullable
    public Item key() {
        return key == null ? null : key.get();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPENED);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (key == null || state.getValue(OPENED) || !stack.is(key.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            stack.consume(1, player);
            level.playSound(null, pos, ModSounds.UNCHAIN.get(), SoundSource.BLOCKS, 1, 1);
            open(state, level, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos,
            boolean moved) {
        BlockState neighborState = level.getBlockState(neighborPos);
        if (!level.isClientSide && !state.getValue(OPENED) && neighborState.getBlock() instanceof ChainedBlock
                && neighborState.getValue(OPENED)) {
            // Deferred, so that a huge structure cannot overflow the stack.
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(OPENED)) {
            level.removeBlock(pos, false);
        } else {
            open(state, level, pos);
        }
    }

    private void open(BlockState state, Level level, BlockPos pos) {
        level.setBlockAndUpdate(pos, state.setValue(OPENED, true));
        level.scheduleTick(pos, this, VANISH_TICKS);
    }
}
