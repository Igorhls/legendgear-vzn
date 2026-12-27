package dev.legendgear.block;

import dev.legendgear.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Keeps the single stack inside a clay jar or a sword pedestal. Dungeon jars only decide it when it is needed. */
public class HeldItemBlockEntity extends BlockEntity {
    private ItemStack item = ItemStack.EMPTY;
    @Nullable
    private ResourceKey<LootTable> lootTable;
    private long lootSeed;

    public HeldItemBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HELD_ITEM.get(), pos, state);
    }

    public ItemStack getItem() {
        if (lootTable != null && level instanceof ServerLevel serverLevel) {
            LootTable table = serverLevel.getServer().reloadableRegistries().getLootTable(lootTable);
            lootTable = null;
            LootParams params = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                    .create(LootContextParamSets.CHEST);
            item = table.getRandomItems(params, lootSeed).stream().findFirst().orElse(ItemStack.EMPTY);
            setChanged();
        }
        return item;
    }

    public void setLootTable(ResourceKey<LootTable> table, long seed) {
        lootTable = table;
        lootSeed = seed;
        setChanged();
    }

    public void setItem(ItemStack stack) {
        lootTable = null;
        item = stack;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!item.isEmpty()) {
            tag.put("item", item.save(registries));
        }
        if (lootTable != null) {
            tag.putString("loot_table", lootTable.location().toString());
            tag.putLong("loot_seed", lootSeed);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        item = ItemStack.parseOptional(registries, tag.getCompound("item"));
        ResourceLocation table = ResourceLocation.tryParse(tag.getString("loot_table"));
        lootTable = tag.contains("loot_table") && table != null
                ? ResourceKey.create(Registries.LOOT_TABLE, table) : null;
        lootSeed = tag.getLong("loot_seed");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        // Clients would only learn what the jar is going to hold.
        tag.remove("loot_table");
        tag.remove("loot_seed");
        // Clients ignore an empty tag, and would keep showing an item that was taken.
        if (!tag.contains("item")) {
            tag.put("item", new CompoundTag());
        }
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
