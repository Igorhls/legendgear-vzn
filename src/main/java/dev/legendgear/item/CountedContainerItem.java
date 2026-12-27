package dev.legendgear.item;

import dev.legendgear.Config;
import dev.legendgear.registry.ModComponents;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Holds many of one item: arrows in a quiver, bombs in a bomb bag. Right-click it in the inventory to move some. */
public class CountedContainerItem extends Item {
    private static final int BAR_COLOR = 0xD9A441;

    private final Supplier<? extends Item> content;
    private final ModConfigSpec.IntValue capacity;

    public CountedContainerItem(Supplier<? extends Item> content, ModConfigSpec.IntValue capacity,
            Properties properties) {
        super(properties.stacksTo(1).component(ModComponents.STORED_COUNT, 0));
        this.content = content;
        this.capacity = capacity;
    }

    public Item content() {
        return content.get();
    }

    public int capacity() {
        return Config.getOrDefault(capacity);
    }

    public static int count(ItemStack stack) {
        return stack.getOrDefault(ModComponents.STORED_COUNT, 0);
    }

    public static void setCount(ItemStack stack, int count) {
        stack.set(ModComponents.STORED_COUNT, Math.max(0, count));
    }

    /** Whether the item is one that this container keeps. Renamed or modified ones are left alone. */
    public boolean accepts(ItemStack stack) {
        return stack.is(content()) && stack.isComponentsPatchEmpty();
    }

    /** Whether at least one of the item could go in. */
    public boolean hasRoomFor(ItemStack container, ItemStack source) {
        return accepts(source) && count(container) < capacity();
    }

    /** Moves as much as fits out of {@code source}, and returns how many. */
    public int insert(ItemStack container, ItemStack source) {
        if (!accepts(source)) {
            return 0;
        }
        int moved = Mth.clamp(capacity() - count(container), 0, source.getCount());
        source.shrink(moved);
        setCount(container, count(container) + moved);
        return moved;
    }

    /** Takes out up to one full stack. */
    public ItemStack extract(ItemStack container) {
        int amount = Math.min(count(container), content().getDefaultMaxStackSize());
        setCount(container, count(container) - amount);
        return new ItemStack(content(), amount);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack carried, Slot slot, ClickAction action,
            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (carried.isEmpty()) {
            if (count(stack) == 0) {
                return false;
            }
            access.set(extract(stack));
        } else if (insert(stack, carried) == 0) {
            return false;
        }
        playSound(player);
        return true;
    }

    protected static void playSound(Player player) {
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
    }

    protected static void playSoundToAll(Player player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 1);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return count(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Mth.clamp(Math.round(13F * count(stack) / capacity()), 1, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.legendgear.stored", count(stack), capacity())
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}
