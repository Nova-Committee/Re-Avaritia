package committee.nova.mods.avaritia.common.tile;

import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import committee.nova.mods.avaritia.common.item.resources.MatterClusterItem;
import committee.nova.mods.avaritia.api.common.crafting.ICompressorRecipe;
import committee.nova.mods.avaritia.api.common.tile.BaseInventoryTileEntity;
import committee.nova.mods.avaritia.api.common.wrapper.ItemStackWrapper;
import committee.nova.mods.avaritia.api.iface.ITileIO;
import committee.nova.mods.avaritia.api.util.ItemUtils;
import committee.nova.mods.avaritia.api.util.lang.Localizable;
import committee.nova.mods.avaritia.common.block.compressor.NeutronCompressorBlock;
import committee.nova.mods.avaritia.common.menu.CompressorMenuData;
import committee.nova.mods.avaritia.common.menu.NeutronCompressorMenu;
import committee.nova.mods.avaritia.util.CompressorRecipeEpoch;
import committee.nova.mods.avaritia.core.io.CompressorSidedItemHandler;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import committee.nova.mods.avaritia.api.common.wrapper.ItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/2 17:39
 * Version: 1.0
 */
public class NeutronCompressorTile extends BaseInventoryTileEntity implements ITileIO {
    // 面配置系统
    private SideConfiguration sideConfig = new SideConfiguration();
    // 主动IO操作计时器
    private int activeIOtick = 0;
    private static final int ACTIVE_IO_INTERVAL = 20; // 每秒执行一次主动IO
    // IO处理器
    private final TileIOHandler ioHandler = new TileIOHandler(this, NeutronCompressorBlock.FACING);

    private final Map<Direction, ItemHandler> sidedInventory = new EnumMap<>(Direction.class);
    private final ItemStackWrapper inventory;
    private final ItemStackWrapper recipeInventory;
    private final CompressorInput queue = new CompressorInput(this, ItemStack::isSameItemSameComponents);
    private final ContainerData data = new CompressorMenuData(this::getProgress, this::getMaterialCount,
            this::getMaterialsRequired, this::getTimeRequired, this::isRecipeLocked, queue::count);
    private ICompressorRecipe recipe;
    private Object syncedRecipes;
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
        this.inventory = createInventoryHandler(slot -> this.setChanged());
        this.inventory.setCanInsert((slot, stack) -> slot == 1 && canInsertItem(stack));
        this.recipeInventory = ItemStackWrapper.create(1);
        updateTier(state);
    }

    void updateTier(BlockState state) {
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

    public static ItemStackWrapper createInventoryHandler() { return createInventoryHandler(null); }

    public static ItemStackWrapper createInventoryHandler(committee.nova.mods.avaritia.api.common.inventory.OnContentsChangedFunction changed) {
        return ItemStackWrapper.create(2, changed, builder -> {
                    builder.setOutputSlots(0);
                    builder.setCanInsert((slot, stack) -> slot == 1);
                    builder.setCanExtract((slot) -> slot == 0 || slot == 1);
                }
        );
    }

    public static void tick(Level level, BlockPos pos, BlockState state, NeutronCompressorTile tile) {
        if (!(level instanceof ServerLevel)) return;

        if (++tile.activeIOtick >= ACTIVE_IO_INTERVAL) {
            tile.activeIOtick = 0;
            tile.handleActiveIO();
        }
        tile.queue.refill();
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
        if (!input.isEmpty() && materialCount < required && ItemStack.isSameItemSameComponents(input, materialStack)
                && recipe.getInput().test(input)) {
            materialCount += queue.consume(required - materialCount);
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
        var result = recipe.assemble(inputForRecipe);
        int produced = producedCount(result);
        if (produced > 0 && ItemUtils.canCombineStacks(result.copyWithCount(produced), output)) {
            finishRecipe(result.copyWithCount(produced), required);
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
        if (!recipeLocked && materialCount == 0 && !materialStack.isEmpty() && queue.count() == 0) {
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
        queue.load(input.read("InputKey", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY), input.getIntOr("InputReserve", 0));
        this.materialCount = input.getIntOr("MaterialCount", 0);
        ItemStack loadedMaterial = input.read("MaterialStack", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.progress = input.getIntOr("Progress", 0);
        boolean loadedLock = input.getBooleanOr("RecipeLocked", false);
        // 加载面配置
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
        var extra = queue.snapshot();
        if (extra.amount() > 0) {
            output.putInt("InputReserve", extra.amount());
            output.store("InputKey", ItemStack.OPTIONAL_CODEC, extra.key());
        }
        output.putInt("MaterialCount", this.materialCount);
        output.store("MaterialStack", ItemStack.OPTIONAL_CODEC, this.materialStack);
        output.putInt("Progress", this.progress);
        output.putBoolean("RecipeLocked", this.recipeLocked);
        if (materialIdleSince >= 0) output.putLong("MaterialIdleSince", materialIdleSince);

        // 保存面配置
        output.store("SideConfig", CompoundTag.CODEC, sideConfig.toNBT());
    }

    /** 单格 CraftingInput，包装当前材料栈以驱动配方匹配/组装。 */
    private CraftingInput toCraftingInput() {
        return new CraftingInput(1, 1, List.of(this.recipeInventory.getStackInSlot(0)));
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

    @Override
    public ItemHandler getItemHandler(@Nullable Direction side) {
        if (isRemoved()) return null;
        if (side == null) return new CompressorSidedItemHandler(inventory, queue);
        if (modeFor(side) == SideConfiguration.SideMode.OFF) return null;
        return sidedInventory.computeIfAbsent(side,
                direction -> new CompressorSidedItemHandler(inventory, queue, () -> modeFor(direction)));
    }

    private SideConfiguration.SideMode modeFor(Direction side) {
        if (isRemoved()) return SideConfiguration.SideMode.OFF;
        if (side == null) return SideConfiguration.SideMode.PASSIVE_MIXIN;
        Direction relativeSide = ioHandler.getRelativeDirectionFromAbsolute(
                side, getBlockState().getValue(NeutronCompressorBlock.FACING));
        return sideConfig.getSideMode(relativeSide);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == null ? super.getSlotsForFace(null) : CompressorSidedItemHandler.inventorySlots(modeFor(side));
    }

    @Override
    public int toHandlerSlot(int containerSlot, Direction side) {
        return side == null ? containerSlot : CompressorSidedItemHandler.handlerSlot(modeFor(side), containerSlot);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 1 && modeFor(side).canInput()
                && inventory.insertItem(slot, stack, true).getCount() < stack.getCount();
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 0 && modeFor(side).canOutput() && !stack.isEmpty();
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
        if (level.isClientSide()) {
            var snapshot = level.recipeAccess().getSynchronizedRecipes();
            if (snapshot != syncedRecipes) {
                lockedRecipe = null;
                recipeDirty = true;
                syncedRecipes = snapshot;
            }
        }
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
        return level.recipeAccess().getSynchronizedRecipes()
                .getFirstMatch(ModRecipeTypes.COMPRESSOR_RECIPE.get(), toCraftingInput(), level)
                .map(RecipeHolder::value).orElse(null);
    }

    public int getMaterialsRequired() {
        var active = getActiveRecipe();
        return active == null ? 0 : Mth.ceil((double) active.getInputCount() * tier.inputAmplifier);
    }

    public int getTimeRequired() {
        var active = getActiveRecipe();
        return active == null ? 0 : Mth.ceil((double) active.getTimeCost() * tier.timeAmplifier);
    }


    private void updateResult(ItemStack produced) {
        var result = this.inventory.getStackInSlot(0);

        if (result.isEmpty()) {
            this.inventory.setStackInSlot(0, produced.copy());
        } else {
            this.inventory.setStackInSlot(0, ItemUtils.grow(result, produced.getCount()));
        }
    }

    /**
     * 按机器等级计算单次实际产出数量，并夹到物品自身的最大堆叠数。
     */
    private int producedCount(ItemStack result) {
        if (result.isEmpty()) {
            return 0;
        }
        long count = (long) result.getCount() * this.tier.outputAmplifier;
        return (int) Math.min(result.getMaxStackSize(), Math.max(1L, count));
    }

    // 新增方法：配方锁定相关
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

    // 新增方法：材料弹出相关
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

    /**
     * 处理主动输入输出操作
     */
    private void handleActiveIO() {
        ioHandler.handleActiveIO();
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
            NetworkHandler.sendSideConfigSync(this.level, this.worldPosition, config);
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
            NetworkHandler.sendSideConfigSync(this.level, this.worldPosition, sideConfig);
        }
    }

    @Override
    public void setIOChange() {
        this.setChangedAndDispatch();
    }

    @Override
    public void extractFromHandler(ItemHandler externalHandler, Direction fromSide) {
        queue.pullStacks(fromSide, externalHandler.getSlots(), externalHandler::getStackInSlot,
                externalHandler::extractItem, (slot, stack) -> externalHandler.insertItem(slot, stack, false));
    }

    @Override
    public void insertToHandler(ItemHandler externalHandler, Direction toSide) {
        // 检查输出槽是否有物品
        var outputSlot = this.inventory.getStackInSlot(0);
        if (outputSlot.isEmpty()) return;

        ItemStack remaining = outputSlot.copy();

        for (int i = 0; i < externalHandler.getSlots() && !remaining.isEmpty(); i++) {
            ItemStack insertResult = externalHandler.insertItem(i, remaining, false);
            int transferred = remaining.getCount() - insertResult.getCount();

            if (transferred > 0) {
                outputSlot.shrink(transferred);
                remaining = insertResult;
            }
        }

        if (!remaining.equals(outputSlot)) {
            this.setChanged();
        }
    }

    public int getProgress() {
        return this.progress;
    }

    int returnInput(ItemStack key, int quantity) {
        return queue.insert(key, quantity, false);
    }

    public boolean upgradeTo(BlockState next) {
        if (!(level instanceof ServerLevel server)) return false;
        var saved = saveWithFullMetadata(server.registryAccess());
        return queue.upgrade(server, next, replacement -> replacement.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved)));
    }

    void clearAfterRemoval() {
        inventory.setStackInSlot(0, ItemStack.EMPTY);
        inventory.setStackInSlot(1, ItemStack.EMPTY);
        queue.load(ItemStack.EMPTY, 0);
        materialCount = 0;
        progress = 0;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        queue.dropContents();
    }

    public int getInputCount() {
        return queue.count();
    }

    public boolean canInsertItem(ItemStack stack) {
        return queue.compatible(stack) && inputRecipe(stack) != null;
    }

    ICompressorRecipe inputRecipe(ItemStack stack) {
        if (level == null || stack.isEmpty() || stack.getItem() instanceof MatterClusterItem) return null;
        var active = getActiveRecipe();
        boolean same = ItemStack.isSameItemSameComponents(stack, materialStack);
        if (hasBoundMaterial() || same && active != null) {
            return same && active != null && active.getInput().test(stack) ? active : null;
        }
        return level.recipeAccess().getSynchronizedRecipes().getFirstMatch(ModRecipeTypes.COMPRESSOR_RECIPE.get(),
                new CraftingInput(1, 1, List.of(stack)), level).map(RecipeHolder::value).orElse(null);
    }

    private boolean hasBoundMaterial() {
        return !materialStack.isEmpty() && (materialCount > 0 || recipeLocked);
    }
}
