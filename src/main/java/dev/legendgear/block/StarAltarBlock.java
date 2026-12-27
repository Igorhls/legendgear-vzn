package dev.legendgear.block;

import com.mojang.serialization.MapCodec;
import dev.legendgear.player.SpiritFavor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Where star materials and curiosities are offered to the Endchild. */
public class StarAltarBlock extends Block {
    public static final MapCodec<StarAltarBlock> CODEC = simpleCodec(StarAltarBlock::new);
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 12, 16);

    public StarAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<StarAltarBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (SpiritFavor.valueOf(stack) == 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            SpiritFavor.offer(serverPlayer, stack, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
