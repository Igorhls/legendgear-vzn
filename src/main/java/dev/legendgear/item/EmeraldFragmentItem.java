package dev.legendgear.item;

import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** A fraction of an emerald. Using a big enough stack merges it into the next size up. */
public class EmeraldFragmentItem extends Item {
    public static final int EXCHANGE_RATE = 8;

    private final Supplier<? extends ItemLike> mergesInto;
    private final Supplier<SoundEvent> mergeSound;

    public EmeraldFragmentItem(Supplier<? extends ItemLike> mergesInto, Supplier<SoundEvent> mergeSound,
            Properties properties) {
        super(properties);
        this.mergesInto = mergesInto;
        this.mergeSound = mergeSound;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getCount() < EXCHANGE_RATE) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            stack.shrink(EXCHANGE_RATE);
            level.playSound(null, player.blockPosition(), mergeSound.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
            ItemStack merged = new ItemStack(mergesInto.get());
            if (stack.isEmpty()) {
                return InteractionResultHolder.consume(merged);
            }
            if (!player.addItem(merged)) {
                player.drop(merged, false);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
