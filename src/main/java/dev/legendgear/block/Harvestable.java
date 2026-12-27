package dev.legendgear.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** A plant that leaves its stalk behind when boomerangs, bombs and the like hit it, so that it can regrow. */
public interface Harvestable {
    void harvest(ServerLevel level, BlockPos pos, BlockState state, @Nullable Entity cause);
}
