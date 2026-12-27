package dev.legendgear.item;

import dev.legendgear.entity.ThrownCaltrops;
import dev.legendgear.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Placed like a block within reach, thrown otherwise. */
public class CaltropsItem extends BlockItem {
    public CaltropsItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            ThrownCaltrops caltrops = new ThrownCaltrops(level, player);
            caltrops.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 0.6F, 8);
            level.addFreshEntity(caltrops);
            level.playSound(null, player.blockPosition(), ModSounds.CALTROPS_TAP.get(), SoundSource.PLAYERS, 0.5F, 1);
        }
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
