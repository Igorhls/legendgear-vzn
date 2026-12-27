package dev.legendgear.item;

import dev.legendgear.Config;
import dev.legendgear.entity.Bomb;
import dev.legendgear.registry.ModItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Use it to throw a bomb. Hit a lit bomb with it to put the bomb out and keep it. */
public class BombBagItem extends CountedContainerItem {
    public BombBagItem(Properties properties) {
        super(ModItems.BOMB, Config.BOMB_BAG_CAPACITY, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return throwFrom(stack, player)
                ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide) : InteractionResultHolder.fail(stack);
    }

    /** Throws one bomb from a bag, if it has any. */
    public static boolean throwFrom(ItemStack bag, Player player) {
        if (count(bag) == 0 && !player.hasInfiniteMaterials()) {
            return false;
        }
        BombItem.throwBomb(player.level(), player);
        if (!player.level().isClientSide && !player.hasInfiniteMaterials()) {
            setCount(bag, count(bag) - 1);
        }
        return true;
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (!(entity instanceof Bomb bomb) || count(stack) >= capacity()) {
            return false;
        }
        if (!player.level().isClientSide && bomb.isAlive()) {
            bomb.discard();
            setCount(stack, count(stack) + 1);
            playSoundToAll(player);
        }
        return true;
    }
}
