package dev.legendgear.client;

import dev.legendgear.LegendGear;
import dev.legendgear.event.GearEvents;
import dev.legendgear.event.QuiverEvents;
import dev.legendgear.event.TitanBandEvents;
import dev.legendgear.item.CountedContainerItem;
import dev.legendgear.item.IcarusWingsItem;
import dev.legendgear.item.QuiverItem;
import dev.legendgear.item.StaffItem;
import dev.legendgear.network.ModNetwork.Action;
import dev.legendgear.network.ModNetwork.ActionPayload;
import dev.legendgear.player.Gliding;
import dev.legendgear.player.Stamina;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = LegendGear.MOD_ID, value = Dist.CLIENT)
final class ClientEvents {
    static final KeyMapping WHEEL =
            new KeyMapping("key.legendgear.wheel", GLFW.GLFW_KEY_R, "key.categories.legendgear");
    static final KeyMapping QUICK_ITEM =
            new KeyMapping("key.legendgear.quick_item", GLFW.GLFW_KEY_B, "key.categories.legendgear");
    private static final int DESCRIPTION_WIDTH = 200;

    /** What the quick item key throws, as chosen on the wheel. */
    static Action quickItem = Action.THROW_BOMB;
    private static final ResourceLocation SLOT =
            ResourceLocation.withDefaultNamespace("hud/hotbar_offhand_right");
    private static final float SAFE_FALL = 3;
    private static boolean wasJumping;
    private static final int UPDRAFT_PAUSE = 15;
    private static boolean glideHeld;
    private static boolean wasLifted;
    private static int updraftPause;

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        while (QUICK_ITEM.consumeClick()) {
            PacketDistributor.sendToServer(new ActionPayload(quickItem));
        }
        boolean openWheel = false;
        while (WHEEL.consumeClick()) {
            openWheel = true;
        }
        if (openWheel && Minecraft.getInstance().screen == null && !player.isSpectator()) {
            WheelScreen.open(player);
        }
        tickWings(player);
    }

    /** Each fresh press of the jump key in midair is a flap, as long as stamina lasts. */
    private static void tickWings(LocalPlayer player) {
        boolean jumping = player.input.jumping;
        boolean airborne = !player.onGround() && !player.isInWater() && !player.onClimbable();
        if (airborne && jumping && !wasJumping && !player.getAbilities().flying && !player.isFallFlying()
                && !player.isPassenger() && !GearEvents.findWings(player).isEmpty()
                && (player.hasInfiniteMaterials()
                || Stamina.of(player).spend(IcarusWingsItem.FLAP_COST, Stamina.max(player)))) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, motion.y * 0.75 + 0.6, motion.z);
            PacketDistributor.sendToServer(new ActionPayload(Action.FLAP));
        }
        glideHeld = jumping && airborne && (glideHeld || !wasJumping || player.fallDistance > SAFE_FALL);
        wasJumping = jumping;
        tickGliding(player);
    }

    /**
     * Holding the jump key opens the wings, but only after a press in midair or a long fall. Otherwise every ordinary
     * jump would do so.
     */
    private static void tickGliding(LocalPlayer player) {
        boolean before = Gliding.isGliding(player);
        boolean gliding = glideHeld && (before || player.getDeltaMovement().y < 0) && Gliding.canGlide(player);
        if (gliding != before) {
            Gliding.set(player, gliding);
            PacketDistributor.sendToServer(new ActionPayload(gliding ? Action.GLIDE : Action.STOP_GLIDING));
        }
        if (!gliding) {
            return;
        }
        player.moveRelative(Gliding.PUSH, new Vec3(player.input.leftImpulse, 0, player.input.forwardImpulse));
        Vec3 motion = player.getDeltaMovement();
        double y = Math.max(motion.y, -Gliding.FALL_SPEED);
        if (updraftPause > 0) {
            updraftPause--;
        }
        boolean lifted = updraftPause == 0 && Gliding.isInUpdraft(player.level(), player.blockPosition());
        if (wasLifted && !lifted) {
            // Sinking for a moment gives a gentle bob, and dedicated servers kick players who float without sinking.
            updraftPause = UPDRAFT_PAUSE;
        }
        wasLifted = lifted;
        if (lifted) {
            y = Math.max(motion.y, Math.min(y + Gliding.LIFT, Gliding.LIFT_SPEED));
        }
        player.setDeltaMovement(motion.x, y, motion.z);
    }

    /** With a worn titan band, an empty hand throws the carried creature wherever the player looks. */
    @SubscribeEvent
    static void onUseKey(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.isUseItem() && player != null && TitanBandEvents.canTossWithWornBand(player)) {
            PacketDistributor.sendToServer(new ActionPayload(Action.TOSS_CARRIED));
            event.setCanceled(true);
            event.setSwingHand(true);
        }
    }

    /** Explains every item that has a description in the language file. */
    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String key = descriptionKey(id);
        if (id.getNamespace().equals(LegendGear.MOD_ID) && I18n.exists(key)) {
            Font font = Minecraft.getInstance().font;
            font.getSplitter().splitLines(Component.translatable(key), DESCRIPTION_WIDTH,
                    net.minecraft.network.chat.Style.EMPTY).forEach(line -> event.getToolTip()
                    .add(Component.literal(line.getString()).withStyle(ChatFormatting.GRAY)));
        }
    }

    static String descriptionKey(ResourceLocation id) {
        return "item.legendgear." + id.getPath() + ".desc";
    }

    /** The number of arrows or bombs, where a stack count would be. */
    static boolean drawStoredCount(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        int count = CountedContainerItem.count(stack);
        if (count == 0) {
            return false;
        }
        String text = Integer.toString(count);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.drawString(font, text, x + 17 - font.width(text), y + 9, 0xFFFFFF, true);
        graphics.pose().popPose();
        return true;
    }

    /** A bar under the crosshair that fills while a staff charges, and turns gold when the spell is ready. */
    static void drawCastBar(GuiGraphics graphics, DeltaTracker delta) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.isUsingItem() || !(player.getUseItem().getItem() instanceof StaffItem staff)) {
            return;
        }
        float progress = staff.progress(player, delta.getGameTimeDeltaPartialTick(false));
        int width = 24;
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() / 2 + 14;
        graphics.fill(x - 1, y - 1, x + width + 1, y + 3, 0x90000000);
        graphics.fill(x, y, x + Math.round(width * progress), y + 2, progress < 1 ? 0xFF7FC8FF : 0xFFFFD84A);
    }

    /** With a bow in hand, the arrow that comes next out of the quiver is shown beside the hotbar. */
    static void drawNextArrow(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || player.isSpectator() || minecraft.options.hideGui) {
            return;
        }
        ItemStack weapon = player.getMainHandItem().getItem() instanceof ProjectileWeaponItem
                ? player.getMainHandItem() : player.getOffhandItem();
        if (!(weapon.getItem() instanceof ProjectileWeaponItem item)
                || player.getOffhandItem() != weapon
                && item.getSupportedHeldProjectiles(weapon).test(player.getOffhandItem())) {
            return;
        }
        ItemStack quiver = QuiverEvents.findFilledQuiver(player);
        ItemStack arrow = QuiverItem.findArrow(quiver, item.getAllSupportedProjectiles(weapon));
        if (!arrow.isEmpty()) {
            // Leaves room for the other hand's slot and the attack indicator.
            int x = graphics.guiWidth() / 2 + 124;
            int y = graphics.guiHeight() - 19;
            graphics.blitSprite(SLOT, x - 10, y - 4, 29, 24);
            graphics.renderItem(arrow, x, y);
            graphics.renderItemDecorations(minecraft.font, arrow, x, y,
                    Integer.toString(QuiverItem.countOf(quiver, arrow)));
        }
    }

    private ClientEvents() {}
}
