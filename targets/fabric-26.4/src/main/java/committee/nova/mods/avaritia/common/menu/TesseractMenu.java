package committee.nova.mods.avaritia.common.menu;
import net.minecraft.core.registries.BuiltInRegistries;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.common.slot.FakeSlot;
import committee.nova.mods.avaritia.api.util.game.CraftingRecipeGridIndexGetter;
import committee.nova.mods.avaritia.api.util.math.InvItemCounter;
import committee.nova.mods.avaritia.common.container.DummyChannelContainer;
import committee.nova.mods.avaritia.common.menu.provider.ChannelSelectMenuProvider;
import committee.nova.mods.avaritia.common.net.channel.C2SChannelActionPack;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.*;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.init.registry.ModMenus;
import committee.nova.mods.avaritia.util.StorageUtils;
import committee.nova.mods.avaritia.util.StorageUtils.Action;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import committee.nova.mods.avaritia.util.StorageViewers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import committee.nova.mods.avaritia.core.io.FluidStack;
import committee.nova.mods.avaritia.core.io.FluidHandler;
import committee.nova.mods.avaritia.core.io.BucketFluidHandler;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2025/2/4 14:41
 * @Description:
 */
public class TesseractMenu extends AbstractContainerMenu {
    public static final int PLAYER_START = 0;
    public static final int PLAYER_END = 36;
    public static final int CRAFT_START = 36;
    public static final int CRAFT_END = 45;
    public static final int RESULT_SLOT = 45;
    public static final int EQUIPMENT_START = 46;
    public static final int CHANNEL_START = 51;
    public static final int EQUIPMENT_READY = 18;
    private boolean equipmentReady;
    private boolean equipmentRequested;

    public final Channel channel;
    public final UUID owner;
    public final Player player;
    public final Level level;
    private final BlockPos blockPos;
    /**
     * 便携终端所在物品槽位
     */
    private final int panelItemSlotIndex;
    private int panelMenuSlotIndex = -1;
    private final ItemStack panelItem;
    private final TransientCraftingContainer craftSlots = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer resultSlots = new ResultContainer();
    public DummyChannelContainer dummyChannelContainer = new DummyChannelContainer(this);
    public TesseractTile tesseractTile;
    public boolean locked;
    private TesseractLock lockIcon;
    public UUID channelOwner;
    public int channelID;
    public boolean craftingMode;
    public String filter;
    public byte sortType;
    public byte viewType;
    public boolean LShifting = false;
    //对齐 Neo 版 terminalData：把 locked/craftingMode/sortType/viewType 通过 DataSlot 同步到客户端
    private final ContainerData terminalData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> (lockIcon == null ? locked : lockIcon.current()) ? 1 : 0;
                case 1 -> craftingMode ? 1 : 0;
                case 2 -> sortType;
                case 3 -> viewType;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> {
                    locked = value != 0;
                    return; // A lock update does not change the projected inventory or its scroll position.
                }
                case 1 -> craftingMode = value != 0;
                case 2 -> sortType = (byte) value;
                case 3 -> viewType = (byte) value;
                default -> { }
            }
            //仅客户端会收到 set；refreshContainer 内部本身也只在客户端生效
            dummyChannelContainer.refreshContainer(true);
        }

        @Override
        public int getCount() {
            return 4;
        }
    };
    public Runnable craftModeSetter = () -> {
    };
    private RecipeHolder<CraftingRecipe> lastCraftingRecipe = null;

    public String filter() {
        return this.filter;
    }

    public void setFilterFromClient(String value) {
        String next = value == null ? "" : value;
        if (next.equals(filter)) return;
        filter = next;
        dummyChannelContainer.onFilterChanged();
    }

    public boolean isCraftingMode() {
        return this.craftingMode;
    }

    public boolean isLocked() {
        return this.locked;
    }

    public byte sortType() {
        return this.sortType;
    }

    public byte viewType() {
        return this.viewType;
    }

    public DummyChannelContainer projected() {
        return this.dummyChannelContainer;
    }


    //客户端调用这个
    public TesseractMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        super(ModMenus.tesseract.get(), containerId);
        this.level = playerInv.player.level();
        this.player = playerInv.player;

        this.blockPos = extraData.readBlockPos();
        this.panelItemSlotIndex = extraData.readInt();

        this.owner = extraData.readUUID();
        this.locked = extraData.readBoolean();
        this.craftingMode = extraData.readBoolean();
        this.filter = extraData.readUtf(64);
        this.sortType = extraData.readByte();
        this.viewType = extraData.readByte();
        this.channelOwner = extraData.readUUID();
        this.channelID = extraData.readInt();

        if (panelItemSlotIndex >= 0) this.panelItem = player.getInventory().getItem(panelItemSlotIndex);
        else this.panelItem = ItemStack.EMPTY;

        addSlots(playerInv.player, playerInv);
        addDataSlots(terminalData);
        this.channel = ClientChannelManager.getInstance().getChannel(dummyChannelContainer);
        //打开界面前服务端已推送全量同步，注册监听后需主动重建一次视图
        dummyChannelContainer.refreshContainer(true);
        //虚拟储存物品格51 ~ 149
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < 11; j++) {
                this.addSlot(new FakeSlot(dummyChannelContainer, i * 11 + j, 7 + j * 17, 17 + i * 17));
            }
        }
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 11; j++) {
                this.addSlot(new FakeSlot(dummyChannelContainer, 77 + i * 11 + j, 7 + j * 17, 136 + i * 17) {
                    @Override
                    public boolean isActive() {
                        return !craftingMode;
                    }
                });
            }
        }
    }

    //服务端用这个
    public TesseractMenu(int containerId, Player player, TesseractTile blockEntity, int panelItemSlotIndex) {
        super(ModMenus.tesseract.get(), containerId);
        this.level = player.level();
        this.player = player;
        this.panelItemSlotIndex = panelItemSlotIndex;

        if (panelItemSlotIndex >= 0) {
            this.blockPos = BlockPos.ZERO;
            this.tesseractTile = null;
            this.panelItem = player.getInventory().getItem(panelItemSlotIndex);
            CompoundTag nbt = panelItem.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            this.owner = nbt.read("owner", UUIDUtil.CODEC).orElse(player.getUUID());
            this.locked = nbt.getBooleanOr("locked", false);
            this.craftingMode = nbt.getBooleanOr("craftingMode", false);
            this.filter = nbt.getStringOr("filter", "");
            this.sortType = nbt.getByteOr("sortType", (byte) 0);
            this.viewType = nbt.getByteOr("viewType", (byte) 0);
            var binding = new ItemChannelTerminal(player.getInventory(), panelItem, panelItemSlotIndex).getChannelInfo();
            if (binding != null) {
                channelOwner = binding.owner();
                channelID = binding.id();
            }
        } else {
            this.blockPos = blockEntity.getBlockPos();
            this.tesseractTile = blockEntity;
            this.owner = blockEntity.getOwner() == null ? player.getUUID() : blockEntity.getOwner();
            this.locked = blockEntity.isLocked();
            this.craftingMode = blockEntity.isCraftingMode();
            this.filter = blockEntity.getFilter();
            this.sortType = blockEntity.getSortType();
            this.viewType = blockEntity.getViewType();
            var binding = blockEntity.getChannelInfo();
            if (binding != null) {
                channelOwner = binding.owner();
                channelID = binding.id();
            }
            this.panelItem = ItemStack.EMPTY;
        }

        this.channel = tesseractTile == null ? ServerChannelManager.getInstance().getChannel(channelOwner, channelID)
                : tesseractTile.getChannel();
        if (!channel.isRemoved()) ((ServerChannel) this.channel).addListener((ServerPlayer) player, this);

        if (tesseractTile != null) lockIcon = TesseractLock.watch(this, player, tesseractTile, owner, channel, locked);
        addSlots(player, player.getInventory());
        addDataSlots(terminalData);
    }

    //按钮相关
    @Override
    @ParametersAreNonnullByDefault
    public boolean clickMenuButton(Player pPlayer, int pId) {
        try (var update = manualStorageUpdate()) {
            return applyMenuButton(pPlayer, pId);
        }
    }

    private boolean applyMenuButton(Player pPlayer, int pId) {
        if (pId == EQUIPMENT_READY) {
            // Older clients send storage clicks for 46..50. Only a new screen opts into real slots.
            if (pPlayer != player || player.containerMenu != this || player.isSpectator() || !stillValid(player)) return false;
            equipmentReady = true;
            return true;
        }
        switch (pId) {
            case 0 -> {
                if (owner.equals(player.getUUID()) || owner.equals(Const.AVARITIA_FAKE_PLAYER.id())) {
                    locked = !locked;
                    if (panelItemSlotIndex >= 0) {
                        //locked 的空值检测在物品上，保证到menu的不会空
                        boolean lockedCopy = locked;
                        CustomData.update(DataComponents.CUSTOM_DATA, panelItem, nbt -> {
                            nbt.putBoolean("locked", lockedCopy);
                            if (lockedCopy) {
                                nbt.putBoolean("craftingMode", craftingMode);
                                nbt.putString("filter", filter);
                                nbt.putInt("sortType", sortType);
                            }
                        });
                    } else {
                        tesseractTile.setLocked(locked);
                        if (locked) saveBlock();
                    }
                }
            }
            case 1 -> craftingMode = !craftingMode;
            case 2 -> nextSort();
            case 3 -> reverseSort();
            case 4 -> changeViewType();
            case 5 -> {
                openChannelScreen();
                return true;
            }
            case 6 -> craftToChannel(1);
            case 7 -> craftToChannel(8);
            case 8 -> craftToChannel(64);
            case 9 -> craftToChannel(512);
            case 10 -> craftToInventory(1);
            case 11 -> craftToInventory(8);
            case 12 -> craftToInventory(64);
            case 13 -> craftToInventory(512);
            case 14 -> craftAndDrop(1);
            case 15 -> craftAndDrop(8);
            case 16 -> craftAndDrop(64);
            case 17 -> craftAndDrop(512);
        }
        //立即把 terminalData（locked/craftingMode/sortType/viewType）推给客户端，对齐 Neo 版
        broadcastChanges();
        return pId < 18;
    }


    //本类方法
    public void action(int actionId, String type, String id) {
        try (var update = manualStorageUpdate()) {
            applyStorageAction(actionId, type, id);
        }
    }

    private void applyStorageAction(int actionId, String type, String id) {
        switch (actionId) {
            case Action.LEFT_CLICK_DUMMY_SLOT -> onLeftClickDummySlot(type, id);
            case Action.Right_CLICK_DUMMY_SLOT -> onRightClickDummySlot(type, id);
            case Action.LEFT_SHIFT_DUMMY_SLOT -> onLeftShiftDummySlot(type, id);
            case Action.Right_SHIFT_DUMMY_SLOT -> onRightShiftDummySlot(type, id);
            case Action.THROW_ONE -> tryThrowOneFromDummySlot(type, id);
            case Action.THROW_STICK -> tryThrowStickFromDummySlot(type, id);
            case Action.LEFT_DRAG -> onLeftDragDummySlot(type, id);
            case Action.RIGHT_DRAG -> onRightDragDummySlot(type, id);
            case Action.CLONE -> onCloneFormDummySlot(type, id);
            case Action.DRAG_CLONE -> onDragCloneDummySlot(type, id);
        }
    }

    public void onLeftClickDummySlot(String type, String id) {
        if (type.equals("energy")) {
            ChannelEnergyAction.transfer(this, id, Action.LEFT_CLICK_DUMMY_SLOT);
            return;
        }
        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            if (id.equals("minecraft:air")) return;
            if (type.equals("item")) setCarried(channel.saveTakeItem(id, false));
            else if (type.equals("fluid")) {
                if (!channel.storageFluids.containsKey(id)) return;
                if (channel.storageFluids.get(id) < 1000 || !channel.storageItems.containsKey("minecraft:bucket"))
                    return;
                FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), 1);
                ItemStack fluidBucket = new ItemStack(BuiltInRegistries.ITEM.getValue(fluidStack.getFluid().getBucket()));
                if (fluidBucket.isEmpty()) return;
                channel.takeFluid(id, 1000);
                channel.takeItem("minecraft:bucket", 1);
                setCarried(fluidBucket);
            }
        } else {
            //叠堆大于1不处理特殊操作，防止意外。
            if (carried.getCount() > 1) {
                channel.addItem(carried);
                return;
            }
            //特殊操作，比如取液体.
            //原版桶
            if (type.equals("fluid") && carried.getItem().equals(Items.BUCKET)) {
                if (channel.storageFluids.get(id) < 1000) return;
                FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), 1);
                ItemStack fluidBucket = new ItemStack(BuiltInRegistries.ITEM.getValue(fluidStack.getFluid().getBucket()));
                if (fluidBucket.isEmpty()) return;
                channel.takeFluid(id, 1000);
                setCarried(fluidBucket);
            } else {
//                    channel.addItem(carried);
//                    return;
//                }
                //其他容器
                AtomicBoolean canal = new AtomicBoolean(false);
                if (type.equals("fluid"))
                    committee.nova.mods.avaritia.core.io.StorageAccess.fluids(carried).ifPresent(iFluidHandlerItem -> {
                        if (!channel.storageFluids.containsKey(id)) return;
                        FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), (int) Math.min(1000, channel.storageFluids.get(id)));
                        int filledAmount = iFluidHandlerItem.fill(fluidStack, FluidHandler.FluidAction.EXECUTE);
                        if (filledAmount != 0) {
                            boolean succeedInput = true;
                            int tanks = iFluidHandlerItem.getTanks();
                            ItemStack testItem = iFluidHandlerItem.getContainer().copy();
                            AtomicReference<FluidStack> testFluid = new AtomicReference<>(FluidStack.EMPTY);
                            for (int i = 0; i < tanks; i++) {
                                int finalI = i;
                                committee.nova.mods.avaritia.core.io.StorageAccess.fluids(testItem).ifPresent(testFluidHandlerItem ->
                                        testFluid.set(testFluidHandlerItem.getFluidInTank(
                                                finalI)));
                                if (!testFluid.get().isFluidStackIdentical(iFluidHandlerItem.getFluidInTank(i))) {
                                    succeedInput = false;
                                    setCarried(getCarried().copy());
                                    break;
                                }
                            }
                            if (succeedInput) { channel.takeFluid(id, filledAmount); setCarried(iFluidHandlerItem.getContainer()); }
                        }
                        canal.set(true);
                    });
                else if (type.equals("item"))
                    committee.nova.mods.avaritia.core.io.StorageAccess.items(carried).ifPresent(iItemHandler -> {
                        if (!channel.storageItems.containsKey(id)) return;
                        int slots = iItemHandler.getSlots();
                        for (int i = 0; i < slots; i++) {
                            ItemStack tryInsertItem = new ItemStack(StorageUtils.getItem(id));
                            if (!ItemStack.isSameItemSameComponents(tryInsertItem, iItemHandler.getStackInSlot(i)) && !iItemHandler.getStackInSlot(i).isEmpty())
                                continue;
                            int remainingSlotSpace = iItemHandler.getSlotLimit(i) - iItemHandler.getStackInSlot(i).getCount();
                            if (remainingSlotSpace <= 0) continue;
                            int transmitAmount = (int) Math.min(Integer.MAX_VALUE, channel.storageItems.get(id) / 2);
                            transmitAmount = Math.max(transmitAmount, 64000);
                            transmitAmount = (int) Math.min(transmitAmount, channel.storageItems.get(id));
                            transmitAmount = Math.min(transmitAmount, remainingSlotSpace);
                            int markAmount = transmitAmount;
                            tryInsertItem.setCount(transmitAmount);
                            for (int j = 0; j < 64; j++) {
                                ItemStack remainingItem = iItemHandler.insertItem(i, tryInsertItem, false);
                                transmitAmount = remainingItem.getCount();
                                if (transmitAmount <= 0) break;
                                tryInsertItem.setCount(transmitAmount);
                            }
                            markAmount -= transmitAmount;
                            if (markAmount > 0) {
                                channel.takeItem(id, markAmount);
                                canal.set(true);
                                return;
                            }
                        }
                    });
                if (canal.get()) return;
                channel.addItem(carried);
            }
        }
    }

    public void onRightClickDummySlot(String type, String id) {
        if (type.equals("energy")) {
            ChannelEnergyAction.transfer(this, id, Action.Right_CLICK_DUMMY_SLOT);
            return;
        }
        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            if (id.equals("minecraft:air")) return;
            if (type.equals("item")) setCarried(channel.saveTakeItem(id, true));
            if (type.equals("fluid")) {
                if (channel.storageFluids.get(id) < 1000 || !channel.storageItems.containsKey("minecraft:bucket"))
                    return;
                FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), 1);
                ItemStack fluidBucket = new ItemStack(BuiltInRegistries.ITEM.getValue(fluidStack.getFluid().getBucket()));
                if (fluidBucket.isEmpty()) return;
                channel.takeFluid(id, 1000);
                channel.takeItem("minecraft:bucket", 1);
                setCarried(fluidBucket);
            }
        } else {
            if (carried.getCount() > 1) {
                channel.fillItemStack(carried, -1);
                return;
            }
            AtomicBoolean canal = new AtomicBoolean(false);
            committee.nova.mods.avaritia.core.io.StorageAccess.fluids(carried).ifPresent(iFluidHandlerItem -> {
                FluidStack resultFluidStack = iFluidHandlerItem.drain(1000, FluidHandler.FluidAction.SIMULATE);
                if (iFluidHandlerItem instanceof BucketFluidHandler) {
                    emptyBucketIntoChannel(resultFluidStack);
                    canal.set(true);
                    return;
                }
                if (!resultFluidStack.isEmpty()) {
                    int canStoredAmount = channel.canStorageAmount(resultFluidStack);
                    if (canStoredAmount > 0) {
                        resultFluidStack.setAmount(Math.min(resultFluidStack.getAmount(), canStoredAmount));
                        resultFluidStack = iFluidHandlerItem.drain(resultFluidStack, FluidHandler.FluidAction.EXECUTE);
                        if (!resultFluidStack.isEmpty()) {
                            int tanks = iFluidHandlerItem.getTanks();
                            ItemStack testItem = iFluidHandlerItem.getContainer().copy();
                            AtomicReference<FluidStack> testFluid = new AtomicReference<>(FluidStack.EMPTY);
                            for (int i = 0; i < tanks; i++) {
                                int finalI = i;
                                committee.nova.mods.avaritia.core.io.StorageAccess.fluids(testItem).ifPresent(testFluidHandlerItem ->
                                        testFluid.set(
                                                testFluidHandlerItem.getFluidInTank(
                                                        finalI)));
                                if (!testFluid.get().isFluidStackIdentical(iFluidHandlerItem.getFluidInTank(i))) {
                                    setCarried(getCarried().copy());
                                    return;
                                }
                            }
                            channel.addFluid(resultFluidStack);
                            setCarried(iFluidHandlerItem.getContainer());
                            canal.set(true);
                        }
                    }
                }
            });
            if (canal.get()) return;
            committee.nova.mods.avaritia.core.io.StorageAccess.energy(carried).ifPresent(iEnergyStorage -> {
                if (!iEnergyStorage.canExtract() || iEnergyStorage.getEnergyStored() == 0) return;
                int extractEnergy = iEnergyStorage.extractEnergy(Math.min(1000000, channel.canStorageFEAmount()), false);
                if (extractEnergy == 0) return;
                channel.addEnergy(extractEnergy);
                canal.set(true);
            });
            if (canal.get()) return;
            committee.nova.mods.avaritia.core.io.StorageAccess.items(carried).ifPresent(iItemHandler -> {
                int slots = iItemHandler.getSlots();
                for (int i = 0; i < slots; i++) {
                    ItemStack itemStack = iItemHandler.getStackInSlot(i);
                    if (itemStack.isEmpty() || !itemStack.getComponentsPatch().isEmpty()) continue;
                    int maxExtractAmount = channel.canStorageAmount(itemStack);
                    itemStack = iItemHandler.extractItem(i, maxExtractAmount, false);
                    if (itemStack.isEmpty()) continue;
                    channel.addItem(itemStack);
                    canal.set(true);
                    break;
                }
            });
            if (canal.get()) return;
            channel.addItem(carried);
        }
    }

    private void emptyBucketIntoChannel(FluidStack fluid) {
        int amount = fluid.getAmount();
        // Buckets are indivisible; require full capacity and acceptance before replacing the carried bucket.
        if (amount > 0 && channel.canStorageRealAmount(fluid) >= amount
                && channel.addFluid(fluid) == amount) {
            setCarried(new ItemStack(Items.BUCKET));
        }
    }

    public void onLeftShiftDummySlot(String type, String id) {
        if (type.equals("energy")) {
            ChannelEnergyAction.transfer(this, id, Action.LEFT_SHIFT_DUMMY_SLOT);
            return;
        }
        if (id.equals("minecraft:air")) return;
        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            if (type.equals("item")) {
                if (!channel.storageItems.containsKey(id)) return;
                ItemStack itemStack = new ItemStack(StorageUtils.getItem(id));
                itemStack.setCount((int) Math.min(itemStack.getMaxStackSize(), channel.storageItems.get(id)));
                int i = itemStack.getCount();
                if (craftingMode) moveItemStackTo(itemStack, CRAFT_START, RESULT_SLOT, false);
                else moveItemStackTo(itemStack, PLAYER_START, PLAYER_END, false);
                i = i - itemStack.getCount();
                if (i > 0) {
                    itemStack.setCount(i);
                    channel.removeItem(itemStack);
                }
            } else if (type.equals("fluid")) {
                if (!channel.storageFluids.containsKey(id)) return;
                if (channel.storageFluids.get(id) < 1000 || !channel.storageItems.containsKey("minecraft:bucket"))
                    return;
                FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), 1);
                ItemStack fluidBucket = new ItemStack(BuiltInRegistries.ITEM.getValue(fluidStack.getFluid().getBucket()));
                if (fluidBucket.isEmpty()) return;
                if (craftingMode) moveItemStackTo(fluidBucket, CRAFT_START, RESULT_SLOT, false);
                else moveItemStackTo(fluidBucket, PLAYER_START, PLAYER_END, false);
                if (fluidBucket.isEmpty()) {
                    channel.takeFluid(id, 1000);
                    channel.takeItem("minecraft:bucket", 1);
                }
            }
        } else {
            if (carried.getCount() > 1) {
                channel.fillItemStack(carried, -1);
                return;
            }
            if (type.equals("fluid") && carried.getItem().equals(Items.BUCKET)) {
                if (channel.storageFluids.get(id) < 1000) return;
                FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), 1);
                ItemStack fluidBucket = new ItemStack(BuiltInRegistries.ITEM.getValue(fluidStack.getFluid().getBucket()));
                if (fluidBucket.isEmpty()) return;
                channel.takeFluid(id, 1000);
                setCarried(fluidBucket);
            } else {
                AtomicBoolean canal = new AtomicBoolean(false);
                //取一大堆，下限堆大小为64k桶，上限为存量的一半，防止败家行为。
                if (type.equals("fluid"))
                    committee.nova.mods.avaritia.core.io.StorageAccess.fluids(carried).ifPresent(iFluidHandlerItem -> {
                        if (!channel.storageFluids.containsKey(id)) return;
                        int tanks = iFluidHandlerItem.getTanks();
                        for (int i = 0; i < tanks; i++) {
                            FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), 1000);
                            if (!fluidStack.isFluidEqual(iFluidHandlerItem.getFluidInTank(i)) && !iFluidHandlerItem.getFluidInTank(i).isEmpty())
                                continue;
                            int remainingTankSpace = iFluidHandlerItem.getTankCapacity(i) - iFluidHandlerItem.getFluidInTank(i).getAmount();
                            if (remainingTankSpace <= 0) continue;
                            int transmitAmount = (int) Math.min(Integer.MAX_VALUE, channel.storageFluids.get(id) / 2);
                            transmitAmount = Math.max(transmitAmount, 64000000);
                            transmitAmount = (int) Math.min(transmitAmount, channel.storageFluids.get(id));
                            transmitAmount = Math.min(transmitAmount, remainingTankSpace);
                            int markAmount = transmitAmount;
                            fluidStack.setAmount(transmitAmount);
                            for (int j = 0; j < 1024; j++) {
                                int filledAmount = iFluidHandlerItem.fill(fluidStack, FluidHandler.FluidAction.EXECUTE);
                                if (j == 0) {
                                    ItemStack testItem = iFluidHandlerItem.getContainer().copy();
                                    AtomicReference<FluidStack> testFluid = new AtomicReference<>(FluidStack.EMPTY);
                                    for (int k = 0; k < tanks; k++) {
                                        int finalI = k;
                                        committee.nova.mods.avaritia.core.io.StorageAccess.fluids(testItem).ifPresent(testFluidHandlerItem ->
                                                testFluid.set(
                                                        testFluidHandlerItem.getFluidInTank(
                                                                finalI)));
                                        if (!testFluid.get().isFluidStackIdentical(iFluidHandlerItem.getFluidInTank(k))) {
                                            filledAmount = 0;
                                            setCarried(getCarried().copy());
                                            break;
                                        }
                                    }
                                }
                                if (filledAmount == 0) break;
                                transmitAmount -= filledAmount;
                                if (transmitAmount <= 0) break;
                                fluidStack.setAmount(transmitAmount);
                            }
                            markAmount -= transmitAmount;
                            if (markAmount > 0) {
                                channel.takeFluid(id, markAmount);
                                setCarried(iFluidHandlerItem.getContainer());
                                canal.set(true);
                            }
                            return;
                        }
                    });
                else if (type.equals("item"))
                    committee.nova.mods.avaritia.core.io.StorageAccess.items(carried).ifPresent(iItemHandler -> {
                        if (!channel.storageItems.containsKey(id)) return;
                        int transmitAmount = (int) Math.min(Integer.MAX_VALUE, channel.storageItems.get(id) / 2);
                        transmitAmount = Math.max(transmitAmount, 64000);
                        transmitAmount = (int) Math.min(transmitAmount, channel.storageItems.get(id));
                        int markAmount = transmitAmount;
                        ItemStack tryInsertItem = new ItemStack(StorageUtils.getItem(id), transmitAmount);
                        int slots = iItemHandler.getSlots();
                        for (int i = 0; i < slots && transmitAmount > 0; i++) {
                            for (int j = 0; j < 64; j++) {
                                ItemStack remainingItem = iItemHandler.insertItem(i, tryInsertItem, false);
                                if (remainingItem.getCount() == transmitAmount) break;
                                transmitAmount = remainingItem.getCount();
                                if (transmitAmount <= 0) break;
                                tryInsertItem.setCount(transmitAmount);
                            }
                        }
                        markAmount -= transmitAmount;
                        if (markAmount > 0) {
                            channel.takeItem(id, markAmount);
                            canal.set(true);
                        }
                    });
                if (canal.get()) return;
                channel.addItem(carried);
            }
        }
    }

    public void onRightShiftDummySlot(String type, String id) {
        if (type.equals("energy")) {
            ChannelEnergyAction.transfer(this, id, Action.Right_SHIFT_DUMMY_SLOT);
            return;
        }
        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            if (id.equals("minecraft:air")) return;
            if (type.equals("item")) {
                if (!channel.storageItems.containsKey(id)) return;
                ItemStack itemStack = new ItemStack(StorageUtils.getItem(id));
                if (craftingMode) moveItemStackTo(itemStack, CRAFT_START, RESULT_SLOT, false);
                else moveItemStackTo(itemStack, PLAYER_START, PLAYER_END, false);
                if (itemStack.isEmpty()) channel.takeItem(id, 1);
            } else if (type.equals("fluid")) {
                if (!channel.storageFluids.containsKey(id)) return;
                if (channel.storageFluids.get(id) < 1000 || !channel.storageItems.containsKey("minecraft:bucket"))
                    return;
                FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), 1);
                ItemStack fluidBucket = new ItemStack(BuiltInRegistries.ITEM.getValue(fluidStack.getFluid().getBucket()));
                if (fluidBucket.isEmpty()) return;
                if (craftingMode) moveItemStackTo(fluidBucket, CRAFT_START, RESULT_SLOT, false);
                else moveItemStackTo(fluidBucket, PLAYER_START, PLAYER_END, false);
                if (fluidBucket.isEmpty()) {
                    channel.takeFluid(id, 1000);
                    channel.takeItem("minecraft:bucket", 1);
                }
            }
        } else {
            if (carried.getCount() > 1) {
                channel.fillItemStack(carried, -1);
                return;
            }
            AtomicBoolean canal = new AtomicBoolean(false);
            committee.nova.mods.avaritia.core.io.StorageAccess.fluids(carried).ifPresent(iFluidHandlerItem -> {
                FluidStack resultFluidStack = iFluidHandlerItem.drain(1000, FluidHandler.FluidAction.SIMULATE);
                if (iFluidHandlerItem instanceof BucketFluidHandler) {
                    emptyBucketIntoChannel(resultFluidStack);
                    canal.set(true);
                    return;
                }
                if (!resultFluidStack.isEmpty()) {
                    String fluid = StorageUtils.getFluidId(resultFluidStack.getFluid());
                    long canStoredAmount = channel.canStorageRealAmount(resultFluidStack);
                    if (canStoredAmount > 0L) {
                        long removedAmount = 0L;
                        //规避限速，最大循环1024次，防止过度循环。
                        for (int i = 0; i < 1024; i++) {
                            resultFluidStack.setAmount((int) Math.min(Integer.MAX_VALUE, canStoredAmount));
                            resultFluidStack = iFluidHandlerItem.drain(resultFluidStack, FluidHandler.FluidAction.EXECUTE);
                            if (resultFluidStack.isEmpty()) break;
                            if (i == 0) {
                                int tanks = iFluidHandlerItem.getTanks();
                                ItemStack testItem = iFluidHandlerItem.getContainer().copy();
                                AtomicReference<FluidStack> testFluid = new AtomicReference<>(FluidStack.EMPTY);
                                for (int j = 0; j < tanks; j++) {
                                    int finalI = j;
                                    committee.nova.mods.avaritia.core.io.StorageAccess.fluids(testItem).ifPresent(testFluidHandlerItem ->
                                            testFluid.set(
                                                    testFluidHandlerItem.getFluidInTank(
                                                            finalI)));
                                    if (!testFluid.get().isFluidStackIdentical(iFluidHandlerItem.getFluidInTank(j))) {
                                        setCarried(getCarried().copy());
                                        return;
                                    }
                                }
                            }
                            canStoredAmount -= resultFluidStack.getAmount();
                            removedAmount += resultFluidStack.getAmount();
                        }
                        if (removedAmount > 0) {
                            channel.addFluid(fluid, removedAmount);
                            setCarried(iFluidHandlerItem.getContainer());
                            canal.set(true);
                        }
                    }
                }
            });
            if (canal.get()) return;
            committee.nova.mods.avaritia.core.io.StorageAccess.energy(carried).ifPresent(iEnergyStorage -> {
                if (!iEnergyStorage.canExtract() || iEnergyStorage.getEnergyStored() == 0) return;
                int maxRemoveAmount = channel.canStorageFEAmount();
                int markAmount = maxRemoveAmount;
                for (int i = 0; i < 1024; i++) {
                    int extractEnergy = iEnergyStorage.extractEnergy(Math.min(iEnergyStorage.getEnergyStored(), maxRemoveAmount), false);
                    if (extractEnergy == 0) break;
                    maxRemoveAmount -= extractEnergy;
                    if (iEnergyStorage.getEnergyStored() <= 0) break;
                    if (maxRemoveAmount <= 0) break;
                }
                markAmount -= maxRemoveAmount;
                if (markAmount > 0) {
                    channel.addEnergy(markAmount);
                    canal.set(true);
                }
            });
            if (canal.get()) return;
            committee.nova.mods.avaritia.core.io.StorageAccess.items(carried).ifPresent(iItemHandler -> {
                int slots = iItemHandler.getSlots();
                for (int i = 0; i < slots; i++) {
                    ItemStack itemStack = iItemHandler.getStackInSlot(i);
                    if (itemStack.isEmpty() || !itemStack.getComponentsPatch().isEmpty()) continue;
                    int maxExtractAmount = channel.canStorageAmount(itemStack);
                    itemStack = iItemHandler.extractItem(i, maxExtractAmount, false);
                    if (itemStack.isEmpty()) continue;
                    channel.addItem(itemStack);
                    canal.set(true);
                }
            });
            if (canal.get()) return;
            channel.addItem(carried);
        }
    }

    public void tryThrowOneFromDummySlot(String type, String id) {
        if (id.equals("minecraft:air")) return;
        if (type.equals("item")) {
            if (!channel.storageItems.containsKey(id)) return;
            ItemStack itemStack = channel.takeItem(id, 1);
            player.drop(itemStack, false, Prediction.PREDICTED);
        } else if (type.equals("fluid")) {
            //笑死，对于流体这种空槽根本不触发扔事件。
            if (!channel.storageFluids.containsKey(id)) return;
            if (channel.storageFluids.get(id) < 1000 || !channel.storageItems.containsKey("minecraft:bucket"))
                return;
            FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), 1);
            ItemStack fluidBucket = new ItemStack(BuiltInRegistries.ITEM.getValue(fluidStack.getFluid().getBucket()));
            if (fluidBucket.isEmpty()) return;
            channel.takeFluid(id, 1000);
            channel.takeItem("minecraft:bucket", 1);
            player.drop(fluidBucket, false, Prediction.PREDICTED);
        }
    }

    public void tryThrowStickFromDummySlot(String type, String id) {
        if (id.equals("minecraft:air")) return;
        if (type.equals("item")) {
            if (!channel.storageItems.containsKey(id)) return;
            ItemStack itemStack = channel.saveTakeItem(id, false);
            player.drop(itemStack, false, Prediction.PREDICTED);
        } else if (type.equals("fluid")) {
            if (!channel.storageFluids.containsKey(id)) return;
            if (channel.storageFluids.get(id) < 1000 || !channel.storageItems.containsKey("minecraft:bucket"))
                return;
            FluidStack fluidStack = new FluidStack(StorageUtils.getFluid(id), 1);
            ItemStack fluidBucket = new ItemStack(BuiltInRegistries.ITEM.getValue(fluidStack.getFluid().getBucket()));
            if (fluidBucket.isEmpty()) return;
            channel.takeFluid(id, 1000);
            channel.takeItem("minecraft:bucket", 1);
            player.drop(fluidBucket, false, Prediction.PREDICTED);
        }
    }

    public void onLeftDragDummySlot(String type, String id) {
        if (type.equals("energy")) return;
        ItemStack carried = getCarried();
        if (carried.isEmpty()) return;
        channel.addItem(carried);
    }

    public void onRightDragDummySlot(String type, String id) {
        if (type.equals("energy")) return;
        ItemStack carried = getCarried();
        if (carried.isEmpty()) return;
        channel.fillItemStack(carried, -1);
    }

    public void onCloneFormDummySlot(String type, String id) {
        if (id.equals("minecraft:air") || !player.isCreative()) return;
        switch (type) {
            case "item" -> channel.addItem(id, Long.max(channel.getRealItemAmount(id), 64L));
            case "fluid" -> channel.addFluid(id, Long.max(channel.getRealFluidAmount(id), 1000L));
        }
    }

    public void onDragCloneDummySlot(String type, String id) {
        if (type.equals("energy")) return;
        ItemStack carried = getCarried();
        if (carried.isEmpty() || !player.isCreative()) return;
        ItemStack itemStack = carried.copy();
        itemStack.setCount(itemStack.getMaxStackSize());
        channel.addItem(itemStack);
    }

    private void addSlots(Player player, Inventory playerInv) {
        //背包 9~35 → 菜单槽 0~26
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                int invIndex = col + row * 9 + 9;
                if (invIndex == panelItemSlotIndex) panelMenuSlotIndex = this.slots.size();
                this.addSlot(new Slot(playerInv, invIndex, 23 + col * 17, 204 + row * 17, Slot.Section.CONTAINER));
            }
        }
        //快捷栏 0~8 → 菜单槽 27~35
        for (int col = 0; col < 9; ++col) {
            if (col == panelItemSlotIndex) panelMenuSlotIndex = this.slots.size();
            this.addSlot(new Slot(playerInv, col, 23 + col * 17, 256, Slot.Section.CONTAINER));
        }
        //合成格 36~44
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                this.addSlot(new Slot(this.craftSlots, j + i * 3, 92 + j * 17, 136 + i * 17, Slot.Section.CONTAINER) {
                    @Override
                    public boolean isActive() {
                        return craftingMode;
                    }
                });
            }
        }
        //结果 45
        this.addSlot(new ResultSlot(player, this.craftSlots, this.resultSlots, 0, 161, 153) {
            @Override
            public boolean isActive() {
                return craftingMode;
            }
        });

        // Preserve the original player, input and result indices. Only the local projection moves.
        addArmor(playerInv, EquipmentSlot.HEAD, 39, 7, 136);
        addArmor(playerInv, EquipmentSlot.CHEST, 38, 7, 153);
        addArmor(playerInv, EquipmentSlot.LEGS, 37, 58, 136);
        addArmor(playerInv, EquipmentSlot.FEET, 36, 58, 153);
        if (panelItemSlotIndex == Inventory.SLOT_OFFHAND) panelMenuSlotIndex = slots.size();
        addSlot(new Slot(playerInv, Inventory.SLOT_OFFHAND, 7, 170, Slot.Section.CONTAINER) {
            @Override
            public boolean isActive() {
                return craftingMode && equipmentReady;
            }

            @Override
            public void setByPlayer(ItemStack stack, ItemStack old) {
                player.onEquipItem(EquipmentSlot.OFFHAND, old, stack);
                super.setByPlayer(stack, old);
            }
        });
    }

    private void addArmor(Inventory inventory, EquipmentSlot type, int slot, int x, int y) {
        addSlot(new ArmorSlot(inventory, player, type, slot, x, y, null) {
            @Override
            public boolean isActive() {
                return craftingMode && equipmentReady && super.isActive();
            }

            // All terminal slots must be in one hit group: its rectangle includes the gaps.
            @Override
            public Section getSection() {
                return Section.CONTAINER;
            }
        });
    }

    public boolean requestEquipment() {
        if (equipmentRequested) return false;
        equipmentRequested = true;
        return true;
    }

    @Override
    public void initializeContents(int state, List<ItemStack> items, ItemStack carried) {
        super.initializeContents(state, items, carried);
        // A legacy server syncs just 46 real slots. Never predict a move into missing slots.
        if (level.isClientSide()) equipmentReady = equipmentRequested && items.size() == CHANNEL_START;
    }

    protected void clearCraftSlots() {
        for (int j = 0; j < this.craftSlots.getContainerSize(); ++j) {
            ItemStack itemStack = this.craftSlots.removeItemNoUpdate(j);
            channel.addItem(itemStack);
            if (!itemStack.isEmpty()) pushToInventory(itemStack);
        }
    }

    public void nextSort() {
        sortType += 2;
        if (sortType > 7) sortType %= 8;
        if (level.isClientSide) dummyChannelContainer.refreshContainer(true);
    }

    public void reverseSort() {
        if (sortType % 2 == 0) sortType++;
        else sortType--;
        if (level.isClientSide) dummyChannelContainer.refreshContainer(true);
    }

    public void changeViewType() {
        if (viewType == 2) viewType = 0;
        else viewType++;
        if (level.isClientSide) dummyChannelContainer.onChangeViewType();
    }

    private void saveBlock() {
        tesseractTile.setCraftingMode(craftingMode);
        tesseractTile.setFilter(filter);
        tesseractTile.setSortType(sortType);
        tesseractTile.setViewType(viewType);
    }

    @Override
    @ParametersAreNonnullByDefault
    public void clicked(int pSlotId, int pButton, ContainerInput pContainerInput, Player pPlayer) {
        try (var update = manualStorageUpdate()) {
            applySlotClick(pSlotId, pButton, pContainerInput, pPlayer);
        }
    }

    private void applySlotClick(int pSlotId, int pButton, ContainerInput pContainerInput, Player pPlayer) {
        if (pSlotId >= 0 && (pSlotId >= slots.size() || !slots.get(pSlotId).isActive())) return;
        if (pContainerInput == ContainerInput.SWAP && (pButton == panelItemSlotIndex
                || pSlotId == CHANNEL_START - 1 && pButton == Inventory.SLOT_OFFHAND)) return;
        if (pSlotId >= CHANNEL_START) {
            //仅客户端能触发
            String[] object;
            if (pSlotId - CHANNEL_START < dummyChannelContainer.viewingObject.size())
                object = dummyChannelContainer.viewingObject.get(pSlotId - CHANNEL_START);
            else object = new String[]{"item", "minecraft:air"};

            if (object[0].equals("energy")) {
                if (pContainerInput == ContainerInput.PICKUP || pContainerInput == ContainerInput.QUICK_MOVE) {
                    ChannelEnergyAction.request(this, object, pButton, pContainerInput == ContainerInput.QUICK_MOVE);
                }
                return;
            }

            switch (pButton) {
                case 0 -> {
                    switch (pContainerInput) {
                        case QUICK_MOVE -> {
                            //左键shift
                            NetworkHandler.CHANNEL.sendToServer(
                                    new C2SChannelActionPack(containerId, Action.LEFT_SHIFT_DUMMY_SLOT, object));
                            onLeftShiftDummySlot(object[0], object[1]);
                        }
                        case PICKUP -> {
                            //左键点击
                            NetworkHandler.CHANNEL.sendToServer(
                                    new C2SChannelActionPack(containerId, Action.LEFT_CLICK_DUMMY_SLOT, object));
                            onLeftClickDummySlot(object[0], object[1]);
                        }
                        case THROW -> {
                            //丢一个
                            NetworkHandler.CHANNEL.sendToServer(
                                    new C2SChannelActionPack(containerId, Action.THROW_ONE, object));
                            tryThrowOneFromDummySlot(object[0], object[1]);
                        }
                    }
                }
                case 1 -> {
                    switch (pContainerInput) {
                        case PICKUP -> {
                            //右键点击
                            NetworkHandler.CHANNEL.sendToServer(
                                    new C2SChannelActionPack(containerId, Action.Right_CLICK_DUMMY_SLOT, object));
                            onRightClickDummySlot(object[0], object[1]);
                        }
                        case QUICK_MOVE -> {
                            //右键shift 快速拿一个
                            NetworkHandler.CHANNEL.sendToServer(
                                    new C2SChannelActionPack(containerId, Action.Right_SHIFT_DUMMY_SLOT, object));
                            onRightShiftDummySlot(object[0], object[1]);
                        }
                        case QUICK_CRAFT -> {
                            //左键拖动
                            NetworkHandler.CHANNEL.sendToServer(
                                    new C2SChannelActionPack(containerId, Action.LEFT_DRAG, object));
                            onLeftDragDummySlot(object[0], object[1]);
                        }
                        case THROW -> {
                            //丢一组
                            NetworkHandler.CHANNEL.sendToServer(
                                    new C2SChannelActionPack(containerId, Action.THROW_STICK, object));
                            tryThrowStickFromDummySlot(object[0], object[1]);
                        }
                    }
                }
                case 4 -> {
                    if (pContainerInput == ContainerInput.CLONE) {
                        //复制
                        if (object[0].equals("item") && object[1].equals("minecraft:air")) return;
                        NetworkHandler.CHANNEL.sendToServer( new C2SChannelActionPack(containerId, Action.CLONE, object));
                        onCloneFormDummySlot(object[0], object[1]);
                    }
                }
                case 5 -> {
                    if (pContainerInput == ContainerInput.QUICK_CRAFT) {
                        //右键拖动
                        NetworkHandler.CHANNEL.sendToServer( new C2SChannelActionPack(containerId, Action.RIGHT_DRAG, object));
                        onRightDragDummySlot(object[0], object[1]);
                    }
                }
                case 9 -> {
                    if (pContainerInput == ContainerInput.QUICK_CRAFT) {
                        //拖动复制
                        NetworkHandler.CHANNEL.sendToServer( new C2SChannelActionPack(containerId, Action.DRAG_CLONE, object));
                        onDragCloneDummySlot(object[0], object[1]);
                    }
                }
            }
            //剩下的SWAP无视掉(hot bar的快捷键)
        } else if (pSlotId >= CRAFT_START && pSlotId < CRAFT_END && pContainerInput.equals(ContainerInput.QUICK_MOVE)) {
            //合成格
            ItemStack itemStack = slots.get(pSlotId).getItem();
            if (pButton == 0) {
                moveItemStackTo(itemStack, PLAYER_START, PLAYER_END - 9, false);
                if (!itemStack.isEmpty()) moveItemStackTo(itemStack, PLAYER_END - 9, PLAYER_END, false);
                slotsChanged(craftSlots);
            } else if (pButton == 1) {
                channel.addItem(itemStack);
                slotsChanged(craftSlots);
            } else super.clicked(pSlotId, pButton, pContainerInput, pPlayer);
        } else if (pSlotId != panelMenuSlotIndex) super.clicked(pSlotId, pButton, pContainerInput, pPlayer);
    }

    @Override
    @ParametersAreNonnullByDefault
    public @NotNull ItemStack quickMoveStack(Player player, int slotId) {
        if (slotId < 0 || slotId >= CHANNEL_START || slotId == panelMenuSlotIndex) return ItemStack.EMPTY;
        ItemStack itemStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotId);
        if (slot.isActive() && slot.mayPickup(player) && slot.hasItem()) {
            ItemStack movingStack = slot.getItem();
            itemStack = movingStack.copy();
            if (slotId >= PLAYER_START && slotId < PLAYER_END) {
                if (craftingMode) {
                    if (!this.moveItemStackTo(movingStack, CRAFT_START, RESULT_SLOT, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    channel.addItem(movingStack);
                    return ItemStack.EMPTY;
                }
            } else if (slotId == RESULT_SLOT) {
                movingStack.getItem().onCraftedBy(movingStack, player);
                if (!this.moveItemStackTo(movingStack, PLAYER_START, PLAYER_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(movingStack, itemStack);
            } else if (slotId >= CRAFT_START && slotId < CHANNEL_START) {
                if (!this.moveItemStackTo(movingStack, PLAYER_START, PLAYER_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                Const.LOGGER.warn("Ohh! Who trigger the quickMoveStack() when slotId >= " + CHANNEL_START + " in server side ?");
            }
            if (movingStack.isEmpty()) {
                if (slotId >= EQUIPMENT_START) slot.setByPlayer(ItemStack.EMPTY, itemStack);
                else slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (movingStack.getCount() == itemStack.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, movingStack);
            if (slotId == RESULT_SLOT) {
                player.drop(movingStack, false, Prediction.PREDICTED);
            }
        }
        return itemStack;
    }

    @Override
    @ParametersAreNonnullByDefault
    public boolean canTakeItemForPickAll(ItemStack itemStack, Slot slot) {
        return slot.index < RESULT_SLOT && slot.index != panelMenuSlotIndex && slot.isActive();
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.index != panelMenuSlotIndex && slot.isActive() && super.canDragTo(slot);
    }

    @Override
    @ParametersAreNonnullByDefault
    public boolean stillValid(Player player) {
        if (player instanceof ServerPlayer && tesseractTile != null && tesseractTile.getChannel() != channel) return false;
        if (channel.isRemoved()) {
            if (panelItemSlotIndex >= 0) {
                CustomData.update(DataComponents.CUSTOM_DATA, panelItem, nbt -> nbt.remove("channel"));
            } else tesseractTile.setChannel(null, -1);
            openChannelScreen();
        }
        if (panelItemSlotIndex >= 0) return panelItem == player.getInventory().getItem(panelItemSlotIndex);
        else return !tesseractTile.isRemoved() &&
                player.distanceToSqr(blockPos.getX() + 0.5D, blockPos.getY() + 0.5D, blockPos.getZ() + 0.5D) <= 32.0D;
    }


    //覆写

    @Override
    @ParametersAreNonnullByDefault
    public void removed(Player player) {
        if (level.isClientSide) return;
        if (!channel.isRemoved()) ((ServerChannel) channel).removeListener((ServerPlayer) player, this);
        super.removed(player);
        clearCraftSlots();
        if (panelItemSlotIndex >= 0) {
            //locked 的空值检测在物品上，保证到menu的不会空
            CustomData.update(DataComponents.CUSTOM_DATA, panelItem, nbt -> {
                if (!nbt.getBooleanOr("locked", false)) {
                    nbt.putBoolean("locked", locked);
                    nbt.putBoolean("craftingMode", craftingMode);
                    nbt.putString("filter", filter);
                    nbt.putByte("sortType", sortType);
                    nbt.putByte("viewType", viewType);
                    if (channel.isRemoved()) nbt.remove("channel");
                }
            });
        } else {
            if (!tesseractTile.isLocked()) saveBlock();
        }
    }

    private void openChannelScreen() {
        if (locked) return;
        if (panelItemSlotIndex >= 0) {
            committee.nova.mods.avaritia.init.handler.NetworkHandler.openScreen((ServerPlayer) player,
                    new ChannelSelectMenuProvider(new ItemChannelTerminal(player.getInventory(), panelItem, panelItemSlotIndex)),
                    buf -> {
                    }
            );
        } else committee.nova.mods.avaritia.init.handler.NetworkHandler.openScreen((ServerPlayer) player, new ChannelSelectMenuProvider(tesseractTile), buf -> {
        });
    }


    @Override
    @ParametersAreNonnullByDefault
    public void slotsChanged(Container container) {
        if (level.isClientSide()) return;
        CraftingInput input = craftSlots.asCraftInput();
        if (lastCraftingRecipe != null && lastCraftingRecipe.value().matches(input, level)) {
            resultSlots.setRecipeUsed(lastCraftingRecipe);
            resultSlots.setItem(0, lastCraftingRecipe.value().assemble(input));
            return;
        }
        Optional<RecipeHolder<CraftingRecipe>> optional = ((ServerLevel) level).recipeAccess().getSynchronizedRecipes().getFirstMatch(RecipeType.CRAFTING, input, level);
        if (optional.isPresent()) {
            RecipeHolder<CraftingRecipe> holder = optional.get();
            resultSlots.setRecipeUsed(holder);
            resultSlots.setItem(0, holder.value().assemble(input));
            lastCraftingRecipe = holder;
        } else {
            resultSlots.setRecipeUsed(null);
            resultSlots.setItem(0, ItemStack.EMPTY);
        }
    }

    public void receivedRecipe(String recipeId, boolean maxTransfer) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        RecipeManager manager = serverLevel.getServer().getRecipeManager();
        Optional<RecipeHolder<?>> optional = manager.byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(recipeId)));
        if (optional.isEmpty()) return;
        Inventory inventory = player.getInventory();
        if (!(optional.get().value() instanceof CraftingRecipe craftingRecipe)) return;
        @SuppressWarnings("unchecked")
        RecipeHolder<CraftingRecipe> craftingHolder = (RecipeHolder<CraftingRecipe>) optional.get();

        craftingMode = true;
        clearCraftSlots();
        slotsChanged(craftSlots);

        List<Ingredient> ingredients = craftingRecipe.placementInfo().ingredients();
        //无nbt物品的可用数量
        HashMap<Item, Long> itemAmount = new HashMap<>();
        //无nbt物品的份数
        HashMap<Item, Integer> itemP = new HashMap<>();
        //背包物品计数器
        InvItemCounter invItemCounter = null;
        //ingredients对应的首选物品,null无可用，air为nbt.
        ArrayList<Item> itemChosen = new ArrayList<>();
        //统计上面需要的内容
        for (Ingredient ingredient : ingredients) {
            //空槽跳过
            if (ingredient.isEmpty()) {
                itemChosen.add(null);
                continue;
            }
            //此槽允许的物品列
            List<ItemStack> stacks = ingredient.items().map(ItemStack::new).toList();
            long markCount = 0;
            Item markItem = null;
            boolean hasNbtItem = false;
            for (ItemStack stack : stacks) {
                //不统计nbt
                if (!stack.getComponentsPatch().isEmpty()) {
                    hasNbtItem = true;
                } else {
                    //边统计边确认此槽可以使用的物品里数量最大的那一种
                    Item item = stack.getItem();
                    long count;
                    if (itemAmount.containsKey(item)) count = itemAmount.get(item);
                    else {
                        count = channel.getRealItemAmount(StorageUtils.getItemId(item));
                        //9个合成格极限这么多，够了就没必要继续统计了。
                        if (count < 576) {
                            if (invItemCounter == null) invItemCounter = new InvItemCounter(inventory);
                            count += invItemCounter.getCount(item);
                        }
                        itemAmount.put(item, count);
                    }
                    if (count > markCount) {
                        markCount = count;
                        markItem = item;
                    }
                    if (itemP.containsKey(item)) itemP.replace(item, itemP.get(item) + 1);
                    else itemP.put(item, 1);
                }
            }
            if (markItem == null && hasNbtItem) {
                itemChosen.add(Items.AIR);
            } else itemChosen.add(markItem);
        }

        //先填充一次，如果连填充单个都不够，那就不需要继续了。
        CraftingRecipeGridIndexGetter recipeSlotIndexGetter = new CraftingRecipeGridIndexGetter(craftingRecipe);
        for (int i = 0; i < itemChosen.size(); i++) {
            int gridIndex = recipeSlotIndexGetter.get();
            Item item = itemChosen.get(i);
            if (item == null) continue;
            if (item.equals(Items.AIR)) {
                //代表此处物品需要nbt
                Ingredient ingredient = ingredients.get(i);
                for (ItemStack stack : ingredient.items().map(ItemStack::new).toList()) {
                    //无nbt的踢开
                    if (stack.getComponentsPatch().isEmpty()) continue;
                    if (invItemCounter == null) invItemCounter = new InvItemCounter(inventory);
                    Integer[] itemIndex = invItemCounter.getNbtItemIndex();
                    //玩家库存物品与目标对比，flag用于跳出双层循环。
                    boolean flag = false;
                    for (Integer index : itemIndex) {
                        ItemStack stack2 = inventory.getItem(index);
                        if (stack2.isEmpty()) continue;
                        if (ItemStack.isSameItemSameComponents(stack, stack2)) {
                            if (stack2.getCount() == 1) {
                                craftSlots.setItem(gridIndex, stack2);
                                inventory.setItem(index, ItemStack.EMPTY);
                            } else {
                                ItemStack newStack = stack2.copy();
                                newStack.setCount(1);
                                craftSlots.setItem(gridIndex, newStack);
                                stack2.grow(-1);
                            }
                            flag = true;
                            break;
                        }
                    }
                    if (flag) break;
                }
            } else {
                if (channel.getRealItemAmount(StorageUtils.getItemId(item)) > 0) {
                    craftSlots.setItem(gridIndex, new ItemStack(item));
                    channel.removeItem(StorageUtils.getItemId(item), 1);
                } else {
                    if (invItemCounter == null) invItemCounter = new InvItemCounter(inventory);
                    Integer[] itemIndex = invItemCounter.getNoNbtItemIndex();
                    for (Integer index : itemIndex) {
                        ItemStack stack = inventory.getItem(index);
                        if (stack.isEmpty()) continue;
                        if (stack.getItem().equals(item)) {
                            if (stack.getCount() == 1) {
                                craftSlots.setItem(gridIndex, stack);
                                inventory.setItem(index, ItemStack.EMPTY);
                            } else {
                                craftSlots.setItem(gridIndex, new ItemStack(item));
                                stack.grow(-1);
                            }
                            break;
                        }
                    }
                }
            }
        }

        if (!craftingRecipe.matches(craftSlots.asCraftInput(), level)) return;
        if (maxTransfer) {
            for (int i = 0; i < 9; i++) {
                ItemStack itemStack = craftSlots.getItem(i);
                if (itemStack.isEmpty() || !itemStack.getComponentsPatch().isEmpty() || itemStack.getMaxStackSize() == 1) continue;
                Item item = itemStack.getItem();
                String itemId = StorageUtils.getItemId(item);
                long amount = itemAmount.getOrDefault(item, 0L);
                int p = itemP.getOrDefault(item, 0);
                int targetCount = (int) Long.min(itemStack.getMaxStackSize(), amount / p);
                if (targetCount < 2) continue;
                int channelHas = channel.getItemAmount(itemId);
                if (channelHas >= targetCount) {
                    channel.removeItem(itemId, targetCount - itemStack.getCount());
                    itemStack.setCount(targetCount);
                } else {
                    if (channelHas > 0) {
                        channel.removeItem(itemId, channelHas);
                        itemStack.setCount(itemStack.getCount() + channelHas);
                    }
                    if (invItemCounter == null) invItemCounter = new InvItemCounter(inventory);
                    Integer[] itemIndex = invItemCounter.getNoNbtItemIndex();
                    for (Integer index : itemIndex) {
                        ItemStack invStack = inventory.getItem(index);
                        if (invStack.isEmpty() || !invStack.getComponentsPatch().isEmpty()) continue;
                        if (item.equals(invStack.getItem())) {
                            int invCount = invStack.getCount();
                            if (itemStack.getCount() + invCount > targetCount) {
                                int j = itemStack.getCount() + invCount - targetCount;
                                invStack.setCount(j);
                                itemStack.setCount(targetCount);
                            } else {
                                inventory.setItem(index, ItemStack.EMPTY);
                                itemStack.grow(invCount);
                                if (itemStack.getCount() >= targetCount) break;
                            }
                        }
                    }
                }
            }
        }

        //解决合成表冲突
        CraftingInput craftInput = craftSlots.asCraftInput();
        Optional<RecipeHolder<CraftingRecipe>> optional1 = manager.getRecipeFor(RecipeType.CRAFTING, craftInput, level);
        if (optional1.isPresent()) {
            RecipeHolder<CraftingRecipe> currentRecipe = optional1.get();
            if (currentRecipe.value() != craftingRecipe) {
                if (craftingRecipe.matches(craftInput, level)) {
                    resultSlots.setRecipeUsed(craftingHolder);
                    lastCraftingRecipe = craftingHolder;
                    resultSlots.setItem(0, craftingRecipe.assemble(craftInput));
                }
            }
        } else resultSlots.setItem(0, ItemStack.EMPTY);
    }

    public void receivedRecipe(Map<String, Integer> itemNeed) {
        itemNeed.forEach((s, integer) -> {
            ItemStack itemStack = channel.takeItem(s, integer);
            if (itemStack.isEmpty()) return;
            savePushToInventory(itemStack);
        });
    }

    private void craftToChannel(int max) {
        ItemStack resultItem = resultSlots.getItem(0).copy();
        if (resultItem.isEmpty() || !resultItem.getComponentsPatch().isEmpty()) return;

        RecipeHolder<?> holder = resultSlots.getRecipeUsed();
        if (holder != null && holder.value() instanceof CraftingRecipe) {

            int maxTry = max % resultItem.getCount() > 0 ? max / resultItem.getCount() + 1 : max / resultItem.getCount();

            int count = resultItem.getCount() * doCraft(resultItem, maxTry);
            long notInCount = count - channel.addItem(StorageUtils.getItemId(resultItem.getItem()), count);
            if (notInCount > 0) {
                resultItem.setCount((int) notInCount);
                pushToInventory(resultItem);
            }
        }
    }

    //合成相关

    private void craftToInventory(int max) {
        ItemStack resultItem = resultSlots.getItem(0).copy();
        if (resultItem.isEmpty()) return;

        RecipeHolder<?> holder = resultSlots.getRecipeUsed();
        if (holder != null && holder.value() instanceof CraftingRecipe) {

            int maxTry1 = max % resultItem.getCount() > 0 ? max / resultItem.getCount() + 1 : max / resultItem.getCount();
            int maxSpace = 0;
            int maxStackSize = resultItem.getMaxStackSize();
            for (int i = 0; i < 36; i++) {
                ItemStack slotStack = player.getInventory().getItem(i);
                if (slotStack.isEmpty()) maxSpace += maxStackSize;
                else if (maxStackSize > 1 && ItemStack.isSameItemSameComponents(resultItem, slotStack)) {
                    maxSpace = maxSpace + maxStackSize - slotStack.getCount();
                }
            }
            if (maxSpace <= 0) return;
            int maxTry2 = maxSpace / resultItem.getCount();
            int maxTry = Integer.min(maxTry1, maxTry2);

            int count = resultItem.getCount() * doCraft(resultItem, maxTry);
            resultItem.setCount(count);
            savePushToInventory(resultItem);
        }
    }

    private void craftAndDrop(int max) {
        ItemStack resultItem = resultSlots.getItem(0).copy();
        if (resultItem.isEmpty()) return;

        RecipeHolder<?> holder = resultSlots.getRecipeUsed();
        if (holder != null && holder.value() instanceof CraftingRecipe) {

            int maxTry = max % resultItem.getCount() > 0 ? max / resultItem.getCount() + 1 : max / resultItem.getCount();

            int count = resultItem.getCount() * doCraft(resultItem, maxTry);
            resultItem.setCount(count);
            player.drop(resultItem, false, Prediction.SERVER_ONLY);
        }
    }

    /**
     * 进行合成，此处未产出产物。
     *
     * @param resultItem 产物
     * @param maxTry     最大合成次数
     * @return 成功合成的次数
     */
    private int doCraft(ItemStack resultItem, int maxTry) {

        int remainingCraftTry = maxTry - tryFastCraft(maxTry);

        if (remainingCraftTry > 0) {
            ArrayList<ItemStack> beforeItems = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                beforeItems.add(i, craftSlots.getItem(i).copy());
            }
            InvItemCounter invItemCounter = null;
            while (remainingCraftTry > 0) {
                //补充物品
                if (remainingCraftTry > 1) {
                    for (int i = 0; i < 9; i++) {
                        ItemStack craftingStack = craftSlots.getItem(i);
                        int maxStackSize = craftingStack.getMaxStackSize();
                        if (craftingStack.isEmpty() || maxStackSize == 1) continue;
                        if (craftingStack.getCount() < 2) {
                            if (craftingStack.getComponentsPatch().isEmpty()) {
                                int channelAmount = channel.getItemAmount(StorageUtils.getItemId(craftingStack.getItem()));
                                if (channelAmount >= maxStackSize - 1) {
                                    craftingStack.setCount(maxStackSize);
                                    channel.removeItem(StorageUtils.getItemId(craftingStack.getItem()), maxStackSize - 1);
                                } else {
                                    if (channelAmount > 0) {
                                        channel.removeItem(StorageUtils.getItemId(craftingStack.getItem()), channelAmount);
                                        craftingStack.setCount(channelAmount + 1);
                                    }
                                    if (invItemCounter == null)
                                        invItemCounter = new InvItemCounter(player.getInventory());
                                    if (invItemCounter.getCount(craftingStack.getItem()) <= 0) continue;
                                    Integer[] noNbtItemIndex = invItemCounter.getNoNbtItemIndex();
                                    for (Integer integer : noNbtItemIndex) {
                                        applyFromInvIndex(craftingStack, integer);
                                    }
                                }
                            }
                        }
                    }
                }
                //合成一次
                slots.get(RESULT_SLOT).onTake(player, resultItem);
                remainingCraftTry--;
                if (!isSameResul(resultItem)) {
                    if (!fixItems(resultItem, beforeItems)) break;
                }
            }
        }
        return maxTry - remainingCraftTry;
    }

    /**
     * 进行快速合成，此处会扣掉频道材料，但未产出合成物。
     *
     * @param maxTry 最大合成次数
     * @return 已经合成的次数
     */
    private int tryFastCraft(int maxTry) {
        HashMap<Item, Integer> itemMap = new HashMap<>();
        boolean canFastCraft = true;
        for (int i = 0; i < 9; i++) {
            ItemStack slotStack = craftSlots.getItem(i);
            if (slotStack.isEmpty()) continue;
            if (!slotStack.getComponentsPatch().isEmpty() || slotStack.getItem().getCraftingRemainder() != null) {
                canFastCraft = false;
                break;
            }
            if (itemMap.containsKey(slotStack.getItem()))
                itemMap.replace(slotStack.getItem(), itemMap.get(slotStack.getItem()) + 1);
            else itemMap.put(slotStack.getItem(), 1);
        }

        if (canFastCraft) {
            int canTry = maxTry;
            for (Map.Entry<Item, Integer> entry : itemMap.entrySet()) {
                Item item = entry.getKey();
                Integer integer = entry.getValue();
                int needAmount = integer * canTry;
                int has = channel.getItemAmount(StorageUtils.getItemId(item));
                if (has >= needAmount) continue;
                canTry = has / integer;
                if (canTry == 0) break;
            }
            if (canTry > 0) {
                for (Map.Entry<Item, Integer> entry : itemMap.entrySet()) {
                    Item item = entry.getKey();
                    Integer integer = entry.getValue();
                    channel.removeItem(StorageUtils.getItemId(item), (long) integer * canTry);
                }
            }
            return canTry;
        }
        return 0;
    }

    /**
     * 修复并补充物品到合成格，若返回失败应该中断合成。
     *
     * @param resultItem  期望结果
     * @param beforeItems 期望合成格
     * @return 是否成功
     */
    private boolean fixItems(ItemStack resultItem, ArrayList<ItemStack> beforeItems) {
        //补充物品到合成格
        for (int i = 0; i < 9; i++) {
            ItemStack craftingStack = craftSlots.getItem(i);
            ItemStack needStack = beforeItems.get(i);
            if (ItemStack.isSameItemSameComponents(craftingStack, needStack)) continue;
            if (!craftingStack.isEmpty()) {
                channel.addItem(craftingStack);
                if (!craftingStack.isEmpty()) moveItemStackTo(craftingStack, PLAYER_START, PLAYER_END - 9, false);
                if (!craftingStack.isEmpty()) moveItemStackTo(craftingStack, PLAYER_END - 9, PLAYER_END, false);
                if (!craftingStack.isEmpty()) return false;
            }
            if (!needStack.isEmpty()) {
                if (!needStack.getComponentsPatch().isEmpty()) moveSameItemToCraftingSlot(i, needStack);
                else {
                    int channelHas = channel.getItemAmount(StorageUtils.getItemId(needStack.getItem()));
                    if (channelHas >= needStack.getMaxStackSize()) {
                        craftSlots.setItem(i, channel.takeItem(StorageUtils.getItemId(needStack.getItem()), needStack.getMaxStackSize()));
                    } else if (channelHas == 0) {
                        moveSameItemToCraftingSlot(i, needStack);
                    } else {
                        craftSlots.setItem(i, channel.takeItem(StorageUtils.getItemId(needStack.getItem()), channelHas));
                        fillStackFromInventory(craftSlots.getItem(i));
                    }
                }
            }
            if (isSameResul(resultItem)) return true;
        }
        //如补充后还是不可以合，就均摊一下合成槽物品。
        if (!isSameResul(resultItem)) {
            ArrayList<ItemStack> itemMark = new ArrayList<>();
            ArrayList<ItemStack> itemAmount = new ArrayList<>();
            beforeItems.forEach(beforeItem -> {
                if (beforeItem.isEmpty()) return;
                if (itemMark.size() == 0) {
                    ItemStack inItem = beforeItem.copy();
                    inItem.setCount(1);
                    itemMark.add(inItem);
                } else {
                    boolean flag = true;
                    for (ItemStack itemStack : itemMark) {
                        if (ItemStack.isSameItemSameComponents(beforeItem, itemStack)) {
                            itemStack.setCount(itemStack.getCount() + 1);
                            flag = false;
                            break;
                        }
                    }
                    if (flag) {
                        ItemStack inItem = beforeItem.copy();
                        inItem.setCount(1);
                        itemMark.add(inItem);
                    }
                }
            });
            for (int i = 0; i < 9; i++) {
                ItemStack slotItem = craftSlots.getItem(i);
                if (slotItem.isEmpty()) continue;
                if (itemAmount.size() == 0) {
                    ItemStack inItem = slotItem.copy();
                    itemAmount.add(inItem);
                } else {
                    boolean flag = true;
                    for (ItemStack itemStack : itemAmount) {
                        if (ItemStack.isSameItemSameComponents(slotItem, itemStack)) {
                            itemStack.setCount(itemStack.getCount() + slotItem.getCount());
                            flag = false;
                            break;
                        }
                    }
                    if (flag) {
                        ItemStack inItem = slotItem.copy();
                        itemAmount.add(inItem);
                    }
                }
                craftSlots.setItem(i, ItemStack.EMPTY);
            }
            for (int i = 0; i < 9; i++) {
                ItemStack beforeStack = beforeItems.get(i);
                if (beforeStack.isEmpty()) continue;
                ItemStack p = ItemStack.EMPTY;
                ItemStack amount = ItemStack.EMPTY;
                for (ItemStack itemStack : itemMark) {
                    if (ItemStack.isSameItemSameComponents(beforeStack, itemStack)) {
                        p = itemStack;
                        break;
                    }
                }
                for (ItemStack itemStack : itemAmount) {
                    if (ItemStack.isSameItemSameComponents(beforeStack, itemStack)) {
                        amount = itemStack;
                        break;
                    }
                }
                if (p.isEmpty() || amount.isEmpty()) continue;
                ItemStack newStack = beforeStack.copy();
                int count = amount.getCount() / p.getCount();
                newStack.setCount(count);
                craftSlots.setItem(i, newStack);
                amount.setCount(amount.getCount() - count);
                p.setCount(p.getCount() - 1);
            }
        }
        //返回是否成功
        return isSameResul(resultItem);
    }

    private void pushToInventory(ItemStack itemStack) {
        moveItemStackTo(itemStack, PLAYER_START, PLAYER_END - 9, false);
        if (!itemStack.isEmpty()) moveItemStackTo(itemStack, PLAYER_END - 9, PLAYER_END, false);
        if (!itemStack.isEmpty()) player.drop(itemStack, false, Prediction.SERVER_ONLY);
    }

    private void savePushToInventory(ItemStack itemStack) {
        int loops = itemStack.getCount() / itemStack.getMaxStackSize();
        for (int i = 0; i < loops; i++) {
            ItemStack newStack = itemStack.copy();
            newStack.setCount(itemStack.getMaxStackSize());
            itemStack.setCount(itemStack.getCount() - itemStack.getMaxStackSize());
            pushToInventory(newStack);
        }
        if (itemStack.getCount() > 0) pushToInventory(itemStack);
    }

    private void fillStackFromInventory(ItemStack stack) {
        int maxStackSize = stack.getMaxStackSize();
        for (int i = 9; i < 36; i++) {
            applyNbtFromInvIndex(stack, i);
            if (stack.getCount() >= maxStackSize) break;
        }
        if (stack.getCount() < maxStackSize) for (int i = 0; i < 9; i++) {
            applyNbtFromInvIndex(stack, i);
            if (stack.getCount() >= maxStackSize) break;
        }
    }

    private void applyFromInvIndex(ItemStack itemStack, int slotId) {
        if (itemStack.getItem().equals(player.getInventory().getItem(slotId).getItem())) {
            ItemStack otherStack = player.getInventory().getItem(slotId);
            int needAmount = itemStack.getMaxStackSize() - itemStack.getCount();
            if (otherStack.getCount() > needAmount) {
                itemStack.setCount(itemStack.getMaxStackSize());
                otherStack.setCount(otherStack.getCount() - needAmount);
            } else {
                itemStack.setCount(itemStack.getCount() + otherStack.getCount());
                player.getInventory().setItem(slotId, ItemStack.EMPTY);
            }
        }
    }

    private void applyNbtFromInvIndex(ItemStack itemStack, int slotId) {
        if (ItemStack.isSameItemSameComponents(itemStack, player.getInventory().getItem(slotId))) {
            ItemStack otherStack = player.getInventory().getItem(slotId);
            int needAmount = itemStack.getMaxStackSize() - itemStack.getCount();
            if (otherStack.getCount() > needAmount) {
                itemStack.setCount(itemStack.getMaxStackSize());
                otherStack.setCount(otherStack.getCount() - needAmount);
            } else {
                itemStack.setCount(itemStack.getCount() + otherStack.getCount());
                player.getInventory().setItem(slotId, ItemStack.EMPTY);
            }
        }
    }

    private void moveSameItemToCraftingSlot(int slotIndex, ItemStack stack) {
        //目标通常叠堆为一
        boolean flag = true;
        for (int i = 9; i < 36; i++) {
            ItemStack otherStack = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, otherStack)) {
                craftSlots.setItem(slotIndex, otherStack);
                player.getInventory().setItem(i, ItemStack.EMPTY);
                flag = false;
                break;
            }
        }
        if (flag) for (int i = 0; i < 9; i++) {
            ItemStack otherStack = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, otherStack)) {
                craftSlots.setItem(slotIndex, otherStack);
                player.getInventory().setItem(i, ItemStack.EMPTY);
                break;
            }
        }
    }

    private boolean isSameResul(ItemStack itemStack) {
        return ItemStack.isSameItemSameComponents(resultSlots.getItem(0), itemStack) && resultSlots.getItem(0).getCount() == itemStack.getCount();
    }

    private StorageViewers.ManualUpdate manualStorageUpdate() {
        return channel instanceof ServerChannel storage ? storage.manualUpdate() : null;
    }

}
