package dev.legendgear.player;

import dev.legendgear.event.GearEvents;
import dev.legendgear.registry.ModAttachments;
import dev.legendgear.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Whether a player sails on Icarus wings. The client of that player decides; the server checks and tells the others.
 */
public final class Gliding {
    /** Blocks per tick, so two blocks in a second. */
    public static final double FALL_SPEED = 0.1;
    public static final float PUSH = 0.03F;
    public static final double LIFT = 0.12;
    public static final double LIFT_SPEED = 0.4;
    /** How far above a fire its hot air still carries. */
    public static final int LIFT_HEIGHT = 12;

    public static boolean isGliding(Player player) {
        return player.getData(ModAttachments.GLIDING);
    }

    public static void set(Player player, boolean gliding) {
        player.setData(ModAttachments.GLIDING, gliding);
    }

    public static boolean canGlide(Player player) {
        return player.isAlive() && !player.onGround() && !player.isInWater() && !player.isInLava()
                && !player.onClimbable() && !player.isPassenger() && !player.getAbilities().flying
                && !player.isFallFlying() && !player.isSpectator()
                && (player.hasInfiniteMaterials() || !Stamina.of(player).isExhausted())
                && !GearEvents.findWings(player).isEmpty();
    }

    /** Whether hot air rises here, from a fire with nothing solid in between. */
    public static boolean isInUpdraft(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos below = pos.mutable();
        for (int i = 0; i <= LIFT_HEIGHT; i++) {
            BlockState state = level.getBlockState(below);
            if (state.is(ModTags.UPDRAFTS)) {
                return !state.hasProperty(BlockStateProperties.LIT)
                        || state.getValue(BlockStateProperties.LIT);
            }
            if (state.isFaceSturdy(level, below, Direction.UP)) {
                return false;
            }
            below.move(Direction.DOWN);
        }
        return false;
    }

    private Gliding() {}
}
