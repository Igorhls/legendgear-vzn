package dev.legendgear.compat.jade;

import dev.legendgear.LegendGear;
import dev.legendgear.block.BombFlowerBlock;
import dev.legendgear.block.ChainedBlock;
import dev.legendgear.block.ClayJarBlock;
import dev.legendgear.block.HeldItemBlockEntity;
import dev.legendgear.block.MysticShrubBlock;
import dev.legendgear.block.SwordPedestalBlock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElementHelper;

/** Loaded by Jade itself, so nothing here runs without it. */
@WailaPlugin
public final class LegendGearJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        for (Class<? extends Block> block : List.<Class<? extends Block>>of(ChainedBlock.class, ClayJarBlock.class,
                SwordPedestalBlock.class, MysticShrubBlock.class, BombFlowerBlock.class)) {
            registration.registerBlockComponent(BlockDetails.INSTANCE, block);
        }
    }

    private enum BlockDetails implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return LegendGear.id("block_details");
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            BlockState state = accessor.getBlockState();
            if (accessor.getBlockEntity() instanceof HeldItemBlockEntity holder) {
                // A dungeon jar looks empty here, since clients are never told what it will hold.
                ItemStack held = holder.getItem();
                if (!held.isEmpty()) {
                    tooltip.add(IElementHelper.get().smallItem(held));
                    tooltip.append(Component.literal(held.getCount() > 1 ? held.getCount() + "× " : " ")
                            .append(held.getHoverName()));
                }
            } else if (state.getBlock() instanceof ChainedBlock lock) {
                tooltip.add(lock.key() == null ? line("chained")
                        : Component.translatable("jade.legendgear.needs_key", lock.key().getDescription())
                                .withStyle(ChatFormatting.GRAY));
            } else if (state.hasProperty(MysticShrubBlock.STAGE)) {
                tooltip.add(line("shrub_" + state.getValue(MysticShrubBlock.STAGE).getSerializedName()));
            } else if (state.hasProperty(BombFlowerBlock.RIPE)) {
                tooltip.add(line(state.getValue(BombFlowerBlock.RIPE) ? "bomb_ripe" : "bomb_growing"));
            }
        }

        private static Component line(String name) {
            return Component.translatable("jade.legendgear." + name).withStyle(ChatFormatting.GRAY);
        }
    }
}
