package dev.legendgear.event;

import dev.legendgear.LegendGear;
import dev.legendgear.network.ModNetwork.GlidePayload;
import dev.legendgear.player.Gliding;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The server's part of gliding: no harm from the fall so far, wear on the wings, and showing it to others. */
@EventBusSubscriber(modid = LegendGear.MOD_ID)
public final class GlideEvents {
    private static final int WEAR_TICKS = 20;

    /** The client asks to start or stop. */
    public static void request(ServerPlayer player, boolean gliding) {
        if (gliding == Gliding.isGliding(player)) {
            return;
        }
        if (gliding && !Gliding.canGlide(player)) {
            PacketDistributor.sendToPlayer(player, new GlidePayload(player.getId(), false));
            return;
        }
        Gliding.set(player, gliding);
        PacketDistributor.sendToPlayersTrackingEntity(player, new GlidePayload(player.getId(), gliding));
        if (gliding) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(),
                    SoundSource.PLAYERS, 0.7F, 1.2F);
        }
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && Gliding.isGliding(player)) {
            tick(player);
        }
    }

    public static void tick(ServerPlayer player) {
        if (!Gliding.canGlide(player)) {
            Gliding.set(player, false);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new GlidePayload(player.getId(), false));
            return;
        }
        player.resetFallDistance();
        if (player.tickCount % WEAR_TICKS == 0) {
            GearEvents.findWings(player).hurtAndBreak(1, player, EquipmentSlot.CHEST);
        }
    }

    @SubscribeEvent
    static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer other && Gliding.isGliding(other)) {
            PacketDistributor.sendToPlayer((ServerPlayer) event.getEntity(), new GlidePayload(other.getId(), true));
        }
    }

    private GlideEvents() {}
}
