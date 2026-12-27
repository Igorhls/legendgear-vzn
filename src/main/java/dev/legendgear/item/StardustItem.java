package dev.legendgear.item;

import dev.legendgear.entity.FallingStar;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** A crafting material. In creative mode, using it on a block calls down a star, as in the original. */
public class StardustItem extends Item {
    public StardustItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isCreative()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            FallingStar.spawnNear(serverPlayer);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
}
