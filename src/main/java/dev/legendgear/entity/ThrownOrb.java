package dev.legendgear.entity;

import dev.legendgear.item.OrbItem;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** A starglass orb in flight: it shatters on impact and releases its contents. */
public class ThrownOrb extends ThrowableItemProjectile {
    public ThrownOrb(EntityType<? extends ThrownOrb> type, Level level) {
        super(type, level);
    }

    public ThrownOrb(Level level, LivingEntity owner, ItemStack stack) {
        super(ModEntities.ORB.get(), owner, level);
        setItem(stack);
    }

    public ThrownOrb(Level level, double x, double y, double z, ItemStack stack) {
        super(ModEntities.ORB.get(), x, y, z, level);
        setItem(stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.EMPTY_ORB.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel level) {
            // Just outside the surface, so that liquids have room.
            BlockPos pos = result instanceof BlockHitResult hit
                    ? hit.getBlockPos().relative(hit.getDirection()) : BlockPos.containing(result.getLocation());
            level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 1, 1);
            if (getItem().getItem() instanceof OrbItem orb) {
                orb.shatter(level, getOwner(), result.getLocation(), pos);
            }
            discard();
        }
    }
}
