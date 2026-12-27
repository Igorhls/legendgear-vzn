package dev.legendgear.event;

import dev.legendgear.LegendGear;
import dev.legendgear.compat.Equipment;
import dev.legendgear.entity.ElementalEffect;
import dev.legendgear.item.Element;
import dev.legendgear.item.IcarusWingsItem;
import dev.legendgear.registry.ModAttributes;
import dev.legendgear.registry.ModComponents;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Phoenix feathers, augmented swords, critical bonuses and wings. */
@EventBusSubscriber(modid = LegendGear.MOD_ID)
public final class GearEvents {
    private static final int SWORD_CHARGE_TICKS = 30;
    private static final int USE_DURATION = 72000;
    private static final int PHOENIX_TICKS = 65;
    private static final double GLIDE = 0.015;

    /** A phoenix feather burns up in place of its owner. */
    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        ItemStack feather = Equipment.carried(player, stack -> stack.is(ModItems.PHOENIX_FEATHER));
        if (feather.isEmpty()) {
            return;
        }
        event.setCanceled(true);
        feather.shrink(1);
        player.setHealth(1);
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 28, 3));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, PHOENIX_TICKS, 4));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, PHOENIX_TICKS));
        player.igniteForSeconds(3);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(0.5), player.getZ(), 80, 0.4, 0.8, 0.4,
                0.15);
        level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1, 0.8F);
    }

    /** Creepers that die in an explosion leave bombs behind. */
    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Creeper creeper && event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            event.getDrops().add(new ItemEntity(creeper.level(), creeper.getX(), creeper.getY(), creeper.getZ(),
                    ModItems.BOMB.toStack(3)));
        }
    }

    // Augmented swords: hold use to charge, let go to release the medallion's power.

    @SubscribeEvent
    static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        if (event.getItemStack().has(ModComponents.AUGMENT)) {
            event.getEntity().startUsingItem(event.getHand());
            event.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onStartUsing(LivingEntityUseItemEvent.Start event) {
        if (event.getItem().has(ModComponents.AUGMENT)) {
            event.setDuration(USE_DURATION);
        }
    }

    @SubscribeEvent
    static void onUsing(LivingEntityUseItemEvent.Tick event) {
        if (!event.getItem().has(ModComponents.AUGMENT)) {
            return;
        }
        LivingEntity user = event.getEntity();
        int elapsed = USE_DURATION - event.getDuration();
        if (user.level().isClientSide && elapsed < SWORD_CHARGE_TICKS && elapsed > 4) {
            Vec3 pos = user.getEyePosition().add(user.getLookAngle().scale(0.75)).subtract(0, 0.125, 0);
            double angle = elapsed * 0.3;
            double radius = 0.6 * (1 - (double) elapsed / SWORD_CHARGE_TICKS);
            Vec3 side = Vec3.directionFromRotation(0, user.getYRot() + 90).scale(Math.cos(angle) * radius);
            user.level().addParticle(ParticleTypes.ELECTRIC_SPARK, pos.x + side.x, pos.y + Math.sin(angle) * radius,
                    pos.z + side.z, 0, 0, 0);
        } else if (!user.level().isClientSide && elapsed == SWORD_CHARGE_TICKS) {
            user.level().playSound(null, user.blockPosition(), ModSounds.MEDALLION_CHARGING.get(),
                    SoundSource.PLAYERS, 0.15F, 2);
        }
    }

    @SubscribeEvent
    static void onStopUsing(LivingEntityUseItemEvent.Stop event) {
        ItemStack sword = event.getItem();
        Element element = sword.get(ModComponents.AUGMENT);
        LivingEntity user = event.getEntity();
        if (element == null || !(user.level() instanceof ServerLevel level)
                || USE_DURATION - event.getDuration() < SWORD_CHARGE_TICKS) {
            return;
        }
        Vec3 look = user.getLookAngle();
        switch (element) {
            case FIRE -> {
                SmallFireball fireball = new SmallFireball(level, user, look);
                fireball.setPos(user.getEyePosition().add(look));
                level.addFreshEntity(fireball);
                level.playSound(null, user.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.7F, 1);
            }
            case EARTH -> ElementalEffect.quake(level, user, user.position(), 5, 5, true);
            case WIND -> ElementalEffect.whirlwind(level, user, user.position().add(look.x, 0.1, look.z),
                    new Vec3(look.x, 0, look.z).normalize().scale(0.6));
        }
        user.swing(user.getUsedItemHand(), true);
        // Better materials channel the power with less wear.
        int wear = Math.max(1, sword.getMaxDamage() / (Math.max(1, sword.getEnchantmentValue()) * 4));
        sword.hurtAndBreak(wear, user, LivingEntity.getSlotForHand(user.getUsedItemHand()));
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        Element element = event.getItemStack().get(ModComponents.AUGMENT);
        if (element != null) {
            event.getToolTip().add(1, Component.translatable("augment.legendgear." + element.getSerializedName())
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    // Critical bonus: extra damage added after the usual critical multiplier.

    @SubscribeEvent
    static void onCriticalHit(CriticalHitEvent event) {
        Player player = event.getEntity();
        double bonus = player.getAttributeValue(ModAttributes.CRITICAL_BONUS);
        if (bonus <= 0 || !event.isCriticalHit() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        double base = Math.max(1, player.getAttributeValue(
                net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
        event.setDamageMultiplier((float) (event.getDamageMultiplier() + bonus / base));
        level.playSound(null, event.getTarget().blockPosition(), ModSounds.STARGLASS_CRIT.get(), SoundSource.PLAYERS,
                1, 1);
        ItemStack weapon = player.getMainHandItem();
        if (weapon.is(ModItems.STARGLASS_SWORD)) {
            weapon.hurtAndBreak(weapon.getMaxDamage(), player, EquipmentSlot.MAINHAND);
        }
    }

    public static ItemStack findWings(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof IcarusWingsItem ? chest
                : Equipment.worn(player, stack -> stack.getItem() instanceof IcarusWingsItem);
    }

    /** Wings always soften the fall. Flapping is a key press, so it starts on the client. */
    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.onGround() || player.getAbilities().flying || player.isInWater() || player.isFallFlying()
                || findWings(player).isEmpty()) {
            return;
        }
        if (player.getDeltaMovement().y < 0) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, GLIDE, 0));
        }
        if (player instanceof ServerPlayer flyer && flyer.connection != null) {
            // Without this, a server that forbids flight kicks anyone who stays in the air for 4 seconds.
            flyer.connection.aboveGroundTickCount = 0;
        }
    }

    private GearEvents() {}
}
