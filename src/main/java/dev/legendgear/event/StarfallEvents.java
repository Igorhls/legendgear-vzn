package dev.legendgear.event;

import dev.legendgear.Config;
import dev.legendgear.LegendGear;
import dev.legendgear.entity.FallingStar;
import dev.legendgear.registry.ModAttachments;
import dev.legendgear.registry.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = LegendGear.MOD_ID)
public final class StarfallEvents {
    private static final int MAX_LIGHT = 4;

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()
                || !Config.ENABLE_FALLING_STARS.get() || !isUnderNightSky(player)) {
            return;
        }
        if (player.getData(ModAttachments.STAR_STATS)
                .tickUnderNightSky(Config.STAR_CHARGE_COST.get(), chargeRate(player), player.getRandom())) {
            FallingStar.spawnNear(player);
        }
    }

    private static int chargeRate(ServerPlayer player) {
        return player.level().getBiome(player.blockPosition()).is(ModBiomes.FREQUENT_STARFALL)
                ? Config.STAR_FIELD_CHARGE_RATE.get() : 1;
    }

    private static boolean isUnderNightSky(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        return level.canSeeSky(pos) && level.getMaxLocalRawBrightness(pos) <= MAX_LIGHT;
    }

    private StarfallEvents() {}
}
