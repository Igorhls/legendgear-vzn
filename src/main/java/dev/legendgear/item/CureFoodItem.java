package dev.legendgear.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.EffectCures;

/** Cures effects like a bucket of milk. */
public class CureFoodItem extends Item {
    public CureFoodItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            entity.removeEffectsCuredBy(EffectCures.MILK);
        }
        return super.finishUsingItem(stack, level, entity);
    }
}
