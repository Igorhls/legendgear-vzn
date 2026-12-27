package dev.legendgear.client;

import dev.legendgear.LegendGear;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Item models that belong to no item: they only appear on entities. */
final class ExtraModels {
    static final ModelResourceLocation BOMB_FLASH = ModelResourceLocation.standalone(LegendGear.id("item/bomb_flash"));
    static final ModelResourceLocation HOOKSHOT_BARB =
            ModelResourceLocation.standalone(LegendGear.id("item/hookshot_barb"));

    static void register(ModelEvent.RegisterAdditional event) {
        event.register(BOMB_FLASH);
        event.register(HOOKSHOT_BARB);
    }

    static BakedModel get(ModelResourceLocation id) {
        return Minecraft.getInstance().getModelManager().getModel(id);
    }

    private ExtraModels() {}
}
