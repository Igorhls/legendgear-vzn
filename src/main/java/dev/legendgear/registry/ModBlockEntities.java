package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import dev.legendgear.block.HeldItemBlockEntity;
import dev.legendgear.block.InfusedStarstoneBlock;
import dev.legendgear.block.SkybeamBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, LegendGear.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HeldItemBlockEntity>> HELD_ITEM =
            BLOCK_ENTITIES.register("held_item", () -> BlockEntityType.Builder.of(HeldItemBlockEntity::new,
                    ModBlocks.CLAY_JAR.get(), ModBlocks.SWORD_PEDESTAL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SkybeamBlockEntity>> SKYBEAM =
            BLOCK_ENTITIES.register("skybeam", () -> BlockEntityType.Builder.of(SkybeamBlockEntity::new,
                    ModBlocks.SKYBEAM.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfusedStarstoneBlock.Shimmer>> SHIMMER =
            BLOCK_ENTITIES.register("shimmer", () -> BlockEntityType.Builder.of(InfusedStarstoneBlock.Shimmer::new,
                    ModBlocks.INFUSED_STARSTONE.get()).build(null));

    private ModBlockEntities() {}
}
