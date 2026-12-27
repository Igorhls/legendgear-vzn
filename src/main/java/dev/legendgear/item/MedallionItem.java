package dev.legendgear.item;

import dev.legendgear.entity.ThrownMedallion;
import dev.legendgear.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Charges up as its owner suffers from its element, then can be thrown to release the power. */
public class MedallionItem extends Item {
    /** Medallions are crafted empty, one point short of this. */
    public static final int MAX_CHARGE = 51;
    private static final int THROW_TICKS = 15;

    private final Element element;

    public MedallionItem(Element element, Properties properties) {
        super(properties.durability(MAX_CHARGE).setNoRepair());
        this.element = element;
    }

    public Element element() {
        return element;
    }

    public static boolean isCharged(ItemStack stack) {
        return stack.getItem() instanceof MedallionItem && stack.getDamageValue() == 0;
    }

    public static boolean isCharged(ItemStack stack, Element element) {
        return isCharged(stack) && ((MedallionItem) stack.getItem()).element == element;
    }

    /** Adds charge; true if that filled the medallion. */
    public static boolean charge(ItemStack stack, int amount) {
        if (isCharged(stack)) {
            return false;
        }
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
        return isCharged(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isCharged(stack)) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        throwFrom(stack, entity);
        return stack;
    }

    public static void throwFrom(ItemStack stack, LivingEntity entity) {
        Level level = entity.level();
        if (!level.isClientSide) {
            ThrownMedallion medallion = new ThrownMedallion(level, entity, stack);
            medallion.shootFromRotation(entity, entity.getXRot(), entity.getYRot(), 0, 1, 0);
            level.addFreshEntity(medallion);
            level.playSound(null, entity.blockPosition(), ModSounds.THROW.get(), SoundSource.PLAYERS, 0.3F, 1);
        }
        stack.consume(1, entity);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return THROW_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isCharged(stack);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }
}
