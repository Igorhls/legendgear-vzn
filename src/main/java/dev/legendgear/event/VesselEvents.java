package dev.legendgear.event;

import dev.legendgear.Config;
import dev.legendgear.LegendGear;
import dev.legendgear.network.ModNetwork;
import dev.legendgear.player.Gliding;
import dev.legendgear.player.Stamina;
import dev.legendgear.player.Vessels;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Keeps extra hearts and stamina through logins and deaths, and lets stamina drain and return. */
@EventBusSubscriber(modid = LegendGear.MOD_ID)
public final class VesselEvents {
    private static final float SPRINT_COST = 0.5F;
    private static final int CORRECTION_TICKS = 20;

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Vessels.apply(event.getEntity());
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        Vessels.apply(player);
        if (!event.isEndConquered()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide && !player.isLocalPlayer()) {
            return;
        }
        Stamina stamina = Stamina.of(player);
        float max = Stamina.max(player);
        if (isTiredBySprinting(player) && player.isSprinting() && !player.isPassenger()) {
            stamina.drain(SPRINT_COST, max);
        } else if (Gliding.isGliding(player) && !player.hasInfiniteMaterials()) {
            stamina.drain(Config.GLIDE_STAMINA_COST.get().floatValue(), max);
        } else {
            stamina.rest(player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger(), max);
        }
        if (player instanceof ServerPlayer serverPlayer && !stamina.isFull()
                && player.tickCount % CORRECTION_TICKS == 0) {
            ModNetwork.sendStamina(serverPlayer);
        }
    }

    public static boolean isTiredBySprinting(Player player) {
        return Config.SPRINTING_USES_STAMINA.get() && !player.hasInfiniteMaterials() && !player.isSpectator();
    }

    private VesselEvents() {}
}
