package committee.nova.mods.avaritia.common.tile;

import com.mojang.serialization.Codec;
import committee.nova.mods.avaritia.api.common.crafting.TierInput;
import committee.nova.mods.avaritia.api.utils.lang.Localizable;
import committee.nova.mods.avaritia.common.menu.TierCraftMenu;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
    protected void applyImplicitComponents(DataComponentGetter input) {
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
        server.schedule(task);
    }

    @Override
    protected @Nullable Craft match(ServerLevel level, List<ItemStack> snapshot) {
        var input = TierInput.of(tier.size, tier.size, snapshot, tier.size / 2);
        var recipe = level.recipeAccess()
                .getRecipeFor(ModRecipeTypes.CRAFTING_TABLE_RECIPE.get(), input, level).orElse(null);
        if (recipe == null) return null;
        var result = TierCraftMenu.assembleRecipe(level, recipe, input);
        return result.isEmpty() ? null : new Craft(result, recipe.value().getRemainingItems(input),
                input.width(), input.height(), input.left(), input.top());
    }

    @Override
    protected void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        redstonePowered = input.read("RedstonePowered", Codec.BOOL).orElse(null);
        feed.load(input.read(TierCraftFeed.KEY, CompoundTag.CODEC).orElse(null));
        pending.clear();
        input.child("PendingCraft").ifPresent(child -> ContainerHelper.loadAllItems(child, pending));
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        if (redstonePowered != null) output.putBoolean("RedstonePowered", redstonePowered);
        if (feed.unlocked()) output.store(TierCraftFeed.KEY, CompoundTag.CODEC, feed.save());
        if (hasPending()) ContainerHelper.saveAllItems(output.child("PendingCraft"), pending);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        beforeRemoval();
        super.preRemoveSideEffects(pos, state);
    }
}
