package dev.legendgear.event;

import dev.legendgear.LegendGear;
import dev.legendgear.compat.Equipment;
import dev.legendgear.entity.ElementalEffect;
import dev.legendgear.item.AmuletItem;
import dev.legendgear.item.Element;
import dev.legendgear.item.MedallionItem;
import dev.legendgear.registry.ModDamageTypes;
import dev.legendgear.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Medallions charge from damage taken, and amulets ward it off. */
@EventBusSubscriber(modid = LegendGear.MOD_ID)
public final class ElementEvents {
    private static final double REFLECT_RANGE = 2;
    private static final float REFLECT_BOOST = 1.5F;
    private static final float MIN_FALL = 3;

    @Nullable
    private static Element elementOf(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FALL)) {
            return Element.EARTH;
        } else if (source.is(DamageTypeTags.IS_FIRE)) {
            return Element.FIRE;
        }
        return source.getDirectEntity() instanceof AbstractArrow ? Element.WIND : null;
    }

    @SubscribeEvent
    static void onDamaged(LivingDamageEvent.Post event) {
        Element element = elementOf(event.getSource());
        if (element == null || !(event.getEntity() instanceof Player player) || player.level().isClientSide) {
            return;
        }
        int charge = Mth.ceil(event.getNewDamage());
        if (charge <= 0) {
            return;
        }
        // Only the first medallion that still needs it gets the charge.
        ItemStack medallion = Equipment.carried(player, stack -> stack.getItem() instanceof MedallionItem item
                && item.element() == element && !MedallionItem.isCharged(stack));
        if (!medallion.isEmpty()) {
            boolean full = MedallionItem.charge(medallion, charge);
            play(player, full ? ModSounds.MEDALLION_CHARGED.get() : ModSounds.MEDALLION_CHARGING.get(), 0.3F, 1);
        }
    }

    private static ItemStack amulet(Player player, Element element) {
        return Equipment.active(player,
                stack -> stack.getItem() instanceof AmuletItem item && item.element() == element);
    }

    /** The geo amulet turns a hard landing into a shockwave. */
    @SubscribeEvent
    static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)
                || player.getAbilities().mayfly || event.getDistance() <= MIN_FALL) {
            return;
        }
        ItemStack amulet = amulet(player, Element.EARTH);
        if (!amulet.isEmpty()) {
            event.setCanceled(true);
            wear(amulet, player);
            float strength = Math.min((event.getDistance() - MIN_FALL) / 20, 1);
            float radius = 3 + (ElementalEffect.maxQuakeRadius() - 3) * strength;
            ElementalEffect.quake(level, player, player.position(), radius, 7, true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (event.getSource().is(ModDamageTypes.QUAKE) && !amulet(player, Element.EARTH).isEmpty()) {
            event.setCanceled(true);
        } else if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
            ItemStack amulet = amulet(player, Element.FIRE);
            // Burning damages twice a second; healing no faster than that keeps the amulet from melting away.
            if (!amulet.isEmpty()) {
                event.setCanceled(true);
                if (player.invulnerableTime <= 10) {
                    player.invulnerableTime = 20;
                    player.heal(event.getAmount());
                    wear(amulet, player);
                    level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY(1), player.getZ(), 2, 0.3, 0.2,
                            0.3, 0);
                }
            }
        }
    }

    /** The aero amulet turns arrows back on whoever shot them. */
    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        ItemStack amulet = amulet(player, Element.WIND);
        if (amulet.isEmpty()) {
            return;
        }
        for (AbstractArrow arrow : player.level().getEntitiesOfClass(AbstractArrow.class,
                player.getBoundingBox().inflate(REFLECT_RANGE), arrow -> arrow.getOwner() != player && !arrow.inGround)) {
            Vec3 motion = arrow.getDeltaMovement();
            if (motion.dot(player.getBoundingBox().getCenter().subtract(arrow.position())) <= 0) {
                continue;
            }
            Vec3 back = arrow.getOwner() == null ? motion.reverse()
                    : arrow.getOwner().getEyePosition().subtract(arrow.position());
            arrow.setOwner(player);
            arrow.setBaseDamage(arrow.getBaseDamage() * REFLECT_BOOST);
            arrow.setCritArrow(true);
            arrow.shoot(back.x, back.y, back.z, (float) Math.max(motion.length(), 1), 0);
            arrow.hurtMarked = true;
            play(player, ModSounds.REPEL.get(), 0.5F, 1);
            wear(amulet, player);
            if (amulet.isEmpty()) {
                return;
            }
        }
    }

    private static void wear(ItemStack amulet, Player player) {
        amulet.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
    }

    private static void play(Player player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private ElementEvents() {}
}
