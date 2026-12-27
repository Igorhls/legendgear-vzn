package dev.legendgear.item;

import dev.legendgear.Config;
import dev.legendgear.registry.ModComponents;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Holds several kinds of arrow, one of which is chosen to be shot. Use it to store every arrow in the inventory, or
 * sneak and use it to take out a stack of the chosen kind.
 */
public class QuiverItem extends CountedContainerItem {
    public QuiverItem(Properties properties) {
        super(() -> Items.ARROW, Config.QUIVER_CAPACITY, properties);
    }

    /** Quivers from before there were kinds, and freshly crafted ones, only know a number of plain arrows. */
    public static QuiverContents contents(ItemStack quiver) {
        QuiverContents contents = quiver.get(ModComponents.QUIVER_CONTENTS);
        if (contents != null) {
            return contents;
        }
        int plain = count(quiver);
        return plain == 0 ? QuiverContents.EMPTY : QuiverContents.EMPTY.add(Items.ARROW.getDefaultInstance(), plain);
    }

    public static void setContents(ItemStack quiver, QuiverContents contents) {
        quiver.set(ModComponents.QUIVER_CONTENTS, contents);
        setCount(quiver, contents.total());
    }

    /** The chosen kind of arrow if the filter allows it, or else the first kind that it does allow. */
    public static ItemStack findArrow(ItemStack quiver, Predicate<ItemStack> filter) {
        QuiverContents contents = contents(quiver);
        if (contents.entries().isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack chosen = contents.entries().get(contents.selected()).arrow();
        return filter.test(chosen) ? chosen : contents.entries().stream().map(QuiverContents.Entry::arrow)
                .filter(filter).findFirst().orElse(ItemStack.EMPTY);
    }

    public static int countOf(ItemStack quiver, ItemStack arrow) {
        QuiverContents contents = contents(quiver);
        int index = contents.indexOf(arrow);
        return index < 0 ? 0 : contents.entries().get(index).count();
    }

    /** Chooses which arrow is shot next; false if the quiver has none of that kind. */
    public static boolean select(ItemStack quiver, ItemStack arrow) {
        QuiverContents contents = contents(quiver);
        int index = contents.indexOf(arrow);
        if (index < 0) {
            return false;
        }
        setContents(quiver, contents.select(index));
        return true;
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.is(ItemTags.ARROWS);
    }

    @Override
    public boolean hasRoomFor(ItemStack container, ItemStack source) {
        return super.hasRoomFor(container, source) && contents(container).hasRoomFor(source);
    }

    @Override
    public int insert(ItemStack container, ItemStack source) {
        if (!hasRoomFor(container, source)) {
            return 0;
        }
        int moved = Mth.clamp(capacity() - count(container), 0, source.getCount());
        setContents(container, contents(container).add(source, moved));
        source.shrink(moved);
        return moved;
    }

    @Override
    public ItemStack extract(ItemStack container) {
        ItemStack chosen = findArrow(container, arrow -> true);
        if (chosen.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = chosen.copyWithCount(Math.min(countOf(container, chosen), chosen.getMaxStackSize()));
        setContents(container, contents(container).remove(chosen, taken.getCount()));
        return taken;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            boolean changed = false;
            if (player.isShiftKeyDown()) {
                ItemStack arrows = extract(stack);
                changed = !arrows.isEmpty();
                if (changed && !player.addItem(arrows)) {
                    player.drop(arrows, false);
                }
            } else {
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    changed |= insert(stack, player.getInventory().getItem(i)) > 0;
                }
            }
            if (changed) {
                playSoundToAll(player);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        QuiverContents contents = contents(stack);
        for (int i = 0; i < contents.entries().size(); i++) {
            QuiverContents.Entry entry = contents.entries().get(i);
            boolean chosen = i == contents.selected();
            lines.add(Component.literal((chosen ? "> " : "  ") + entry.count() + "x ")
                    .append(entry.arrow().getHoverName())
                    .withStyle(chosen ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        }
    }
}
