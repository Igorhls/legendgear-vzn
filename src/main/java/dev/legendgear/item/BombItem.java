package dev.legendgear.item;

import dev.legendgear.entity.Bomb;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;

public class BombItem extends Item implements ProjectileItem {
    public BombItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        throwBomb(level, player);
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    static void throwBomb(Level level, Player player) {
        if (level.isClientSide) {
            return;
        }
        Bomb bomb = new Bomb(level, player.getX(), player.getEyeY() - 0.25, player.getZ(), Bomb.LONG_FUSE);
        bomb.setOwner(player);
        bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), -10, Bomb.THROW_SPEED, 0);
        level.addFreshEntity(bomb);
        level.playSound(null, player.blockPosition(), SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        return new Bomb(level, pos.x(), pos.y(), pos.z(), Bomb.LONG_FUSE);
    }

    @Override
    public DispenseConfig createDispenseConfig() {
        return DispenseConfig.builder().power(Bomb.THROW_SPEED).build();
    }
}
