package dev.legendgear.event;

import dev.legendgear.LegendGear;
import dev.legendgear.compat.Equipment;
import dev.legendgear.entity.GrindStar;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModSounds;
import dev.legendgear.registry.ModTags;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Lifting and throwing creatures. In a Curios bracelet slot the band works with an empty hand, while sneaking. */
@EventBusSubscriber(modid = LegendGear.MOD_ID)
public final class TitanBandEvents {
    private static final int MIN_CARRY_TICKS = 5;
    private static final double THROW_SPEED = 0.8;
    /** Server-side: when each player lifted what they are carrying. */
    private static final Map<Player, Integer> LIFTED_AT = new WeakHashMap<>();

    public static boolean lift(Player player, LivingEntity target, ItemStack band) {
        if (!(target instanceof Mob) || player.isVehicle() || player.isPassenger() || target.isPassenger()
                || target.isVehicle() || target.getType().is(ModTags.TOO_HEAVY_TO_LIFT)) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            target.startRiding(player, true);
            LIFTED_AT.put(player, player.tickCount);
            band.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            ((Mob) target).playAmbientSound();
            play(player, ModSounds.LIFT.get());
            syncPassengers(serverPlayer);
        }
        return true;
    }

    public static boolean toss(Player player) {
        if (!(player.getFirstPassenger() instanceof Mob target)) {
            return false;
        }
        if (player instanceof ServerPlayer
                && player.tickCount - LIFTED_AT.getOrDefault(player, 0) > MIN_CARRY_TICKS) {
            Vec3 motion = player.getLookAngle().scale(THROW_SPEED).add(0, 0.2, 0);
            release(player);
            target.setDeltaMovement(motion);
            target.hurtMarked = true;
            target.setYRot(player.getYRot());
            target.playAmbientSound();
        }
        return true;
    }

    private static void release(Player player) {
        LIFTED_AT.remove(player);
        Entity target = player.getFirstPassenger();
        player.ejectPassengers();
        if (target != null) {
            // Leaving a vehicle would otherwise put the creature beside the player.
            target.setPos(player.getX(), player.getY() + player.getBbHeight() + 0.1, player.getZ());
        }
        play(player, ModSounds.THROW.get());
        if (player instanceof ServerPlayer serverPlayer) {
            syncPassengers(serverPlayer);
        }
    }

    /** The game tells everyone else about a player's passengers, but not that player. */
    private static void syncPassengers(ServerPlayer player) {
        player.connection.send(new ClientboundSetPassengersPacket(player));
    }

    private static ItemStack findBand(Player player) {
        if (player.getMainHandItem().is(ModItems.TITAN_BAND)) {
            return player.getMainHandItem();
        }
        return player.getOffhandItem().is(ModItems.TITAN_BAND) ? player.getOffhandItem()
                : Equipment.worn(player, stack -> stack.is(ModItems.TITAN_BAND));
    }

    private static boolean usesWornBand(Player player) {
        return player.getMainHandItem().isEmpty()
                && !Equipment.worn(player, stack -> stack.is(ModItems.TITAN_BAND)).isEmpty();
    }

    @SubscribeEvent
    static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (event.getHand() == InteractionHand.MAIN_HAND && player.isShiftKeyDown() && usesWornBand(player)
                && event.getTarget() instanceof LivingEntity target && lift(player, target, findBand(player))) {
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
            event.setCanceled(true);
        }
    }

    /** Clicking the air or a block with an empty hand, reported by the client. */
    public static boolean canTossWithWornBand(Player player) {
        return player.isShiftKeyDown() && player.getFirstPassenger() instanceof Mob && usesWornBand(player);
    }

    /** Being hurt, or putting the band away, makes the player drop the creature. */
    @SubscribeEvent
    static void onDamaged(LivingDamageEvent.Post event) {
        Entity carrier = event.getEntity() instanceof Player ? event.getEntity() : event.getEntity().getVehicle();
        if (carrier instanceof ServerPlayer player && LIFTED_AT.containsKey(player) && player.isVehicle()) {
            release(player);
        }
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.getFirstPassenger() instanceof Mob carried)) {
            return;
        }
        if (player instanceof ServerPlayer && LIFTED_AT.containsKey(player) && findBand(player).isEmpty()) {
            release(player);
        } else if (carried instanceof Chicken && !player.onGround() && player.getDeltaMovement().y < 0) {
            player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0.6, 1));
            player.resetFallDistance();
        }
    }

    /** Sneaking makes a grind star turn harder instead of leaving it. */
    @SubscribeEvent
    static void onDismount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof GrindStar star && star.isAlive()
                && event.getEntityMounting().isAlive() && event.getEntityMounting().isShiftKeyDown()) {
            event.setCanceled(true);
        }
    }

    private static void play(Player player, SoundEvent sound) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.3F, 1);
    }

    private TitanBandEvents() {}
}
