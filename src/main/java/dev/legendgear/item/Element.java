package dev.legendgear.item;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** The three powers shared by medallions, amulets and augmented swords. */
public enum Element implements StringRepresentable {
    EARTH("earth"),
    WIND("wind"),
    FIRE("fire");

    public static final Codec<Element> CODEC = StringRepresentable.fromEnum(Element::values);
    public static final StreamCodec<ByteBuf, Element> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Element::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Element::ordinal);

    private final String name;

    Element(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
