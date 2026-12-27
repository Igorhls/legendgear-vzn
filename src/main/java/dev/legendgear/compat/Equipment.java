package dev.legendgear.compat;

import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** Finds gear on a player, looking in Curios slots too when that mod is present. */
public final class Equipment {
    private static final boolean CURIOS = ModList.get().isLoaded("curios");

    /** Gear in a Curios slot, or EMPTY. */
    public static ItemStack worn(Player player, Predicate<ItemStack> filter) {
        return CURIOS ? CuriosCompat.findWorn(player, filter) : ItemStack.EMPTY;
    }

    /** Gear in a Curios slot or anywhere in the inventory, or EMPTY. */
    public static ItemStack carried(Player player, Predicate<ItemStack> filter) {
        ItemStack worn = worn(player, filter);
        if (!worn.isEmpty()) {
            return worn;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && filter.test(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Gear that works while it is held in use, or passively in a Curios slot. */
    public static ItemStack active(Player player, Predicate<ItemStack> filter) {
        return player.isUsingItem() && filter.test(player.getUseItem()) ? player.getUseItem() : worn(player, filter);
    }

    private Equipment() {}
}
