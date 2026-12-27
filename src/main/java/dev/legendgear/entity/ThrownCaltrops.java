package dev.legendgear.entity;

import dev.legendgear.registry.ModBlocks;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.Entity;

/** Settles as a caltrops block where it lands, or drops as an item if there is no room. */
public class ThrownCaltrops extends ThrowableItemProjectile {
    public ThrownCaltrops(EntityType<? extends ThrownCaltrops> type, Level level) {
        super(type, level);
    }

    public ThrownCaltrops(Level level, LivingEntity owner) {
        super(ModEntities.CALTROPS.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.CALTROPS.get();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide || !(result instanceof BlockHitResult hit)) {
            return;
        }
        BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
        while (level().isEmptyBlock(pos.below()) && pos.getY() > level().getMinBuildHeight()) {
            pos = pos.below();
        }
        BlockState caltrops = ModBlocks.CALTROPS.get().defaultBlockState();
        if (level().getBlockState(pos).canBeReplaced() && level().getFluidState(pos).isEmpty()
                && caltrops.canSurvive(level(), pos)) {
            level().setBlockAndUpdate(pos, caltrops);
            level().playSound(null, pos, ModSounds.CALTROPS_LAND.get(), SoundSource.BLOCKS, 0.7F, 1);
        } else {
            spawnAtLocation(getItem());
        }
        discard();
    }
}
