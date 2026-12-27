package dev.legendgear.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** "Bow?" No matter how long you pull, the shot is just as feeble. */
public class BadBowItem extends BowItem {
    private static final int CHARGE = 3;

    public BadBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        int charge = getUseDuration(stack, entity) - remaining;
        super.releaseUsing(stack, level, entity, getUseDuration(stack, entity) - Math.min(charge, CHARGE));
    }
}
