package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    public static final TagKey<Block> DROPS_EMERALD_SHARDS = block("drops_emerald_shards");
    public static final TagKey<Block> BOMBABLE = block("bombable");
    public static final TagKey<Block> BOOMERANG_BREAKS = block("boomerang_breaks");
    public static final TagKey<Block> HOOKSHOT_GRABS = block("hookshot_grabs");
    public static final TagKey<Block> BOMB_FLOWER_GROUND = block("bomb_flower_ground");
    public static final TagKey<Block> UPDRAFTS = block("updrafts");
    public static final TagKey<Item> PEDESTAL_SWORDS = item("pedestal_swords");
    public static final TagKey<Item> SPIRIT_OFFERINGS = item("spirit_offerings");
    public static final TagKey<EntityType<?>> ELITE_LOOT = entity("elite_loot");
    public static final TagKey<EntityType<?>> TOO_HEAVY_TO_LIFT = entity("too_heavy_to_lift");

    private static TagKey<Block> block(String name) {
        return TagKey.create(Registries.BLOCK, LegendGear.id(name));
    }

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, LegendGear.id(name));
    }

    private static TagKey<EntityType<?>> entity(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, LegendGear.id(name));
    }

    private ModTags() {}
}
