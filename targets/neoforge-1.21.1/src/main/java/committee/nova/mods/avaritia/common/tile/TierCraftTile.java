package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.api.common.crafting.TierInput;
import committee.nova.mods.avaritia.api.utils.lang.Localizable;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TierCraftTile extends TierCraftBase {
    public TierCraftTile(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    void feedModeChanged() {
        invalidateCapabilities();
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        var contents = input.get(DataComponents.CONTAINER);
        if (contents != null) {
            input.get(DataComponents.MAX_STACK_SIZE);
            TierCraftInputs.restore(this, contents, input.get(DataComponents.CUSTOM_DATA));
        }
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Localizable.of("container." + tier.name).build();
    }

    @Override
    protected void enqueueSample(MinecraftServer server, TickTask task) {
        server.tell(task);
    }

    @Override
    protected @Nullable Craft match(ServerLevel level, List<ItemStack> snapshot) {
        var input = TierInput.of(tier.size, tier.size, snapshot, tier.size / 2);
        var recipe = level.getRecipeManager()
                .getRecipeFor(ModRecipeTypes.CRAFTING_TABLE_RECIPE.get(), input, level).map(holder -> holder.value()).orElse(null);
        if (recipe == null) return null;
        var result = recipe.assemble(input, level.registryAccess());
        return result.isEmpty() ? null : new Craft(result, recipe.getRemainingItems(input),
                input.width(), input.height(), input.left(), input.top());
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        redstonePowered = tag.contains("RedstonePowered") ? tag.getBoolean("RedstonePowered") : null;
        feed.load(tag.contains(TierCraftFeed.KEY) ? tag.getCompound(TierCraftFeed.KEY) : null);
        pending.clear();
        ContainerHelper.loadAllItems(tag.getCompound("PendingCraft"), pending, registries);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        if (redstonePowered != null) tag.putBoolean("RedstonePowered", redstonePowered);
        if (feed.unlocked()) tag.put(TierCraftFeed.KEY, feed.save());
        if (hasPending()) tag.put("PendingCraft", ContainerHelper.saveAllItems(new CompoundTag(), pending, registries));
    }
}
