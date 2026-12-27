package dev.legendgear.event;

import dev.legendgear.LegendGear;
import dev.legendgear.compat.Equipment;
import dev.legendgear.entity.Bomb;
import dev.legendgear.item.CountedContainerItem;
import dev.legendgear.item.QuiverItem;
import dev.legendgear.registry.ModItems;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Quivers feed bows, and quivers and bomb bags fill up by themselves. */
@EventBusSubscriber(modid = LegendGear.MOD_ID)
public final class QuiverEvents {
    /**
     * A bow shrinks the ammo stack it is given, so it gets a copy of the quiver's contents. Whatever was used up is
     * taken from the quiver right afterwards.
     */
    private record Loan(ItemStack quiver, ItemStack kind, ItemStack arrows, int amount) {
        void settle() {
            int used = amount - arrows.getCount();
            if (used > 0) {
                QuiverItem.setContents(quiver, QuiverItem.contents(quiver).remove(kind, used));
            }
        }
    }

    private static final Map<UUID, Loan> LOANS = new ConcurrentHashMap<>();

    /** Runs whenever a weapon looks for ammo. Only ammo in the other hand comes before the quiver. */
    @SubscribeEvent
    static void onGetProjectile(LivingGetProjectileEvent event) {
        ItemStack weaponStack = event.getProjectileWeaponItemStack();
        if (!(event.getEntity() instanceof Player player)
                || !(weaponStack.getItem() instanceof ProjectileWeaponItem weapon)) {
            return;
        }
        if (!player.level().isClientSide) {
            settle(player);
        }
        ItemStack found = event.getProjectileItemStack();
        if (!found.isEmpty() && (found == player.getOffhandItem() || found == player.getMainHandItem())) {
            return;
        }
        ItemStack quiver = findFilledQuiver(player);
        ItemStack kind = QuiverItem.findArrow(quiver, weapon.getAllSupportedProjectiles(weaponStack));
        if (kind.isEmpty()) {
            return;
        }
        int amount = Math.min(kind.getMaxStackSize(), QuiverItem.countOf(quiver, kind));
        ItemStack arrows = kind.copyWithCount(amount);
        if (!player.level().isClientSide) {
            LOANS.put(player.getUUID(), new Loan(quiver, kind, arrows, amount));
        }
        event.setProjectileItemStack(arrows);
    }

    /** The quiver that feeds the player's bow, and that the wheel shows; EMPTY without arrows. */
    public static ItemStack findFilledQuiver(Player player) {
        return Equipment.carried(player, stack -> stack.getItem() instanceof QuiverItem
                && CountedContainerItem.count(stack) > 0);
    }

    private static void settle(Player player) {
        Loan loan = LOANS.remove(player.getUUID());
        if (loan != null) {
            loan.settle();
        }
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!event.getEntity().level().isClientSide) {
            settle(event.getEntity());
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        settle(event.getEntity());
    }

    /** Puts picked up arrows and bombs straight into their containers. */
    @SubscribeEvent
    static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemEntity entity = event.getItemEntity();
        Player player = event.getPlayer();
        ItemStack stack = entity.getItem();
        if (player.level().isClientSide || entity.hasPickUpDelay()
                || entity.getTarget() != null && !entity.getTarget().equals(player.getUUID())) {
            return;
        }
        int moved = store(player, stack);
        if (moved > 0) {
            player.take(entity, moved);
            if (stack.isEmpty()) {
                event.setCanPickup(TriState.FALSE);
                entity.discard();
            } else {
                entity.setItem(stack.copy());
            }
        }
    }

    private static int store(Player player, ItemStack stack) {
        ItemStack container = Equipment.carried(player, candidate ->
                candidate.getItem() instanceof CountedContainerItem item
                && item.hasRoomFor(candidate, stack));
        int moved = container.isEmpty() ? 0 : ((CountedContainerItem) container.getItem()).insert(container, stack);
        if (moved > 0) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                    1.6F);
        }
        return moved;
    }

    /** Shooting while sneaking ties a bomb from the bag to the arrow. */
    @SubscribeEvent
    static void onArrowShot(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || event.getLevel().isClientSide || !(event.getEntity() instanceof AbstractArrow arrow)
                || arrow.tickCount > 0 || arrow.getWeaponItem() == null
                || !(arrow.getOwner() instanceof Player player) || !player.isShiftKeyDown()) {
            return;
        }
        ItemStack bag = Equipment.carried(player,
                stack -> stack.is(ModItems.BOMB_BAG) && CountedContainerItem.count(stack) > 0);
        if (bag.isEmpty()) {
            return;
        }
        CountedContainerItem.setCount(bag, CountedContainerItem.count(bag) - 1);
        // The arrow is only being added right now, so its passenger has to wait until it is in the world.
        player.getServer().tell(new net.minecraft.server.TickTask(player.getServer().getTickCount(), () -> {
            if (arrow.isAlive()) {
                Bomb bomb = new Bomb(arrow.level(), arrow.getX(), arrow.getY(), arrow.getZ(), Bomb.LONG_FUSE);
                bomb.setOwner(player);
                bomb.attachTo(arrow);
                arrow.level().addFreshEntity(bomb);
            }
        }));
    }

    private QuiverEvents() {}
}
