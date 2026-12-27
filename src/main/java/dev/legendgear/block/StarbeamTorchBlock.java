package dev.legendgear.block;

import dev.legendgear.entity.GrindStar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Jump onto one while sneaking to ride a star along the line of torches. */
public class StarbeamTorchBlock extends TorchBlock {
    public StarbeamTorchBlock(Properties properties) {
        super(ParticleTypes.END_ROD, properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        sparkle(level, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, random);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        GrindStar.tryBoard(level, pos, entity);
    }

    private static void sparkle(Level level, double x, double y, double z, RandomSource random) {
        level.addParticle(ParticleTypes.END_ROD, x + random.nextGaussian() * 0.08, y + random.nextGaussian() * 0.08,
                z + random.nextGaussian() * 0.08, 0, 0, 0);
    }

    public static class Wall extends WallTorchBlock {
        public Wall(Properties properties) {
            super(ParticleTypes.END_ROD, properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            var behind = state.getValue(FACING).getOpposite();
            sparkle(level, pos.getX() + 0.5 + 0.27 * behind.getStepX(), pos.getY() + 0.92,
                    pos.getZ() + 0.5 + 0.27 * behind.getStepZ(), random);
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            GrindStar.tryBoard(level, pos, entity);
        }
    }
}
