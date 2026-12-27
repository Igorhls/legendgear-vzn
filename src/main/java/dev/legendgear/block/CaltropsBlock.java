package dev.legendgear.block;

import com.mojang.serialization.MapCodec;
import dev.legendgear.registry.ModDamageTypes;
import dev.legendgear.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hurts and slows whatever walks over it, unless it sneaks. Each set works once and may break. */
public class CaltropsBlock extends Block {
    public static final MapCodec<CaltropsBlock> CODEC = simpleCodec(CaltropsBlock::new);
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 3, 13);
    private static final float RECOVERY_CHANCE = 0.5F;

    public CaltropsBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CaltropsBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportRigidBlock(level, pos.below());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living) || living.isShiftKeyDown()
                || !living.hurt(ModDamageTypes.source(level, ModDamageTypes.CALTROPS, null, null), 1)) {
            return;
        }
        living.addEffect(new MobEffectInstance(ModEffects.HOBBLED, 100, 2));
        level.removeBlock(pos, false);
        if (level.random.nextFloat() < RECOVERY_CHANCE) {
            popResource(level, pos, asItem().getDefaultInstance());
        }
    }
}
