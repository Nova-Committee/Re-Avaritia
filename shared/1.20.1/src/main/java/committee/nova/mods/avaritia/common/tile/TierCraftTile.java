package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.api.util.lang.Localizable;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TierCraftTile extends TierCraftAutomation {
    public TierCraftTile(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public void restoreFromItem(ItemStack stack) {
        TierCraftInputs.restore(this, stack);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Localizable.of("block.avaritia." + tier.name).build();
    }

    @Override
    protected void enqueueSample(MinecraftServer server, TickTask task) {
        server.tell(task);
    }

    @Override
    protected @Nullable Craft match(ServerLevel level, List<ItemStack> snapshot) {
        var input = new SimpleContainer(snapshot.toArray(ItemStack[]::new));
        var recipe = level.getRecipeManager()
                .getRecipeFor(ModRecipeTypes.CRAFTING_TABLE_RECIPE.get(), input, level).orElse(null);
        if (recipe == null) return null;
        var result = recipe.assemble(input, level.registryAccess());
        return result.isEmpty() ? null : new Craft(result, recipe.getRemainingItems(input),
                tier.size, tier.size, 0, 0);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        redstonePowered = tag.contains("RedstonePowered") ? tag.getBoolean("RedstonePowered") : null;
        feed.load(tag.contains(TierCraftFeed.KEY) ? tag.getCompound(TierCraftFeed.KEY) : null);
        pending.clear();
        ContainerHelper.loadAllItems(tag.getCompound("PendingCraft"), pending);
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        if (redstonePowered != null) tag.putBoolean("RedstonePowered", redstonePowered);
        if (feed.configured()) tag.put(TierCraftFeed.KEY, feed.save());
        if (hasPending()) tag.put("PendingCraft", ContainerHelper.saveAllItems(new CompoundTag(), pending));
    }
}
