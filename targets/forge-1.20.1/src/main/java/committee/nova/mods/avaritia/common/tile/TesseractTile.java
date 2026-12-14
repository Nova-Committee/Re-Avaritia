package committee.nova.mods.avaritia.common.tile;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.common.tile.BaseTileEntity;
import committee.nova.mods.avaritia.api.util.lang.Localizable;
import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.common.menu.TesseractChannelMenu;
import committee.nova.mods.avaritia.common.net.channel.ChannelAction;
import committee.nova.mods.avaritia.common.net.channel.S2CChannelActionPack;
import committee.nova.mods.avaritia.core.channel.*;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.init.registry.ModTileEntities;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.common.util.NonNullSupplier;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.UUID;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2025/1/31 15:28
 * @Description:
 */
public class TesseractTile extends BaseTileEntity implements IChannelTerminal {
    private final int slotIndex;
    @Getter
    private UUID owner;
    @Getter
    private boolean locked = false;
    @Getter
    private boolean craftingMode = false;
    @Getter
    private String filter = "";
    @Getter
    private byte sortType = 4;
    @Getter
    private byte viewType = 0;
    @Getter
    private UUID channelOwner;
    @Getter
    private int channelID = -1;
    private String channelGeneration = "";
    private final HashSet<ServerPlayer> channelSelectors = new HashSet<>();

    private ServerChannel channel = NullChannel.INSTANCE;
    @Getter
    private LazyOptional<?> capability = LazyOptional.empty();
    private LazyOptional<?> channelStorageCapability = LazyOptional.empty();


    public TesseractTile(BlockPos pos, BlockState state) {
        super(ModTileEntities.tesseract_tile.get(), pos, state);
        this.slotIndex = -2;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TesseractTile blockEntity) {
        ServerChannel channel = blockEntity.getChannel();
        if (!channel.isRemoved() && state.getValue(BlockStateProperties.WATERLOGGED)) {
            channel.addFluid(new FluidStack(Fluids.WATER, 1_000));
        }
    }

    @Override
    public void load(@NotNull CompoundTag pTag) {
        if (pTag.contains("owner")) {
            owner = pTag.getUUID("owner");
            locked = pTag.getBoolean("locked");
        }
        if (pTag.contains("craftingMode")) craftingMode = pTag.getBoolean("craftingMode");
        if (pTag.contains("filter")) filter = pTag.getString("filter");
        if (pTag.contains("sortType")) sortType = pTag.getByte("sortType");
        if (pTag.contains("viewType")) viewType = pTag.getByte("viewType");
        CompoundTag channel = pTag.getCompound("channel");
        channelOwner = channel.hasUUID("channelOwner") ? channel.getUUID("channelOwner") : null;
        channelID = channelOwner == null ? -1 : channel.getInt("channelID");
        channelGeneration = channel.getString("generation");
        bindChannel();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        bindChannel();
    }

    /** The lock indicator must not clear a binding or update capabilities. */
    public ServerChannel peekChannel() {
        ServerChannelManager manager = ServerChannelManager.getInstance();
        return manager == null || channelOwner == null ? NullChannel.INSTANCE
                : manager.getBoundChannel(channelOwner, channelID, channelGeneration);
    }

    private void bindChannel() {
        if (level == null || level.isClientSide) return;
        ServerChannelManager manager = ServerChannelManager.getInstance();
        if (manager == null) return;
        ServerChannel resolved = manager.getBoundChannel(channelOwner, channelID, channelGeneration);
        if (channelOwner != null && resolved.isRemoved()) clearBinding();
        setResolvedChannel(resolved);
    }

    public ServerChannel getChannel() {
        bindChannel();
        return channel;
    }

    private void setResolvedChannel(ServerChannel resolved) {
        if (channel == resolved) return;
        channel = resolved;
        var previous = capability;
        capability = resolved.isRemoved() ? LazyOptional.empty() : LazyOptional.of(() -> resolved);
        if (!resolved.isRemoved()) resolved.attachTerminalCapability(capability);
        invalidateChannelStorageCapability();
        previous.invalidate();
    }

    /** A channel-aware optional view supplied by an installed storage integration. */
    public <T> LazyOptional<T> channelStorageCapability(NonNullSupplier<T> storage) {
        ServerChannel resolved = getChannel();
        if (!channelStorageCapability.isPresent()) {
            channelStorageCapability = LazyOptional.of(storage);
            if (!resolved.isRemoved()) resolved.attachTerminalCapability(channelStorageCapability);
        }
        return channelStorageCapability.cast();
    }

    public void invalidateChannelStorageCapability() {
        var previous = channelStorageCapability;
        channelStorageCapability = LazyOptional.empty();
        previous.invalidate();
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag pTag) {
        if (owner != null) {
            pTag.putUUID("owner", owner);
            pTag.putBoolean("locked", locked);
        }
        pTag.putBoolean("craftingMode", craftingMode);
        pTag.putString("filter", filter);
        pTag.putByte("sortType", sortType);
        pTag.putByte("viewType", viewType);
        if (channelOwner != null && channelID >= 0) {
            CompoundTag channel = new CompoundTag();
            channel.putUUID("channelOwner", channelOwner);
            channel.putInt("channelID", channelID);
            if (!channelGeneration.isEmpty()) channel.putString("generation", channelGeneration);
            pTag.put("channel", channel);
        }
    }

    @Override
    public @NotNull AbstractContainerMenu createMenu(int pContainerId, @NotNull Inventory pInventory, @NotNull Player pPlayer) {
        return new TesseractMenu(pContainerId, pInventory.player, this, slotIndex);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Localizable.of("block.avaritia.tesseract").build();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER
                || cap == ForgeCapabilities.FLUID_HANDLER
                || cap == ForgeCapabilities.ENERGY) {
            return isRemoved() || getChannel().isRemoved() ? LazyOptional.empty() : capability.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public UUID getTerminalOwner() {
        return owner == null ? Const.AVARITIA_FAKE_PLAYER.getId() : owner;
    }

    @Override
    public @Nullable ChannelInfo getChannelInfo() {
        bindChannel();
        if (channelOwner != null && channelID >= 0) return new ChannelInfo(channelOwner, channelID);
        return null;
    }

    @Override
    public void setChannel(UUID owner, int id) {
        if (owner == null || id < 0) {
            clearBinding();
            return;
        }
        if (level == null || level.isClientSide) return;
        ServerChannelManager manager = ServerChannelManager.getInstance();
        if (manager == null) return;
        ServerChannel resolved = manager.getChannel(owner, id);
        if (resolved.isRemoved()) return;
        channelOwner = owner;
        channelID = id;
        channelGeneration = resolved.generation();
        setResolvedChannel(resolved);
        setChanged();
        activeSelectors().forEach(player -> ServerChannelManager.sendChannelSet(player, getTerminalOwner(), owner, id));
    }

    private void clearBinding() {
        channelOwner = null;
        channelID = -1;
        channelGeneration = "";
        setResolvedChannel(NullChannel.INSTANCE);
        setChanged();
    }

    @Override
    public void removeChannel(ServerPlayer actor) {
        if (getChannelInfo() == null) return;
        if (channelOwner.equals(actor.getUUID()) || channelOwner.equals(Const.AVARITIA_FAKE_PLAYER.getId())) {
            if (!ServerChannelManager.getInstance().tryRemoveChannel(channelOwner, channelID)) return;
            clearBinding();
            activeSelectors().forEach(player -> NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CChannelActionPack(ChannelAction.SET, (byte) -1, "", -1)));
        }
    }

    @Override
    public void renameChannel(ServerPlayer actor, String name) {
        if (getChannelInfo() == null) return;
        if (actor.getUUID().equals(channelOwner) || channelOwner.equals(Const.AVARITIA_FAKE_PLAYER.getId()))
            ServerChannelManager.getInstance().renameChannel(new ChannelInfo(channelOwner, channelID), name);
    }

    private HashSet<ServerPlayer> activeSelectors() {
        channelSelectors.removeIf(player -> !(player.containerMenu instanceof TesseractChannelMenu menu)
                || menu.terminal != this || player.level().getServer().getPlayerList().getPlayer(player.getUUID()) != player);
        return channelSelectors;
    }

    @Override
    public void addChannelSelector(ServerPlayer player) {
        channelSelectors.add(player);
        if (getChannelInfo() == null) return;
        ServerChannelManager.sendChannelSet(player, getTerminalOwner(), channelOwner, channelID);
    }

    @Override
    public void removeChannelSelector(ServerPlayer player) {
        channelSelectors.remove(player);
    }

    @Override
    public boolean stillValid() {
        return !isRemoved();
    }

    @Override
    public void tryReOpenMenu(ServerPlayer player) {
        if (getChannelInfo() != null) this.getBlockState().use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(
                new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5), Direction.UP, worldPosition, false));
    }

    public void inhaleItem(ItemEntity itemEntity) {
        ServerChannel channel = getChannel();
        if (channel.isRemoved()) return;
        ItemStack itemStack = itemEntity.getItem();
        channel.addItem(itemStack);
        if (!itemStack.isEmpty()) {
            BlockPos blockPos = getBlockPos();
            itemEntity.teleportTo(blockPos.getX() + 0.5, blockPos.getY() - 0.26, blockPos.getZ() + 0.5);
            itemEntity.setDeltaMovement(0, -0.1, 0);
        }
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        this.setChanged();
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
        this.setChanged();
    }

    public void setCraftingMode(Boolean craftingMode) {
        this.craftingMode = craftingMode;
        this.setChanged();
    }

    public void setFilter(String filter) {
        this.filter = filter;
        this.setChanged();
    }

    public void setSortType(byte sortType) {
        this.sortType = sortType;
        this.setChanged();
    }

    public void setViewType(byte viewType) {
        this.viewType = viewType;
        this.setChanged();
    }

}
