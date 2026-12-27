package dev.legendgear.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The kinds of arrow in a quiver, in the order they were first stored, and which one is shot next. */
public record QuiverContents(List<Entry> entries, int selected) {
    /** As many as fit comfortably on the wheel. */
    public static final int MAX_KINDS = 8;
    public static final QuiverContents EMPTY = new QuiverContents(List.of(), 0);

    public static final Codec<QuiverContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Entry.CODEC.listOf().fieldOf("arrows").forGetter(QuiverContents::entries),
            Codec.INT.optionalFieldOf("selected", 0).forGetter(QuiverContents::selected)
    ).apply(instance, QuiverContents::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, QuiverContents> STREAM_CODEC = StreamCodec.composite(
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), QuiverContents::entries,
            ByteBufCodecs.VAR_INT, QuiverContents::selected, QuiverContents::new);

    /** One kind of arrow. The stack only says which kind, and must not be changed. */
    public record Entry(ItemStack arrow, int count) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemStack.SINGLE_ITEM_CODEC.fieldOf("arrow").forGetter(Entry::arrow),
                ExtraCodecs.POSITIVE_INT.fieldOf("count").forGetter(Entry::count)
        ).apply(instance, Entry::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Entry::arrow, ByteBufCodecs.VAR_INT, Entry::count, Entry::new);

        boolean holds(ItemStack stack) {
            return ItemStack.isSameItemSameComponents(arrow, stack);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Entry entry && count == entry.count && holds(entry.arrow);
        }

        @Override
        public int hashCode() {
            return 31 * ItemStack.hashItemAndComponents(arrow) + count;
        }
    }

    public QuiverContents {
        entries = List.copyOf(entries);
        selected = selected >= 0 && selected < entries.size() ? selected : 0;
    }

    public int total() {
        return entries.stream().mapToInt(Entry::count).sum();
    }

    public int indexOf(ItemStack arrow) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).holds(arrow)) {
                return i;
            }
        }
        return -1;
    }

    public boolean hasRoomFor(ItemStack arrow) {
        return entries.size() < MAX_KINDS || indexOf(arrow) >= 0;
    }

    public QuiverContents select(int index) {
        return new QuiverContents(entries, index);
    }

    public QuiverContents add(ItemStack arrow, int amount) {
        List<Entry> changed = new ArrayList<>(entries);
        int index = indexOf(arrow);
        if (index < 0) {
            changed.add(new Entry(arrow.copyWithCount(1), amount));
        } else {
            changed.set(index, new Entry(entries.get(index).arrow, entries.get(index).count + amount));
        }
        return new QuiverContents(changed, selected);
    }

    /** When the chosen kind runs out, plain arrows are next, so that rare ones are not wasted by accident. */
    public QuiverContents remove(ItemStack arrow, int amount) {
        int index = indexOf(arrow);
        if (index < 0) {
            return this;
        }
        List<Entry> changed = new ArrayList<>(entries);
        int left = entries.get(index).count - amount;
        if (left > 0) {
            changed.set(index, new Entry(entries.get(index).arrow, left));
            return new QuiverContents(changed, selected);
        }
        changed.remove(index);
        QuiverContents rest = new QuiverContents(changed, index < selected ? selected - 1 : selected);
        return index == selected ? rest.select(rest.indexOf(Items.ARROW.getDefaultInstance())) : rest;
    }
}
