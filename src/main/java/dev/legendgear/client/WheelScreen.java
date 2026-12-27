package dev.legendgear.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.legendgear.compat.Equipment;
import dev.legendgear.event.QuiverEvents;
import dev.legendgear.item.CountedContainerItem;
import dev.legendgear.item.MedallionItem;
import dev.legendgear.item.QuiverContents;
import dev.legendgear.item.QuiverItem;
import dev.legendgear.network.ModNetwork.Action;
import dev.legendgear.network.ModNetwork.SelectArrowPayload;
import dev.legendgear.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * A ring of arrows, bombs and medallions around the cursor. Hold the key, point at one and let go. After just a tap
 * the wheel stays open until something is clicked.
 */
final class WheelScreen extends Screen {
    private static final float INNER = 46;
    private static final float OUTER = 88;
    private static final float DEAD_ZONE = 14;
    private static final float HALF_GAP = 1.2F;
    private static final float OPENING_MILLIS = 110;
    private static final int TEXT_WIDTH = 74;

    private static final int CENTER_COLOR = 0xEC0C1230;
    private static final int ARROW_COLOR = 0xD0182450;
    private static final int GEAR_COLOR = 0xD0321C54;
    private static final int HOVER_COLOR = 0xF03F5FA8;
    private static final int CHOSEN_RIM = 0xFF63E6D4;
    private static final int HOVER_RIM = 0xFFFFD84A;

    private record Slice(ItemStack icon, Component name, int count, boolean arrow, boolean chosen, Runnable pick) {}

    private final List<Slice> slices;
    private final long openedAt = Util.getMillis();
    private int hovered = -1;

    private WheelScreen(List<Slice> slices) {
        super(Component.translatable("key.legendgear.wheel"));
        this.slices = slices;
    }

    static void open(LocalPlayer player) {
        List<Slice> slices = collect(player);
        if (slices.isEmpty()) {
            player.displayClientMessage(Component.translatable("legendgear.wheel.empty"), true);
        } else {
            Minecraft.getInstance().setScreen(new WheelScreen(slices));
        }
    }

    private static List<Slice> collect(LocalPlayer player) {
        List<Slice> slices = new ArrayList<>();
        ItemStack quiver = QuiverEvents.findFilledQuiver(player);
        if (!quiver.isEmpty()) {
            QuiverContents contents = QuiverItem.contents(quiver);
            for (int i = 0; i < contents.entries().size(); i++) {
                QuiverContents.Entry entry = contents.entries().get(i);
                slices.add(new Slice(entry.arrow(), entry.arrow().getHoverName(), entry.count(), true,
                        i == contents.selected(),
                        () -> PacketDistributor.sendToServer(new SelectArrowPayload(entry.arrow()))));
            }
        }
        ItemStack bag = Equipment.carried(player, stack -> stack.is(ModItems.BOMB_BAG));
        if (CountedContainerItem.count(bag) > 0) {
            slices.add(gear(ModItems.BOMB.toStack(), CountedContainerItem.count(bag), Action.THROW_BOMB));
        }
        for (Action action : Action.values()) {
            if (action.element() != null) {
                ItemStack medallion = Equipment.carried(player,
                        stack -> MedallionItem.isCharged(stack, action.element()));
                if (!medallion.isEmpty()) {
                    slices.add(gear(medallion, 1, action));
                }
            }
        }
        return slices;
    }

    private static Slice gear(ItemStack icon, int count, Action action) {
        return new Slice(icon, icon.getHoverName(), count, false, ClientEvents.quickItem == action,
                () -> ClientEvents.quickItem = action);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        point(mouseX, mouseY);
        float opening = Mth.clamp((Util.getMillis() - openedAt) / OPENING_MILLIS, 0, 1);
        float scale = 1 - 0.25F * (1 - opening) * (1 - opening);
        graphics.fill(0, 0, width, height, (int) (0x50 * opening) << 24);
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2F, height / 2F, 0);
        graphics.pose().scale(scale, scale, 1);

        Rings.draw(graphics, 0, Mth.TWO_PI, 0, INNER - 4, HALF_GAP, CENTER_COLOR);
        float step = Mth.TWO_PI / slices.size();
        for (int i = 0; i < slices.size(); i++) {
            Slice slice = slices.get(i);
            float from = (i - 0.5F) * step;
            boolean pointed = i == hovered;
            float outer = pointed ? OUTER + 4 : OUTER;
            Rings.draw(graphics, from, from + step, INNER, outer, HALF_GAP,
                    pointed ? HOVER_COLOR : slice.arrow ? ARROW_COLOR : GEAR_COLOR);
            if (pointed || slice.chosen) {
                Rings.draw(graphics, from, from + step, outer + 1.5F, outer + 4, HALF_GAP,
                        pointed ? HOVER_RIM : CHOSEN_RIM);
            }
        }
        graphics.flush();
        for (int i = 0; i < slices.size(); i++) {
            Slice slice = slices.get(i);
            float middle = (INNER + OUTER) / 2;
            int x = Math.round(Mth.sin(i * step) * middle) - 8;
            int y = Math.round(-Mth.cos(i * step) * middle) - 8;
            // Numbers go below the icon, since they would hide most of an arrow.
            graphics.renderItem(slice.icon, x, slice.count > 1 ? y - 5 : y);
            if (slice.count > 1) {
                graphics.drawCenteredString(font, Integer.toString(slice.count), x + 8, y + 12, 0xFFFFFFFF);
            }
        }
        drawName(graphics);
        graphics.pose().popPose();
    }

    private void drawName(GuiGraphics graphics) {
        Slice slice = hovered < 0 ? null : slices.get(hovered);
        List<FormattedCharSequence> lines = font.split(slice == null ? title : slice.name, TEXT_WIDTH);
        int y = -lines.size() * font.lineHeight / 2;
        for (FormattedCharSequence line : lines) {
            graphics.drawCenteredString(font, line, 0, y, slice == null ? 0xFFAAB4DC : 0xFFFFFFFF);
            y += font.lineHeight;
        }
    }

    private void point(double mouseX, double mouseY) {
        double x = mouseX - width / 2.0;
        double y = mouseY - height / 2.0;
        int before = hovered;
        if (x * x + y * y < DEAD_ZONE * DEAD_ZONE) {
            hovered = -1;
        } else {
            hovered = Mth.floor(Mth.positiveModulo(Math.atan2(x, -y) / Mth.TWO_PI, 1) * slices.size() + 0.5)
                    % slices.size();
        }
        if (hovered != before && hovered >= 0) {
            minecraft.getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_SELECT_RECIPE, 1.6F, 0.25F));
            minecraft.getNarrator().sayNow(slices.get(hovered).name);
        }
    }

    private void pick() {
        onClose();
        if (hovered >= 0) {
            slices.get(hovered).pick.run();
        }
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (ClientEvents.WHEEL.matches(key, scanCode)) {
            pick();
            return true;
        }
        return super.keyReleased(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (ClientEvents.WHEEL.matchesMouse(button)) {
            pick();
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            pick();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    /** Screens normally stop the player in their tracks, which would be deadly in the middle of a fight. */
    @Override
    public void tick() {
        if (minecraft.player == null || !minecraft.player.isAlive()) {
            onClose();
            return;
        }
        var options = minecraft.options;
        for (KeyMapping key : List.of(options.keyUp, options.keyDown, options.keyLeft, options.keyRight,
                options.keyJump)) {
            if (key.getKey().getType() == InputConstants.Type.KEYSYM && !key.isUnbound()) {
                key.setDown(InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key.getKey().getValue()));
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
