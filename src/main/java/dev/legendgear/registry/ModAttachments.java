package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import dev.legendgear.player.SpiritFavor;
import dev.legendgear.player.Stamina;
import dev.legendgear.player.StarStats;
import dev.legendgear.player.Vessels;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, LegendGear.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<StarStats>> STAR_STATS =
            ATTACHMENTS.register("star_stats",
                    () -> AttachmentType.builder(StarStats::new).serialize(StarStats.CODEC).copyOnDeath().build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SpiritFavor>> SPIRIT_FAVOR =
            ATTACHMENTS.register("spirit_favor", () -> AttachmentType.builder(() -> new SpiritFavor())
                    .serialize(SpiritFavor.CODEC).copyOnDeath().build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Vessels>> VESSELS =
            ATTACHMENTS.register("vessels", () -> AttachmentType.builder(() -> new Vessels(0, 0))
                    .serialize(Vessels.CODEC).copyOnDeath().build());
    /** Not saved: everyone starts out rested. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Stamina>> STAMINA =
            ATTACHMENTS.register("stamina", () -> AttachmentType.builder(Stamina::new).build());

    /** Not saved: nobody logs in halfway through the air with open wings. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> GLIDING =
            ATTACHMENTS.register("gliding", () -> AttachmentType.builder(() -> false).build());

    private ModAttachments() {}
}
