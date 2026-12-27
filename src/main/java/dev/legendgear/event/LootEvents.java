package dev.legendgear.event;

import dev.legendgear.Config;
import dev.legendgear.LegendGear;
import dev.legendgear.item.EmeraldFragmentItem;
import dev.legendgear.player.StarStats;
import dev.legendgear.registry.ModAttachments;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModSounds;
import dev.legendgear.registry.ModTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Hearts follow the LegendGear 1 loot rolls; emeralds follow the experience-based LegendGear 2 rules. */
@EventBusSubscriber(modid = LegendGear.MOD_ID)
public final class LootEvents {
    private static final int MIN_XP_FOR_EMERALDS = 3;
    private static final float EMERALDS_PER_XP = 0.5F;
    private static final float GUARANTEED_RATIO = 0.75F;
    private static final int GRASS_DROP_ROLL = 6;
    private static final float HEART_HEALING = 2.0F;

    @SubscribeEvent
    static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!event.isRecentlyHit() || victim instanceof Player || !(victim.level() instanceof ServerLevel level)) {
            return;
        }
        Player killer = event.getSource().getEntity() instanceof Player player ? player : null;
        int xp = victim.getExperienceReward(level, killer);

        if (Config.ENABLE_HEART_DROPS.get()) {
            for (int i = scale(rollHearts(victim, xp, level.random), Config.HEART_DROP_RATE.get(), level.random);
                    i > 0; i--) {
                drop(event, ModItems.RECOVERY_HEART.toStack());
            }
        }
        if (Config.ENABLE_EMERALD_DROPS.get() && killer != null) {
            int looting = enchantmentLevel(level, Enchantments.LOOTING, killer.getMainHandItem());
            int shards = scale(computeEmeralds(xp, looting, level.random), Config.EMERALD_DROP_RATE.get(),
                    level.random);
            if (shards > 0) {
                StarStats stats = killer.getData(ModAttachments.STAR_STATS);
                stats.recordKill(killer.getBlockX(), killer.getBlockZ());
                if (stats.spendMobEmerald()) {
                    drop(event, toEmeraldStack(shards));
                }
            }
        }
    }

    @SubscribeEvent
    static void onBlockDrops(BlockDropsEvent event) {
        if (!Config.ENABLE_EMERALD_DROPS.get() || !(event.getBreaker() instanceof Player player)
                || !event.getState().is(ModTags.DROPS_EMERALD_SHARDS)
                || event.getTool().canPerformAction(ItemAbilities.SHEARS_DIG)) {
            return;
        }
        ServerLevel level = event.getLevel();
        StarStats stats = player.getData(ModAttachments.STAR_STATS);
        int fortune = enchantmentLevel(level, Enchantments.FORTUNE, event.getTool());
        double chance = Config.EMERALD_DROP_RATE.get() / Math.max(1, GRASS_DROP_ROLL - fortune);
        if (stats.hasGrassEmeralds() && level.random.nextDouble() < chance) {
            stats.spendGrassEmerald();
            ItemEntity shard = new ItemEntity(level, event.getPos().getX() + 0.5, event.getPos().getY() + 0.5,
                    event.getPos().getZ() + 0.5, ModItems.EMERALD_SHARD.toStack());
            shard.setDefaultPickUpDelay();
            event.getDrops().add(shard);
        }
    }

    /** Hearts never enter the inventory: touching one heals the player on the spot. */
    @SubscribeEvent
    static void onPickupHeart(ItemEntityPickupEvent.Pre event) {
        ItemEntity entity = event.getItemEntity();
        Player player = event.getPlayer();
        if (player.level().isClientSide || entity.hasPickUpDelay() || !entity.getItem().is(ModItems.RECOVERY_HEART)) {
            return;
        }
        event.setCanPickup(TriState.FALSE);
        int count = entity.getItem().getCount();
        player.heal(count * HEART_HEALING);
        playSound(player, ModSounds.HEART.get());
        player.take(entity, count);
        entity.discard();
    }

    @SubscribeEvent
    static void onPickedUp(ItemEntityPickupEvent.Post event) {
        ItemStack stack = event.getOriginalStack();
        if (stack.is(ModItems.EMERALD_SHARD)) {
            playSound(event.getPlayer(), ModSounds.EMERALD_SMALL.get());
        } else if (stack.is(ModItems.EMERALD_PIECE)) {
            playSound(event.getPlayer(), ModSounds.EMERALD_MEDIUM.get());
        } else if (stack.is(Items.EMERALD)) {
            playSound(event.getPlayer(), ModSounds.EMERALD_LARGE.get());
        }
    }

    /** Fractions become a chance of one more, so that small amounts still add up to the right average. */
    public static int scale(int amount, double rate, RandomSource random) {
        return (int) (amount * rate + random.nextDouble());
    }

    private static int rollHearts(LivingEntity victim, int xp, RandomSource random) {
        if (victim.getType().is(ModTags.ELITE_LOOT) || victim instanceof Creeper creeper && creeper.isPowered()) {
            int roll = random.nextInt(10);
            return roll < 2 ? 3 : roll < 5 ? 1 : 0;
        }
        return random.nextInt(xp >= 5 ? 5 : 15) < 2 ? 1 : 0;
    }

    /** Value of the emerald drop for a kill, measured in shards. */
    private static int computeEmeralds(int xp, int looting, RandomSource random) {
        if (xp < MIN_XP_FOR_EMERALDS) {
            return 0;
        }
        float amount = xp * EMERALDS_PER_XP;
        int guaranteed = (int) (amount * GUARANTEED_RATIO);
        int extra = (int) (amount + random.nextFloat() - guaranteed) + (int) (amount * looting / 2);
        return guaranteed + (extra > 0 ? random.nextInt(extra) : 0);
    }

    /** Large drops are rounded down to a single stack of the biggest denomination that fits. */
    private static ItemStack toEmeraldStack(int shards) {
        int rate = EmeraldFragmentItem.EXCHANGE_RATE;
        if (shards > rate * rate) {
            return new ItemStack(Items.EMERALD, Math.min(64, shards / (rate * rate)));
        }
        return shards > rate ? ModItems.EMERALD_PIECE.toStack(shards / rate) : ModItems.EMERALD_SHARD.toStack(shards);
    }

    private static int enchantmentLevel(ServerLevel level, ResourceKey<Enchantment> key, ItemStack tool) {
        return EnchantmentHelper.getItemEnchantmentLevel(
                level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), tool);
    }

    private static void drop(LivingDropsEvent event, ItemStack stack) {
        LivingEntity victim = event.getEntity();
        ItemEntity entity = new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(), stack);
        entity.setDefaultPickUpDelay();
        event.getDrops().add(entity);
    }

    private static void playSound(Player player, SoundEvent sound) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.5F, 1.0F);
    }

    private LootEvents() {}
}
