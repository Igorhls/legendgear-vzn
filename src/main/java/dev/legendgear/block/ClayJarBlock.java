package dev.legendgear.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Swallows the first stack that falls in. Smash it to get the contents back. */
public class ClayJarBlock extends BaseEntityBlock {
    public static final MapCodec<ClayJarBlock> CODEC = simpleCodec(ClayJarBlock::new);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 16, 15);
    /** Slightly lower than the jar, so that items resting on top count as inside the block. */
    private static final VoxelShape COLLISION = box(1, 0, 1, 15, 15, 15);

    public ClayJarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ClayJarBlock> codec() {
        return CODEC;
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
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return COLLISION;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof ItemEntity item && item.isAlive()
                && level.getBlockEntity(pos) instanceof HeldItemBlockEntity jar && jar.getItem().isEmpty()) {
            jar.setItem(item.getItem().copy());
            item.discard();
            level.playSound(null, pos, SoundEvents.CHICKEN_EGG, SoundSource.BLOCKS, 0.3F,
                    0.5F + level.random.nextFloat() * 0.2F);
        }
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!level.isClientSide && projectile.mayInteract(level, hit.getBlockPos()) && projectile.mayBreak(level)) {
            level.destroyBlock(hit.getBlockPos(), true, projectile);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HeldItemBlockEntity jar) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), jar.getItem());
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
