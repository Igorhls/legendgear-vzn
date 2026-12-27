package dev.legendgear.network;

import dev.legendgear.LegendGear;
import dev.legendgear.compat.Equipment;
import dev.legendgear.event.GearEvents;
import dev.legendgear.event.GlideEvents;
import dev.legendgear.event.QuiverEvents;
import dev.legendgear.event.TitanBandEvents;
import dev.legendgear.item.BombBagItem;
import dev.legendgear.item.Element;
import dev.legendgear.item.IcarusWingsItem;
import dev.legendgear.item.MedallionItem;
import dev.legendgear.item.QuiverItem;
import dev.legendgear.player.Gliding;
import dev.legendgear.player.Stamina;
import dev.legendgear.registry.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Actions that start with a key press and so cannot be seen by the server. */
public final class ModNetwork {
    public enum Action {
        THROW_BOMB(null), THROW_EARTH(Element.EARTH), THROW_WIND(Element.WIND), THROW_FIRE(Element.FIRE),
        TOSS_CARRIED(null), FLAP(null), GLIDE(null), STOP_GLIDING(null);

        private final Element element;

        Action(Element element) {
            this.element = element;
        }

        /** The kind of medallion to throw, or null. */
        public Element element() {
            return element;
        }
    }

    /** Chooses which arrow in the quiver is shot next. */
    public record SelectArrowPayload(ItemStack arrow) implements CustomPacketPayload {
        public static final Type<SelectArrowPayload> TYPE = new Type<>(LegendGear.id("select_arrow"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SelectArrowPayload> CODEC =
                ItemStack.STREAM_CODEC.map(SelectArrowPayload::new, SelectArrowPayload::arrow);

        @Override
        public Type<SelectArrowPayload> type() {
            return TYPE;
        }
    }

    public record ActionPayload(Action action) implements CustomPacketPayload {
        public static final Type<ActionPayload> TYPE = new Type<>(LegendGear.id("action"));
        public static final StreamCodec<ByteBuf, ActionPayload> CODEC = ByteBufCodecs.idMapper(
                id -> Action.values()[Math.floorMod(id, Action.values().length)], Action::ordinal)
                .map(ActionPayload::new, ActionPayload::action);

        @Override
        public Type<ActionPayload> type() {
            return TYPE;
        }
    }

    /** Corrects what the client thinks its player has left. */
    public record StaminaPayload(float spent, boolean exhausted) implements CustomPacketPayload {
        public static final Type<StaminaPayload> TYPE = new Type<>(LegendGear.id("stamina"));
        public static final StreamCodec<ByteBuf, StaminaPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, StaminaPayload::spent, ByteBufCodecs.BOOL, StaminaPayload::exhausted,
                StaminaPayload::new);

        @Override
        public Type<StaminaPayload> type() {
            return TYPE;
        }
    }

    /** Says whether a player nearby, or the receiver, is gliding. */
    public record GlidePayload(int entity, boolean gliding) implements CustomPacketPayload {
        public static final Type<GlidePayload> TYPE = new Type<>(LegendGear.id("glide"));
        public static final StreamCodec<ByteBuf, GlidePayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, GlidePayload::entity, ByteBufCodecs.BOOL, GlidePayload::gliding,
                GlidePayload::new);

        @Override
        public Type<GlidePayload> type() {
            return TYPE;
        }
    }

    public static void sendStamina(ServerPlayer player) {
        Stamina stamina = Stamina.of(player);
        PacketDistributor.sendToPlayer(player, new StaminaPayload(stamina.spent(), stamina.isExhausted()));
    }

    private static final int BOMB_COOLDOWN = 5;
    private static final int MEDALLION_COOLDOWN = 20;

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("4").playToServer(ActionPayload.TYPE, ActionPayload.CODEC, ModNetwork::handle)
                .playToServer(SelectArrowPayload.TYPE, SelectArrowPayload.CODEC, ModNetwork::selectArrow)
                .playToClient(StaminaPayload.TYPE, StaminaPayload.CODEC, (payload, context) ->
                        Stamina.of(context.player()).correct(payload.spent, payload.exhausted))
                .playToClient(GlidePayload.TYPE, GlidePayload.CODEC, (payload, context) -> {
                    if (context.player().level().getEntity(payload.entity) instanceof Player player) {
                        Gliding.set(player, payload.gliding);
                    }
                });
    }

    private static void selectArrow(SelectArrowPayload payload, IPayloadContext context) {
        Player player = context.player();
        if (player.isAlive() && !player.isSpectator()) {
            QuiverItem.select(QuiverEvents.findFilledQuiver(player), payload.arrow);
        }
    }

    private static void handle(ActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        switch (payload.action) {
            case THROW_BOMB -> {
                ItemStack bag = Equipment.carried(player, stack -> stack.is(ModItems.BOMB_BAG));
                if (!bag.isEmpty() && !player.getCooldowns().isOnCooldown(bag.getItem())
                        && BombBagItem.throwFrom(bag, player)) {
                    player.getCooldowns().addCooldown(bag.getItem(), BOMB_COOLDOWN);
                }
            }
            case THROW_EARTH, THROW_WIND, THROW_FIRE -> {
                ItemStack medallion = Equipment.carried(player,
                        stack -> MedallionItem.isCharged(stack, payload.action.element));
                if (!medallion.isEmpty() && !player.getCooldowns().isOnCooldown(medallion.getItem())) {
                    player.getCooldowns().addCooldown(medallion.getItem(), MEDALLION_COOLDOWN);
                    MedallionItem.throwFrom(medallion, player);
                }
            }
            case TOSS_CARRIED -> {
                if (TitanBandEvents.canTossWithWornBand(player)) {
                    TitanBandEvents.toss(player);
                }
            }
            case GLIDE -> GlideEvents.request(player, true);
            case STOP_GLIDING -> GlideEvents.request(player, false);
            case FLAP -> {
                ItemStack wings = GearEvents.findWings(player);
                boolean flies = !wings.isEmpty() && !player.onGround() && (player.hasInfiniteMaterials()
                        || Stamina.of(player).spendLeniently(IcarusWingsItem.FLAP_COST, Stamina.max(player)));
                sendStamina(player);
                if (flies) {
                    player.resetFallDistance();
                    wings.hurtAndBreak(1, player, EquipmentSlot.CHEST);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP,
                            SoundSource.PLAYERS, 0.4F, 1.6F);
                }
            }
        }
    }

    private ModNetwork() {}
}
