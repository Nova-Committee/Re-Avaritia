package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.api.common.crafting.ICompressorRecipe;
import committee.nova.mods.avaritia.api.common.crafting.ShapelessCraftingInput;
import committee.nova.mods.avaritia.api.common.inventory.OnContentsChangedFunction;
import committee.nova.mods.avaritia.api.common.tile.BaseInventoryTileEntity;
import committee.nova.mods.avaritia.api.common.wrapper.ItemStackWrapper;
import committee.nova.mods.avaritia.api.iface.ITileIO;
import committee.nova.mods.avaritia.api.utils.ItemUtils;
import committee.nova.mods.avaritia.api.utils.lang.Localizable;
import committee.nova.mods.avaritia.common.block.compressor.NeutronCompressorBlock;
import committee.nova.mods.avaritia.common.menu.CompressorMenuData;
import committee.nova.mods.avaritia.common.menu.NeutronCompressorMenu;
import committee.nova.mods.avaritia.common.net.ClientPacketProxy;
import committee.nova.mods.avaritia.util.CompressorRecipeEpoch;
import committee.nova.mods.avaritia.core.io.SideConfiguration;
import committee.nova.mods.avaritia.core.io.TileIOHandler;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import committee.nova.mods.avaritia.init.registry.ModTileEntities;
import committee.nova.mods.avaritia.init.registry.enums.CompressorTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Description:
 * Author: cnlimiter
 * Date: 2022/4/2 17:39
 * Version: 1.0
 */
public class NeutronCompressorTile extends BaseInventoryTileEntity implements WorldlyContainer, ITileIO {
    // 面配置系统
    private SideConfiguration sideConfig = new SideConfiguration();
    // 主动IO操作计时器
    private int activeIOtick = 0;
    private static final int ACTIVE_IO_INTERVAL = 20; // 每秒执行一次主动IO
    // IO处理器
    private final TileIOHandler ioHandler = new TileIOHandler(this, NeutronCompressorBlock.FACING);

    private final ItemStackWrapper inventory;
    private final ItemStackWrapper recipeInventory;
    private final ContainerData data = new CompressorMenuData(this::getProgress, this::getMaterialCount,
            this::getMaterialsRequired, this::getTimeRequired, this::isRecipeLocked);
    private ICompressorRecipe recipe;
    private long recipeEpoch = -1;
    private boolean recipeDirty = true;
    private ItemStack materialStack = ItemStack.EMPTY;
    private static final int MATERIAL_IDLE_GRACE = 40;
    private static final int WORLD_SYNC_COOLDOWN = 40;
    private long materialIdleSince = -1;
    private long lastWorldSync = -1;
    private boolean pendingWorldSync;
    private int materialCount;
    private int progress;
    private boolean recipeLocked = false;
    private ICompressorRecipe lockedRecipe = null;
    private CompressorTier tier;

    public NeutronCompressorTile(BlockPos pos, BlockState state) {
        super(ModTileEntities.neutron_compressor_tile.get(), pos, state);
        this.inventory = createInventoryHandler((slot) -> this.setChanged());
        this.inventory.setCanInsert((slot, stack) -> slot == 1 && acceptsMaterial(stack));
        this.recipeInventory = ItemStackWrapper.create(1);
        if (state.is(ModBlocks.neutron_compressor.get())) {
            tier = CompressorTier.DEFAULT;
        } else if (state.is(ModBlocks.dense_neutron_compressor.get())) {
            tier = CompressorTier.DENSE;
        } else if (state.is(ModBlocks.denser_neutron_compressor.get())) {
            tier = CompressorTier.DENSER;
        } else if (state.is(ModBlocks.densest_neutron_compressor.get())) {
            tier = CompressorTier.DENSEST;
        }
    }

    public static ItemStackWrapper createInventoryHandler() {
        return createInventoryHandler(null);
    }

    public static ItemStackWrapper createInventoryHandler(OnContentsChangedFunction onContentsChanged) {
        return ItemStackWrapper.create(2, onContentsChanged, builder -> {
            builder.setOutputSlots(0);
            builder.setCanExtract((slot) -> slot == 1 || slot == 0);
        });
    }

    public static void tick(Level level, BlockPos pos, BlockState state, NeutronCompressorTile tile) {
        if (!(level instanceof ServerLevel)) return;

        if (++tile.activeIOtick >= ACTIVE_IO_INTERVAL) {
            tile.activeIOtick = 0;
            tile.ioHandler.handleActiveIO();
        }
        var input = tile.inventory.getStackInSlot(1);
        boolean hadInput = !input.isEmpty();
        tile.tickProduction(level, input);
        tile.tickMaterialSync(level.getGameTime(), hadInput);
    }

    private void tickProduction(Level level, ItemStack input) {
        if (!input.isEmpty() && !hasBoundMaterial()) {
            setMaterialStack(input);
        }

        var recipe = getActiveRecipe();
        if (recipe == null) return;
        int required = Mth.ceil((double) recipe.getInputCount() * tier.inputAmplifier);
        if (!input.isEmpty() && materialCount < required && recipe.getInput().test(input)) {
            int consumed = Math.min(input.getCount(), required - materialCount);
            input.shrink(consumed);
            materialCount += consumed;
            setChanged();
        }
        if (materialCount < required) return;

        int duration = Mth.ceil((double) recipe.getTimeCost() * tier.timeAmplifier);
        if (progress < duration) {
            progress++;
            setChanged();
        }
        if (progress < duration) return;

        var output = inventory.getStackInSlot(0);
        var inputForRecipe = toCraftingInput();
        var baseResult = recipe.assemble(inputForRecipe, level.registryAccess());
        var result = baseResult.copyWithCount(baseResult.getCount() * tier.outputAmplifier);
        if (ItemUtils.canCombineStacks(result, output)) {
            finishRecipe(result, required);
        }
    }

    private void finishRecipe(ItemStack result, int required) {
        updateResult(result);
        finishCycle(required);
    }

    private void finishCycle(int required) {
        progress = 0;
        materialCount -= required;
        setChanged();
    }

    private void setMaterialStack(ItemStack stack) {
        if (ItemStack.isSameItemSameComponents(materialStack, stack)) return;
        materialStack = stack.copyWithCount(1);
        recipeDirty = true;
        pendingWorldSync = true;
        setChanged();
    }

    private void tickMaterialSync(long gameTime, boolean hadInput) {
        // The Infinity Clock can run production many times at this same game time.
        long idleSince = -1;
        if (!recipeLocked && materialCount == 0 && !materialStack.isEmpty() && inventory.getStackInSlot(1).isEmpty()) {
            idleSince = hadInput || materialIdleSince < 0 || materialIdleSince > gameTime ? gameTime : materialIdleSince;
            if (gameTime - idleSince >= MATERIAL_IDLE_GRACE) {
                setMaterialStack(ItemStack.EMPTY);
                idleSince = -1;
            }
        }
        if (materialIdleSince != idleSince) {
            materialIdleSince = idleSince;
            setChanged();
        }
        if (gameTime < lastWorldSync) lastWorldSync = -1;
        if (pendingWorldSync && (lastWorldSync < 0 || gameTime - lastWorldSync >= WORLD_SYNC_COOLDOWN)) {
            setChangedAndDispatch();
        }
    }

    @Override
    public void setChangedAndDispatch() {
        if (level instanceof ServerLevel) {
            lastWorldSync = level.getGameTime();
            pendingWorldSync = false;
        }
        super.setChangedAndDispatch();
    }

    @Override
    public @NotNull ItemStackWrapper getInventory() {
        return this.inventory;
    }

    @Override
    protected void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.materialCount = input.getIntOr("MaterialCount", 0);
        ItemStack loadedMaterial = input.read("MaterialStack", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.progress = input.getIntOr("Progress", 0);
        boolean loadedLock = input.getBooleanOr("RecipeLocked", false);
        input.read("SideConfig", CompoundTag.CODEC).ifPresent(tag -> this.sideConfig = SideConfiguration.fromNBT(tag));
        if (!ItemStack.isSameItemSameComponents(materialStack, loadedMaterial) || recipeLocked != loadedLock) {
            lockedRecipe = null;
            recipeDirty = true;
        }
        materialStack = loadedMaterial;
        recipeLocked = loadedLock;
        materialIdleSince = input.getLongOr("MaterialIdleSince", -1L);
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("MaterialCount", this.materialCount);
        output.store("MaterialStack", ItemStack.OPTIONAL_CODEC, this.materialStack);
        output.putInt("Progress", this.progress);
        output.putBoolean("RecipeLocked", this.recipeLocked);
        if (materialIdleSince >= 0) output.putLong("MaterialIdleSince", materialIdleSince);
        output.store("SideConfig", CompoundTag.CODEC, sideConfig.toNBT());
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Localizable.of("block.avaritia." + tier.name).build();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int windowId, @NotNull Inventory playerInventory) {
        return new NeutronCompressorMenu(windowId, playerInventory, this.inventory, this.getBlockPos(), this.data);
    }

    public CompressorTier getTier() {
        return tier;
    }

    public void setTier(CompressorTier tier) {
        this.tier = tier;
    }

    public ItemStack getMaterialStack() {
        return this.materialStack;
    }

    public boolean hasMaterialStack() {
        return !this.materialStack.isEmpty();
    }

    public int getMaterialCount() {
        return this.materialCount;
    }

    public boolean hasRecipe() {
        return getActiveRecipe() != null;
    }

    public ICompressorRecipe getActiveRecipe() {
        if (level == null) return null;
        long epoch = CompressorRecipeEpoch.current(level.isClientSide());
        if (recipeDirty || recipeEpoch != epoch) {
            if (recipeEpoch != epoch) lockedRecipe = null;
            recipeEpoch = epoch;
            recipeDirty = false;
            recipeInventory.setStackInSlot(0, materialStack);
            recipe = resolveRecipe();
            if (recipeLocked && lockedRecipe == null) lockedRecipe = recipe;
        }
        return recipe;
    }

    private ICompressorRecipe resolveRecipe() {
        if (materialStack.isEmpty()) return null;
        if (recipeLocked && lockedRecipe != null) {
            return lockedRecipe.getInput().test(materialStack) ? lockedRecipe : null;
        }
        if (level.isClientSide()) return ClientPacketProxy.compressorRecipe.apply(toCraftingInput(), level);
        return findRecipe(level, toCraftingInput());
    }

    private CraftingInput toCraftingInput() {
        return this.recipeInventory.toShapelessCraftingInput();
    }

    public int getMaterialsRequired() {
        var active = getActiveRecipe();
        return active == null ? 0 : Mth.ceil((double) active.getInputCount() * tier.inputAmplifier);
    }

    public int getTimeRequired() {
        var active = getActiveRecipe();
        return active == null ? 0 : Mth.ceil((double) active.getTimeCost() * tier.timeAmplifier);
    }

    public int getProgress() {
        return this.progress;
    }

    public boolean isRecipeLocked() {
        return this.recipeLocked;
    }

    public void setRecipeLock(boolean locked, ICompressorRecipe recipe) {
        boolean changed = this.recipeLocked != locked;
        this.recipeLocked = locked;
        this.recipeDirty = true;
        this.lockedRecipe = locked ? recipe : null;
        if (changed) {
            materialIdleSince = -1;
            setChangedAndDispatch();
        }
    }

    public ICompressorRecipe getLockedRecipe() {
        if (recipeLocked) getActiveRecipe();
        return this.lockedRecipe;
    }

    public void clearMaterials() {
        if (!recipeLocked) setMaterialStack(ItemStack.EMPTY);
        this.materialCount = 0;
        this.progress = 0;
        materialIdleSince = -1;
        setChangedAndDispatch();
    }

    public boolean canEjectMaterials() {
        var active = getActiveRecipe();
        return materialCount > 0 && (active == null || materialCount < getMaterialsRequired());
    }

    private void updateResult(ItemStack stack) {
        var result = this.inventory.getStackInSlot(0);

        if (result.isEmpty()) {
            this.inventory.setStackInSlot(0, stack);
        } else {
            this.inventory.setStackInSlot(0, ItemUtils.grow(result, stack.getCount()));
        }
    }


    // 从别的容器输入到本容器的验证
    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        if (slot == 1) { // 输入槽
            return canInsertItem(stack);
        }
        return false; // 默认不允许放置
    }

    // IO接口实现方法
    /**
     * 获取方块配置
     */
    @Override
    public SideConfiguration getSideConfiguration() {
        return this.sideConfig;
    }

    @Override
    public void setSideConfiguration(SideConfiguration config) {
        this.sideConfig = config;
        this.setChangedAndDispatch();

        // 同步给客户端
        if (!this.level.isClientSide()) {
            NetworkHandler.sendSideConfigSync(this.worldPosition, config);
        }
    }


    @Override
    public void cycleSideModeForNeutronCollector(Direction direction) {
        SideConfiguration.SideMode current = sideConfig.getSideMode(direction);
        SideConfiguration.SideMode nextMode;

        if (current == SideConfiguration.SideMode.OFF) {
            nextMode = SideConfiguration.SideMode.PASSIVE_MIXIN;
        } else if (current == SideConfiguration.SideMode.PASSIVE_MIXIN) {
            nextMode = SideConfiguration.SideMode.ACTIVE_INPUT;
        } else if (current == SideConfiguration.SideMode.ACTIVE_INPUT) {
            nextMode = SideConfiguration.SideMode.ACTIVE_OUTPUT;
        } else if (current == SideConfiguration.SideMode.ACTIVE_OUTPUT) {
            nextMode = SideConfiguration.SideMode.ACTIVE_MIXIN;
        } else {
            // 默认从PASSIVE_OUTPUT开始
            nextMode = SideConfiguration.SideMode.OFF;
        }

        sideConfig.setSideMode(direction, nextMode);
        this.setChangedAndDispatch();

        // 同步给客户端
        if (!this.level.isClientSide()) {
            NetworkHandler.sendSideConfigSync(this.worldPosition, sideConfig);
        }
    }

    @Override
    public void setIOChange() {
        this.setChangedAndDispatch();
    }

    @Override
    public void extractFromHandler(ResourceHandler<ItemResource> externalHandler, Direction fromSide) {
        var inputSlot = this.inventory.getStackInSlot(1);

        for (int i = 0; i < externalHandler.size(); i++) {
            ItemResource resource = externalHandler.getResource(i);
            if (resource.isEmpty()) continue;

            ItemStack stack = resource.toStack(externalHandler.getAmountAsInt(i));
            if (stack.isEmpty()) continue;

            // 先检查当前输入槽是否与待插入物品一致
            if (!inputSlot.isEmpty() && !ItemUtils.areStacksSameType(stack, inputSlot)) {
                continue;
            }

            // 检查输入物品是否在配方中
            if (!canInsertItem(stack)) continue;

            // 检查是否与当前材料类型匹配
            if (!acceptsMaterial(stack)) {
                continue;
            }

            ICompressorRecipe activeRecipe = hasBoundMaterial() ? getActiveRecipe() : null;
            if (hasBoundMaterial() && activeRecipe == null) {
                continue;
            }

            // 计算可转移的数量
            int maxTransfer = Math.min(stack.getCount(), 64); // 每次最多转移64个
            int spaceInInput = activeRecipe == null ? 64 : (int) (activeRecipe.getInputCount() * this.tier.inputAmplifier - materialCount);

            int inputCount = inputSlot.isEmpty() ? 64 : inputSlot.getMaxStackSize() - inputSlot.getCount();

            if (spaceInInput + inputCount <= 0) break;

            int transferAmount = Math.min(maxTransfer, spaceInInput + inputCount);
            ItemStack extractedStack;
            try (var tx = Transaction.openRoot()) {
                int extracted = externalHandler.extract(i, resource, transferAmount, tx);
                if (extracted <= 0) {
                    continue;
                }
                tx.commit();
                extractedStack = resource.toStack(extracted);
            }

            if (!extractedStack.isEmpty()) {
                // 将物品放入输入槽
                if (inputSlot.isEmpty()) {
                    this.inventory.setStackInSlot(1, extractedStack.copy());
                } else {
                    inputSlot.grow(extractedStack.getCount());
                }
                this.setChanged();
                break;
            }
        }
    }

    /**
     * 向外部物品处理器插入物品
     */
    @Override
    public void insertToHandler(ResourceHandler<ItemResource> externalHandler, Direction toSide) {
        // 检查输出槽是否有物品
        var outputSlot = this.inventory.getStackInSlot(0);
        if (outputSlot.isEmpty()) return;

        try (var tx = Transaction.openRoot()) {
            int transferred = externalHandler.insert(ItemResource.of(outputSlot), outputSlot.getCount(), tx);
            if (transferred <= 0) {
                return;
            }
            outputSlot.shrink(transferred);
            tx.commit();
            this.setChanged();
        }
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction direction) {
        var relativeSide = ioHandler.getRelativeDirectionFromAbsolute(direction, getBlockState().getValue(NeutronCompressorBlock.FACING));
        var mode = sideConfig.getSideMode(relativeSide);
        if (mode.canInput() && mode.canOutput()) {
            return new int[]{1, 0};
        } else if (mode.canInput()) {
            return new int[]{1};
        } else if (mode.canOutput()) {
            return new int[]{0};
        } else return new int[0];
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction direction) {
        if (stack.isEmpty()) {
            return false;
        }
        if (index == 1 && ioHandler.shouldAllowPassiveIO(direction)) { //input
            var inputSlot = inventory.getStackInSlot(1);
            if (!acceptsMaterial(stack)) return false;
            return inputSlot.isEmpty() || (ItemUtils.areStacksSameType(stack, inputSlot) && canInsertItem(stack));
        }
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, @NotNull ItemStack stack, @NotNull Direction direction) {
        return index == 0 && ioHandler.shouldAllowPassiveIO(direction);
    }

    @Override
    public int getContainerSize() {
        return this.getInventory().getSlots();
    }

    @Override
    public boolean isEmpty() {
        return this.getInventory().getStacks().isEmpty();
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        if (slot == 0) {
            return this.getInventory().toRecipeInventory().getItem(0);
        } else {
            return this.getInventory().toRecipeInventory().getItem(1);
        }
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        if (slot == 0) {
            return this.getInventory().toRecipeInventory().removeItem(0, amount);
        } else if (slot == 1) {
            return this.getInventory().toRecipeInventory().removeItem(1, amount);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        if (slot == 0) {
            return this.getInventory().toRecipeInventory().removeItemNoUpdate(0);
        } else if (slot == 1) {
            return this.getInventory().toRecipeInventory().removeItemNoUpdate(1);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        if (slot == 0) {
            this.getInventory().toRecipeInventory().setItem(0, stack);
        } else if (slot == 1) {
            this.getInventory().toRecipeInventory().setItem(1, stack);
        }
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        BlockPos blockPos = this.getBlockPos();
        return player.distanceToSqr(blockPos.getX() + 0.5D,
                blockPos.getY() + 0.5D, blockPos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {

    }

    public boolean canInsertItem(ItemStack stack) {
        if (!acceptsMaterial(stack)) return false;
        var active = getActiveRecipe();
        if (active != null && ItemStack.isSameItemSameComponents(stack, materialStack)) return doesItemMatchRecipeIngredient(stack, active);
        if (this.recipeLocked && this.lockedRecipe != null) {
            return doesItemMatchRecipeIngredient(stack, this.lockedRecipe);
        } else {
            var compressorRecipe = findRecipe(level, new ShapelessCraftingInput(List.of(stack)));
            return doesItemMatchRecipeIngredient(stack, compressorRecipe);
        }
    }

    private static ICompressorRecipe findRecipe(Level level, CraftingInput input) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return serverLevel.recipeAccess()
                .getRecipeFor(ModRecipeTypes.COMPRESSOR_RECIPE.get(), input, level)
                .map(RecipeHolder::value)
                .orElse(null);
    }

    private boolean doesItemMatchRecipeIngredient(ItemStack stack, ICompressorRecipe recipe) {
        if (recipe == null) return false;
        Ingredient ingredient = recipe.getInput();
        return ingredient.test(stack);
    }

    private boolean hasBoundMaterial() {
        return !materialStack.isEmpty() && (materialCount > 0 || recipeLocked);
    }

    private boolean acceptsMaterial(ItemStack stack) {
        if (!hasBoundMaterial()) return true;

        var active = getActiveRecipe();
        if (active != null) return doesItemMatchRecipeIngredient(stack, active);

        return ItemStack.isSameItemSameComponents(stack, materialStack);
    }
}
