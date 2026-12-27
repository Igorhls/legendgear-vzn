package dev.legendgear.item;

import dev.legendgear.entity.Boomerang;
import dev.legendgear.registry.ModSounds;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class BoomerangItem extends Item {
    private final Supplier<? extends Item> repairItem;

    public BoomerangItem(Supplier<? extends Item> repairItem, Properties properties) {
        super(properties);
        this.repairItem = repairItem;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        if (stack.isEmpty()) {
            return InteractionResultHolder.consume(stack);
        }
        int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND;
        Boomerang boomerang = new Boomerang(level, player, stack.copy(), slot);
        boomerang.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, Boomerang.SPEED, 0);
        level.addFreshEntity(boomerang);
        level.playSound(null, player.blockPosition(), ModSounds.THROW.get(), SoundSource.PLAYERS, 0.3F, 1.3F);
        return InteractionResultHolder.consume(ItemStack.EMPTY);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(repairItem.get());
    }

    @Override
    public int getEnchantmentValue() {
        return 14;
    }
}
