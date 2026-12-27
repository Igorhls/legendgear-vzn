package dev.legendgear.item;

import dev.legendgear.LegendGear;
import dev.legendgear.registry.ModAttributes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/** Devastating on a critical hit, which also shatters it. */
public class StarglassSwordItem extends SwordItem {
    private static final double CRITICAL_BONUS = 13;

    public StarglassSwordItem(Tier tier, Properties properties) {
        super(tier, properties.attributes(createAttributes(tier, 3, -2.4F).withModifierAdded(
                ModAttributes.CRITICAL_BONUS, new AttributeModifier(LegendGear.id("starglass_sword"), CRITICAL_BONUS,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)));
    }
}
