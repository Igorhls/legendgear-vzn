package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Player attributes behind LegendGear 2 spells and stamina, so other mods' gear can boost them too. */
public final class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, LegendGear.MOD_ID);

    public static final DeferredHolder<Attribute, Attribute> CRITICAL_BONUS = attribute("critical_bonus", 0);
    public static final DeferredHolder<Attribute, Attribute> ARCANE_POWER = attribute("arcane_power", 0);
    public static final DeferredHolder<Attribute, Attribute> SPELL_SURGE = attribute("spell_surge", 1);
    public static final DeferredHolder<Attribute, Attribute> SPELL_RANGE = attribute("spell_range", 0);
    public static final DeferredHolder<Attribute, Attribute> SPELL_RADIUS = attribute("spell_radius", 0);
    /** How strongly armor slows casting down: 1 is normal, 0 ignores armor. */
    public static final DeferredHolder<Attribute, Attribute> ARMOR_PENALTY = attribute("armor_penalty", 1);

    /** Each hundred is one turn of the stamina wheel. */
    public static final DeferredHolder<Attribute, Attribute> MAX_STAMINA = attribute("max_stamina", 100);

    private static DeferredHolder<Attribute, Attribute> attribute(String name, double base) {
        return ATTRIBUTES.register(name,
                () -> new RangedAttribute("attribute.name.legendgear." + name, base, 0, 1024).setSyncable(true));
    }

    public static void addToPlayers(EntityAttributeModificationEvent event) {
        ATTRIBUTES.getEntries().forEach(attribute -> event.add(EntityType.PLAYER, attribute));
    }

    private ModAttributes() {}
}
