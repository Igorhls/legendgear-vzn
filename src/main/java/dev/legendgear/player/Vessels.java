package dev.legendgear.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.legendgear.Config;
import dev.legendgear.LegendGear;
import dev.legendgear.registry.ModAttachments;
import dev.legendgear.registry.ModAttributes;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;

/** How many heart containers and stamina vessels a player has used. They are kept after death. */
public record Vessels(int hearts, int stamina) {
    public static final Codec<Vessels> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("hearts", 0).forGetter(Vessels::hearts),
            Codec.INT.optionalFieldOf("stamina", 0).forGetter(Vessels::stamina)
    ).apply(instance, Vessels::new));

    public enum Kind {
        HEART(Attributes.MAX_HEALTH, 2, Config.MAX_HEART_CONTAINERS),
        STAMINA(ModAttributes.MAX_STAMINA, 20, Config.MAX_STAMINA_VESSELS);

        private final Holder<Attribute> attribute;
        private final double bonus;
        private final ModConfigSpec.IntValue limit;
        private final ResourceLocation modifier = LegendGear.id("vessels");

        Kind(Holder<Attribute> attribute, double bonus, ModConfigSpec.IntValue limit) {
            this.attribute = attribute;
            this.bonus = bonus;
            this.limit = limit;
        }

        public int limit() {
            return limit.get();
        }

        public int used(Player player) {
            Vessels vessels = player.getData(ModAttachments.VESSELS);
            return this == HEART ? vessels.hearts : vessels.stamina;
        }
    }

    /** Uses up one vessel; false if the player already has as many as allowed. */
    public static boolean add(Player player, Kind kind) {
        if (kind.used(player) >= kind.limit()) {
            return false;
        }
        Vessels before = player.getData(ModAttachments.VESSELS);
        player.setData(ModAttachments.VESSELS, kind == Kind.HEART
                ? new Vessels(before.hearts + 1, before.stamina) : new Vessels(before.hearts, before.stamina + 1));
        apply(player);
        return true;
    }

    /**
     * Brings the attributes in line with the vessels used. The modifiers are saved with the player, because health is
     * cut down to the maximum while loading, before anything could put them back.
     */
    public static void apply(Player player) {
        for (Kind kind : Kind.values()) {
            AttributeInstance attribute = player.getAttribute(kind.attribute);
            double amount = Math.min(kind.used(player), kind.limit()) * kind.bonus;
            if (attribute == null) {
                continue;
            }
            if (amount > 0) {
                attribute.addOrReplacePermanentModifier(
                        new AttributeModifier(kind.modifier, amount, AttributeModifier.Operation.ADD_VALUE));
            } else {
                attribute.removeModifier(kind.modifier);
            }
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }
}
