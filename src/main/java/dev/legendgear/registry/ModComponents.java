package dev.legendgear.registry;

import com.mojang.serialization.Codec;
import dev.legendgear.LegendGear;
import dev.legendgear.item.Element;
import dev.legendgear.item.QuiverContents;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, LegendGear.MOD_ID);

    /** How many arrows a quiver, or bombs a bomb bag, holds. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED_COUNT =
            COMPONENTS.registerComponentType("stored_count",
                    builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Which arrows a quiver holds. Their total is kept in the stored count as well. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<QuiverContents>> QUIVER_CONTENTS =
            COMPONENTS.registerComponentType("quiver_contents", builder -> builder.persistent(QuiverContents.CODEC)
                    .networkSynchronized(QuiverContents.STREAM_CODEC).cacheEncoding());
    /** The last place under the open sky that a magic mirror saw. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> MIRROR_POINT =
            COMPONENTS.registerComponentType("mirror_point",
                    builder -> builder.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));
    /** The medallion built into a sword. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Element>> AUGMENT =
            COMPONENTS.registerComponentType("augment",
                    builder -> builder.persistent(Element.CODEC).networkSynchronized(Element.STREAM_CODEC));

    private ModComponents() {}
}
