package dev.legendgear.entity;

import dev.legendgear.item.MedallionItem;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Releases its element where it lands. */
public class ThrownMedallion extends ThrowableItemProjectile {
    private static final double STORM_HEIGHT = 3;

    public ThrownMedallion(EntityType<? extends ThrownMedallion> type, Level level) {
        super(type, level);
    }

    public ThrownMedallion(Level level, LivingEntity owner, ItemStack stack) {
        super(ModEntities.MEDALLION.get(), owner, level);
        setItem(stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.EARTH_MEDALLION.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide || !(getItem().getItem() instanceof MedallionItem medallion)) {
            return;
        }
        Vec3 pos = result.getLocation();
        Entity owner = getOwner();
        switch (medallion.element()) {
            case EARTH -> ElementalEffect.quake(level(), owner, pos, ElementalEffect.maxQuakeRadius(), 7, false);
            case FIRE -> ElementalEffect.fireblast(level(), owner, pos);
            case WIND -> {
                Vec3 from = (owner == null ? position() : owner.position()).add(0, STORM_HEIGHT, 0);
                ElementalEffect.arrowStorm(level(), owner, from, pos.subtract(from));
            }
        }
        discard();
    }
}
