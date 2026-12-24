package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.common.crafting.input.ExtremeSmithingRecipeInput;
import committee.nova.mods.avaritia.common.crafting.recipe.ExtremeSmithingRecipe;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModMenus;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2024/12/19 12:27
 * @Description:
 */
public class ExtremeSmithingMenu extends ItemCombinerMenu {
    public static final int TEMPLATE_SLOT = 0;
    public static final int BASE_SLOT = 1;
    public static final int RIGHT_ADDITION_SLOT = 2;
    public static final int TOP_ADDITION_SLOT = 3;
    public static final int BOTTOM_ADDITION_SLOT = 4;
    public static final int INPUT_SLOT_COUNT = 5;
    public static final int RESULT_SLOT = 5;

    private final Level level;
    private Object recipeSource;
    private final List<ExtremeSmithingRecipe> recipes;
    private final DataSlot hasRecipeError = DataSlot.standalone();

    public ExtremeSmithingMenu(int id, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(id, playerInventory, ContainerLevelAccess.NULL);
    }

    public ExtremeSmithingMenu(int pContainerId, Inventory pPlayerInventory, ContainerLevelAccess access) {
        this(pContainerId, pPlayerInventory, access, new ArrayList<>(findRecipes(pPlayerInventory.player.level())));
    }

    private ExtremeSmithingMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access,
                                List<ExtremeSmithingRecipe> recipes) {
        super(ModMenus.extreme_smithing_table.get(), containerId, playerInventory, access, createInputSlotDefinitions(recipes));
        this.level = playerInventory.player.level();
        this.recipes = recipes;
        this.recipeSource = currentSource();
        this.addDataSlot(this.hasRecipeError);
    }

    private static List<ExtremeSmithingRecipe> findRecipes(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return serverLevel.recipeAccess().getSynchronizedRecipes().getAllOfType(ModRecipeTypes.EXTREME_SMITHING_RECIPE.get())
                    .stream()
                    .map(RecipeHolder::value)
                    .toList();
        }

        // 客户端不直接读取配方；保持槽位开放，由服务端菜单执行同一配方校验。
        return List.of();
    }

    private static ItemCombinerMenuSlotDefinition createInputSlotDefinitions(List<ExtremeSmithingRecipe> recipes) {
        return ItemCombinerMenuSlotDefinition.create()
                .withSlot(TEMPLATE_SLOT, 31, 35, stack -> acceptsTemplate(recipes, stack))
                .withSlot(BASE_SLOT, 49, 35, stack -> acceptsBase(recipes, stack))
                .withSlot(RIGHT_ADDITION_SLOT, 67, 35, stack -> acceptsAddition(recipes, stack))
                .withSlot(TOP_ADDITION_SLOT, 49, 17, stack -> acceptsAddition(recipes, stack))
                .withSlot(BOTTOM_ADDITION_SLOT, 49, 53, stack -> acceptsAddition(recipes, stack))
                .withResultSlot(RESULT_SLOT, 121, 35)
                .build();
    }

    static boolean acceptsTemplate(List<ExtremeSmithingRecipe> recipes, ItemStack stack) {
        return recipes.isEmpty() || recipes.stream().anyMatch(recipe -> recipe.isTemplateIngredient(stack));
    }

    static boolean acceptsBase(List<ExtremeSmithingRecipe> recipes, ItemStack stack) {
        return recipes.isEmpty() || recipes.stream().anyMatch(recipe -> recipe.isBaseIngredient(stack));
    }

    static boolean acceptsAddition(List<ExtremeSmithingRecipe> recipes, ItemStack stack) {
        return recipes.isEmpty() || recipes.stream().anyMatch(recipe -> recipe.isAdditionIngredient(stack));
    }

    @Override
    protected boolean isValidBlock(@NotNull BlockState pState) {
        return pState.is(ModBlocks.extreme_smithing_table.get());
    }

    @Override
    public boolean stillValid(@NotNull Player pPlayer) {
        return true;
    }

    private Object currentSource() {
        return level instanceof ServerLevel serverLevel ? serverLevel.recipeAccess().getSynchronizedRecipes() : null;
    }

    // The slot predicates close over this list. Refresh it in place on datapack reload.
    private boolean refreshRecipes() {
        Object current = currentSource();
        if (current == recipeSource) return false;
        recipes.clear();
        recipes.addAll(findRecipes(level));
        recipeSource = current;
        slotsChanged(inputSlots);
        return true;
    }

    @Override
    public void broadcastChanges() {
        if (level != null) refreshRecipes();
        super.broadcastChanges();
    }

    @Override
    protected boolean mayPickup(Player player, boolean hasStack) {
        if (!(level instanceof ServerLevel)) return hasStack;
        ItemStack preview = resultSlots.getItem(0);
        if (!refreshRecipes()) createResult();
        return hasStack && !preview.isEmpty() && ItemStack.matches(preview, resultSlots.getItem(0));
    }

    @Override
    protected void onTake(@NotNull Player player, @NotNull ItemStack carried) {
        carried.onCraftedBy(player, carried.getCount());
        this.resultSlots.awardUsedRecipes(player, this.getRelevantItems());
        for (int slot = 0; slot < INPUT_SLOT_COUNT; slot++) {
            this.shrinkStackInSlot(slot);
        }
        this.access.execute((level, pos) -> level.levelEvent(1044, pos, 0));
    }

    private List<ItemStack> getRelevantItems() {
        return List.of(
                this.inputSlots.getItem(TEMPLATE_SLOT),
                this.inputSlots.getItem(BASE_SLOT),
                this.inputSlots.getItem(RIGHT_ADDITION_SLOT),
                this.inputSlots.getItem(TOP_ADDITION_SLOT),
                this.inputSlots.getItem(BOTTOM_ADDITION_SLOT)
        );
    }

    private ExtremeSmithingRecipeInput createRecipeInput() {
        return new ExtremeSmithingRecipeInput(
                this.inputSlots.getItem(TEMPLATE_SLOT),
                this.inputSlots.getItem(BASE_SLOT),
                this.inputSlots.getItem(RIGHT_ADDITION_SLOT),
                this.inputSlots.getItem(TOP_ADDITION_SLOT),
                this.inputSlots.getItem(BOTTOM_ADDITION_SLOT)
        );
    }

    private void shrinkStackInSlot(int slot) {
        ItemStack stack = this.inputSlots.getItem(slot);
        if (!stack.isEmpty()) {
            stack.shrink(1);
            this.inputSlots.setItem(slot, stack);
        }
    }

    @Override
    public void slotsChanged(@NotNull Container container) {
        super.slotsChanged(container);
        if (this.level instanceof ServerLevel) {
            boolean error = this.getSlot(TEMPLATE_SLOT).hasItem()
                    && this.getSlot(BASE_SLOT).hasItem()
                    && this.getSlot(RIGHT_ADDITION_SLOT).hasItem()
                    && this.getSlot(TOP_ADDITION_SLOT).hasItem()
                    && this.getSlot(BOTTOM_ADDITION_SLOT).hasItem()
                    && !this.getSlot(RESULT_SLOT).hasItem();
            this.hasRecipeError.set(error ? 1 : 0);
        }
    }

    @Override
    public void createResult() {
        ExtremeSmithingRecipeInput input = this.createRecipeInput();
        Optional<RecipeHolder<ExtremeSmithingRecipe>> foundRecipe;
        if (this.level instanceof ServerLevel serverLevel) {
            foundRecipe = serverLevel.recipeAccess().getSynchronizedRecipes().getFirstMatch(ModRecipeTypes.EXTREME_SMITHING_RECIPE.get(), input, serverLevel);
        } else {
            foundRecipe = Optional.empty();
        }

        foundRecipe.ifPresentOrElse(recipe -> {
            ItemStack result = recipe.value().assemble(input);
            this.resultSlots.setRecipeUsed(recipe);
            this.resultSlots.setItem(0, result);
        }, () -> {
            this.resultSlots.setRecipeUsed(null);
            this.resultSlots.setItem(0, ItemStack.EMPTY);
        });
    }

    @Override
    public boolean canTakeItemForPickAll(@NotNull ItemStack carried, @NotNull Slot target) {
        return target.container != this.resultSlots && super.canTakeItemForPickAll(carried, target);
    }

    @Override
    public boolean canMoveIntoInputSlots(@NotNull ItemStack stack) {
        return acceptsTemplate(this.recipes, stack)
                || acceptsBase(this.recipes, stack)
                || acceptsAddition(this.recipes, stack);
    }

    public boolean hasRecipeError() {
        return this.hasRecipeError.get() > 0;
    }
}
