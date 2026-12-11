package committee.nova.mods.avaritia.core.channel;

import committee.nova.mods.avaritia.util.StorageUtils;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;

/**
 * @Project: Avaritia
 * @author cnlimiter
 * @CreateTime: 2025/2/28 02:59
 * @Description:
 */
public abstract class Channel implements IItemHandler, IFluidHandler, IEnergyStorage {
    public static final String FORGE_ENERGY_ID = "avaritia:forge_energy";

    private String channelName = "UnName";
    //TODO:鍏煎mek姘斾綋鍜屽叾浠栬兘閲?
    public final HashMap<String, Long> storageItems = new HashMap<>();
    public final HashMap<String, Long> storageFluids = new HashMap<>();
    public final HashMap<String, Long> storageEnergies = new HashMap<>();
    private String[] itemKeys = new String[]{};
    private String[] fluidKeys = new String[]{};
    private ItemStack[] slotItemTemp = {ItemStack.EMPTY};
    private FluidStack[] slotFluidTemp = {FluidStack.EMPTY};
    public final int maxChannelSize = 2000;

    public Channel() {
    }

    public void onItemChanged(String itemId, boolean listChanged) {
        if (listChanged) updateItemKeys();
    }

    public void onFluidChanged(String fluidId, boolean listChanged) {
        if (listChanged) updateFluidKeys();
    }

    public abstract void onEnergyChanged(String energyId, boolean listChanged);

    public void updateItemKeys() {
        itemKeys = storageItems.keySet().toArray(new String[]{});
        slotItemTemp = new ItemStack[itemKeys.length];
        for (int i = 0; i < itemKeys.length; i++) slotItemTemp[i] = new ItemStack(StorageUtils.getItem(itemKeys[i]));
    }

    public void updateFluidKeys() {
        fluidKeys = storageFluids.keySet().toArray(new String[]{});
        slotFluidTemp = new FluidStack[fluidKeys.length];
        for (int i = 0; i < fluidKeys.length; i++)
            slotFluidTemp[i] = new FluidStack(StorageUtils.getFluid(fluidKeys[i]), 1);
    }

    public int getChannelSize() {
        return storageItems.size() + storageFluids.size() + storageEnergies.size();
    }

    public boolean hasItem(String item) {
        return storageItems.containsKey(item);
    }

    public int getItemAmount(String item) {
        return (int) Long.min(Integer.MAX_VALUE, storageItems.getOrDefault(item, 0L));
    }

    public long getRealItemAmount(String item) {
        return storageItems.getOrDefault(item, 0L);
    }

    public int getFluidAmount(String fluid) {
        return (int) Long.min(Integer.MAX_VALUE, storageFluids.getOrDefault(fluid, 0L));
    }

    public long getRealFluidAmount(String fluid) {
        return storageFluids.getOrDefault(fluid, 0L);
    }

    public int getFEAmount() {
        return (int) Long.min(Integer.MAX_VALUE, storageEnergies.getOrDefault(FORGE_ENERGY_ID, 0L));
    }

    public long getRealFEAmount() {
        return storageEnergies.getOrDefault(FORGE_ENERGY_ID, 0L);
    }

    public int getStorageEnergy(String energyId) {
        return (int) Long.min(Integer.MAX_VALUE, storageEnergies.getOrDefault(energyId, 0L));
    }

    public long getRealEnergyAmount(String energyId) {
        return storageEnergies.getOrDefault(energyId, 0L);
    }

    public int getStorageAmount(Item item) {
        return (int) Long.min(Integer.MAX_VALUE, storageItems.getOrDefault(StorageUtils.getItemId(item), 0L));
    }

    public int getStorageAmount(Fluid fluid) {
        return (int) Long.min(Integer.MAX_VALUE, storageFluids.getOrDefault(StorageUtils.getFluidId(fluid), 0L));
    }

    public int canStorageAmount(ItemStack itemStack) {
        if (!itemStack.isComponentsPatchEmpty()) return 0;
        long a = storageItems.getOrDefault(StorageUtils.getItemId(itemStack.getItem()), 0L);
        if (a == 0L) {
            if (getChannelSize() >= maxChannelSize) return 0;
            else return Integer.MAX_VALUE;
        }
        return (int) Math.min(Integer.MAX_VALUE, Long.MAX_VALUE - a);
    }

    public int canStorageAmount(FluidStack fluidStack) {
        if (!fluidStack.isComponentsPatchEmpty()) return 0;
        long a = storageFluids.getOrDefault(StorageUtils.getFluidId(fluidStack.getFluid()), 0L);
        if (a == 0L) {
            if (getChannelSize() >= maxChannelSize) return 0;
            else return Integer.MAX_VALUE;
        }
        return (int) Math.min(Integer.MAX_VALUE, Long.MAX_VALUE - a);
    }

    public long canStorageRealAmount(FluidStack fluidStack) {
        if (!fluidStack.isComponentsPatchEmpty()) return 0;
        long a = storageFluids.getOrDefault(StorageUtils.getFluidId(fluidStack.getFluid()), 0L);
        if (a == 0L) {
            if (getChannelSize() >= maxChannelSize) return 0;
            else return Long.MAX_VALUE;
        }
        return Long.MAX_VALUE - a;
    }

    public boolean canStorageItem(String item) {
        if (storageItems.containsKey(item)) {
            return storageItems.get(item) < Long.MAX_VALUE;
        } else return getChannelSize() < maxChannelSize;
    }

    public int canStorageItemAmount(String item) {
        long a = storageItems.getOrDefault(item, 0L);
        if (a == 0L) {
            if (getChannelSize() >= maxChannelSize) return 0;
            else return Integer.MAX_VALUE;
        }
        return (int) Math.min(Integer.MAX_VALUE, Long.MAX_VALUE - a);
    }

    public int canStorageFluidAmount(String fluidId) {
        long a = storageFluids.getOrDefault(fluidId, 0L);
        if (a == 0L) {
            if (getChannelSize() >= maxChannelSize) return 0;
            else return Integer.MAX_VALUE;
        }
        return (int) Math.min(Integer.MAX_VALUE, Long.MAX_VALUE - a);
    }

    public boolean canStorageFE() {
        if (storageEnergies.containsKey(FORGE_ENERGY_ID)) {
            return storageEnergies.get(FORGE_ENERGY_ID) < Long.MAX_VALUE;
        } else return getChannelSize() < maxChannelSize;
    }

    public int canStorageFEAmount() {
        long a = storageEnergies.getOrDefault(FORGE_ENERGY_ID, 0L);
        if (a == 0L) {
            if (getChannelSize() >= maxChannelSize) return 0;
            else return Integer.MAX_VALUE;
        }
        return (int) Math.min(Integer.MAX_VALUE, Long.MAX_VALUE - a);
    }

    public String[] getItemKeys() {
        return itemKeys;
    }

    public String[] getFluidKeys() {
        return fluidKeys;
    }

    /**
     * @param itemStack 浼氳淇敼锛屽涓嶈繘鍘讳細鏈変綑锛?
     * @return 瀛樿繘鍘荤殑閲?
     */
    public int addItem(ItemStack itemStack) {
        if (!itemStack.isComponentsPatchEmpty() || itemStack.isEmpty()) return 0;
        String itemId = StorageUtils.getItemId(itemStack.getItem());
        int count = itemStack.getCount();
        if (storageItems.containsKey(itemId)) {
            long storageCount = storageItems.get(itemId);
            long remainingSpaces = Long.MAX_VALUE - storageCount;
            if (remainingSpaces >= itemStack.getCount()) {
                storageItems.replace(itemId, storageCount + itemStack.getCount());
                itemStack.setCount(0);
                onItemChanged(itemId, false);
                return count;
            } else {
                storageItems.replace(itemId, Long.MAX_VALUE);
                itemStack.setCount(itemStack.getCount() - (int) remainingSpaces);
                if (remainingSpaces > 0) onItemChanged(itemId, false);
                return (int) remainingSpaces;
            }
        } else {
            if (getChannelSize() >= maxChannelSize) return 0;
            storageItems.put(itemId, (long) itemStack.getCount());
            itemStack.setCount(0);
            onItemChanged(itemId, true);
            return count;
        }
    }

    /**
     * @param fluidStack 浼氳淇敼锛屽涓嶈繘鍘讳細鏈変綑锛?
     * @return 瀛樿繘鍘荤殑閲?
     */
    public int addFluid(FluidStack fluidStack) {
        if (!fluidStack.isComponentsPatchEmpty() || fluidStack.isEmpty()) return 0;
        String fluidId = StorageUtils.getFluidId(fluidStack.getFluid());
        int count = fluidStack.getAmount();
        if (storageFluids.containsKey(fluidId)) {
            long storageAmount = storageFluids.get(fluidId);
            long remainingSpaces = Long.MAX_VALUE - storageAmount;
            if (remainingSpaces >= fluidStack.getAmount()) {
                storageFluids.replace(fluidId, storageAmount + fluidStack.getAmount());
                fluidStack.setAmount(0);
                onFluidChanged(fluidId, false);
                return count;
            } else {
                storageFluids.replace(fluidId, Long.MAX_VALUE);
                fluidStack.setAmount(fluidStack.getAmount() - (int) remainingSpaces);
                if (remainingSpaces > 0) onFluidChanged(fluidId, false);
                return (int) remainingSpaces;
            }
        } else {
            if (getChannelSize() >= maxChannelSize) return 0;
            storageFluids.put(fluidId, (long) fluidStack.getAmount());
            fluidStack.setAmount(0);
            onFluidChanged(fluidId, true);
            return count;
        }
    }

    /**
     * @return 鎴愬姛杩涘叆鐨?
     */
    public long addItem(String itemId, long count) {
        return insertItem(itemId, count, false);
    }

    /** Transfers a validated registry ID without creating a counted stack. */
    public long insertItem(String id, long count, boolean simulate) {
        if (id.equals("minecraft:air") || count <= 0 || isRemoved()) return 0L;
        long before = getRealItemAmount(id);
        if (before == 0 && getChannelSize() >= maxChannelSize) return 0L;
        long inserted = Math.min(count, Long.MAX_VALUE - before);
        if (!simulate && inserted > 0) {
            storageItems.put(id, before + inserted);
            onItemChanged(id, before == 0);
        }
        return inserted;
    }

    public long extractItem(String id, long count, boolean simulate) {
        if (count <= 0 || isRemoved()) return 0L;
        long extracted = Math.min(count, getRealItemAmount(id));
        if (!simulate && extracted > 0) removeItem(id, extracted);
        return extracted;
    }

    /**
     * @return 鎴愬姛杩涘叆鐨?
     */
    public long addFluid(String fluidId, long count) {
        return insertFluid(fluidId, count, false);
    }

    public long insertFluid(String id, long count, boolean simulate) {
        if (id.equals("minecraft:air") || count <= 0 || isRemoved()) return 0L;
        long before = getRealFluidAmount(id);
        if (before == 0 && getChannelSize() >= maxChannelSize) return 0L;
        long inserted = Math.min(count, Long.MAX_VALUE - before);
        if (!simulate && inserted > 0) {
            storageFluids.put(id, before + inserted);
            onFluidChanged(id, before == 0);
        }
        return inserted;
    }

    public long extractFluid(String id, long count, boolean simulate) {
        if (count <= 0 || isRemoved()) return 0L;
        long before = getRealFluidAmount(id);
        long extracted = Math.min(count, before);
        if (!simulate && extracted > 0) {
            if (before == extracted) storageFluids.remove(id);
            else storageFluids.put(id, before - extracted);
            onFluidChanged(id, before == extracted);
        }
        return extracted;
    }


    /**
     * @return 鎴愬姛杩涘叆鐨?
     */
    public int addEnergy(int count) {
        if (count <= 0) return 0;
        if (storageEnergies.containsKey(FORGE_ENERGY_ID)) {
            long storageAmount = storageEnergies.get(FORGE_ENERGY_ID);
            long remainingSpaces = Long.MAX_VALUE - storageAmount;
            if (remainingSpaces >= count) {
                storageEnergies.replace(FORGE_ENERGY_ID, storageAmount + count);
                onEnergyChanged(FORGE_ENERGY_ID, false);
                return count;
            } else {
                storageEnergies.replace(FORGE_ENERGY_ID, Long.MAX_VALUE);
                if (remainingSpaces > 0) onEnergyChanged(FORGE_ENERGY_ID, false);
                return (int) remainingSpaces;
            }
        } else {
            if (getChannelSize() >= maxChannelSize) return 0;
            storageEnergies.put(FORGE_ENERGY_ID, (long) count);
            onEnergyChanged(FORGE_ENERGY_ID, true);
            return count;
        }
    }

    /**
     * @return 鎴愬姛杩涘叆鐨?
     */
    public long addEnergy(long count) {
        if (count <= 0) return 0L;
        if (storageEnergies.containsKey(FORGE_ENERGY_ID)) {
            long storageAmount = storageEnergies.get(FORGE_ENERGY_ID);
            long remainingSpaces = Long.MAX_VALUE - storageAmount;
            if (remainingSpaces >= count) {
                storageEnergies.replace(FORGE_ENERGY_ID, storageAmount + count);
                onEnergyChanged(FORGE_ENERGY_ID, false);
                return count;
            } else {
                storageEnergies.replace(FORGE_ENERGY_ID, Long.MAX_VALUE);
                if (remainingSpaces > 0) onEnergyChanged(FORGE_ENERGY_ID, false);
                return remainingSpaces;
            }
        } else {
            if (getChannelSize() >= maxChannelSize) return 0L;
            storageEnergies.put(FORGE_ENERGY_ID, count);
            onEnergyChanged(FORGE_ENERGY_ID, true);
            return count;
        }
    }

    /**
     * @return 鎴愬姛杩涘叆鐨?
     */
    public long addEnergy(String energyId, long count) {
        if (count <= 0) return 0L;
        if (storageEnergies.containsKey(energyId)) {
            long storageAmount = storageEnergies.get(energyId);
            long remainingSpaces = Long.MAX_VALUE - storageAmount;
            if (remainingSpaces >= count) {
                storageEnergies.replace(energyId, storageAmount + count);
                onEnergyChanged(energyId, false);
                return count;
            } else {
                storageEnergies.replace(energyId, Long.MAX_VALUE);
                if (remainingSpaces > 0) onEnergyChanged(energyId, false);
                return remainingSpaces;
            }
        } else {
            if (getChannelSize() >= maxChannelSize) return 0L;
            storageEnergies.put(energyId, count);
            onEnergyChanged(energyId, true);
            return count;
        }
    }

    /**
     * 濉厖鐗╁搧鍙犲爢锛屼笉闄愬埗鏁伴噺銆?
     *
     * @param itemStack 瑕佸～鍏呯殑鐗╁搧
     * @param count     瑕佸～鍏呯殑鏁伴噺锛岃礋鏁颁负鎵ｉ櫎銆?
     */
    public void fillItemStack(ItemStack itemStack, int count) {
        if (itemStack.isEmpty() || count == 0 || !itemStack.isComponentsPatchEmpty()) return;
        String itemId = StorageUtils.getItemId(itemStack.getItem());
        if (storageItems.containsKey(itemId)) {
            long storageCount = storageItems.get(itemId);
            long remainingSpaces = Long.MAX_VALUE - storageCount;
            if (count >= storageCount) {
                storageItems.remove(itemId);
                itemStack.setCount(itemStack.getCount() + (int) storageCount);
                onItemChanged(itemId, true);
            } else if (remainingSpaces < -(long) count) {
                storageItems.replace(itemId, Long.MAX_VALUE);
                itemStack.setCount(itemStack.getCount() - (int) remainingSpaces);
                if (remainingSpaces > 0) onItemChanged(itemId, false);
            } else {
                storageItems.replace(itemId, storageCount - count);
                itemStack.setCount(itemStack.getCount() + count);
                onItemChanged(itemId, false);
            }
        } else {
            if (count < 0) {
                if (getChannelSize() >= maxChannelSize) return;
                storageItems.put(itemId, -(long) count);
                itemStack.setCount(itemStack.getCount() + count);
                onItemChanged(itemId, true);
            }
        }
    }

    public void fillFluidStack(FluidStack fluidStack, int count) {
        if (fluidStack.isEmpty() || count == 0 || !fluidStack.isComponentsPatchEmpty()) return;
        String fluidId = StorageUtils.getFluidId(fluidStack.getFluid());
        if (storageFluids.containsKey(fluidId)) {
            long storageCount = storageFluids.get(fluidId);
            long remainingSpaces = Long.MAX_VALUE - storageCount;
            if (count >= storageCount) {
                storageFluids.remove(fluidId);
                fluidStack.setAmount(fluidStack.getAmount() + (int) storageCount);
                onFluidChanged(fluidId, true);
            } else if (remainingSpaces < -(long) count) {
                storageFluids.replace(fluidId, Long.MAX_VALUE);
                fluidStack.setAmount(fluidStack.getAmount() - (int) remainingSpaces);
                if (remainingSpaces > 0) onFluidChanged(fluidId, false);
            } else {
                storageFluids.replace(fluidId, storageCount - count);
                fluidStack.setAmount(fluidStack.getAmount() + count);
                onFluidChanged(fluidId, false);
            }
        } else {
            if (count < 0) {
                if (getChannelSize() >= maxChannelSize) return;
                storageFluids.put(fluidId, -(long) count);
                fluidStack.setAmount(fluidStack.getAmount() + count);
                onFluidChanged(fluidId, true);
            }
        }
    }

    /**
     * 浠庨閬撹幏鍙栫墿鍝侊紝浣嗕笉闄愬埗鏁伴噺銆?
     */
    public ItemStack takeItem(String itemId, int count) {
        if (!storageItems.containsKey(itemId) || itemId.equals("minecraft:air") || count <= 0) return ItemStack.EMPTY;
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            storageItems.replace(itemId, storageCount - count);
            onItemChanged(itemId, false);
        } else {
            storageItems.remove(itemId);
            count = (int) storageCount;
            onItemChanged(itemId, true);
        }
        return new ItemStack(StorageUtils.getItem(itemId), count);
    }

    public FluidStack takeFluid(String fluidId, int count) {
        if (!storageFluids.containsKey(fluidId) || fluidId.equals("minecraft:air") || count <= 0)
            return FluidStack.EMPTY;
        long storageAmount = storageFluids.get(fluidId);
        if (count < storageAmount) {
            storageFluids.replace(fluidId, storageAmount - count);
            onFluidChanged(fluidId, false);
        } else {
            storageFluids.remove(fluidId);
            count = (int) storageAmount;
            onFluidChanged(fluidId, true);
        }
        return new FluidStack(StorageUtils.getFluid(fluidId), count);
    }

    /**
     * 浠庨閬撹幏鍙栫墿鍝侊紝鏁伴噺闄愬埗鍦ㄥ彔鍫嗘渶澶у€笺€?
     */
    public ItemStack saveTakeItem(String itemId, int count) {
        if (!storageItems.containsKey(itemId) || itemId.equals("minecraft:air") || count <= 0) return ItemStack.EMPTY;
        ItemStack itemStack = new ItemStack(StorageUtils.getItem(itemId), 1);
        count = Integer.min(count, itemStack.getMaxStackSize());
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            storageItems.replace(itemId, storageCount - count);
            onItemChanged(itemId, false);
        } else {
            storageItems.remove(itemId);
            count = (int) storageCount;
            onItemChanged(itemId, true);
        }
        itemStack.setCount(count);
        return itemStack;
    }

    public ItemStack saveTakeItem(String itemId, boolean half) {
        if (!storageItems.containsKey(itemId)) return ItemStack.EMPTY;
        ItemStack itemStack = new ItemStack(StorageUtils.getItem(itemId), 1);
        int count = half ? (itemStack.getMaxStackSize() + 1) / 2 : itemStack.getMaxStackSize();
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            storageItems.replace(itemId, storageCount - count);
            onItemChanged(itemId, false);
        } else {
            storageItems.remove(itemId);
            count = (int) storageCount;
            onItemChanged(itemId, true);
        }
        itemStack.setCount(count);
        return itemStack;
    }

    public void removeItem(ItemStack itemStack) {
        if (itemStack.isEmpty()) return;
        String itemId = StorageUtils.getItemId(itemStack.getItem());
        if (!storageItems.containsKey(itemId)) return;
        long storageCount = storageItems.get(itemId);
        if (itemStack.getCount() < storageCount) {
            storageItems.replace(itemId, storageCount - itemStack.getCount());
            onItemChanged(itemId, false);
        } else {
            storageItems.remove(itemId);
            onItemChanged(itemId, true);
        }
    }

    public void removeItem(String itemId, long count) {
        if (count <= 0 || !storageItems.containsKey(itemId)) return;
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            storageItems.replace(itemId, storageCount - count);
            onItemChanged(itemId, false);
        } else {
            storageItems.remove(itemId);
            onItemChanged(itemId, true);
        }
    }

    public void removeEnergy(Long amount) {
        if (amount == null || amount <= 0 || !storageEnergies.containsKey(FORGE_ENERGY_ID)) return;
        long storageCount = storageEnergies.get(FORGE_ENERGY_ID);
        if (amount < storageCount) {
            storageEnergies.replace(FORGE_ENERGY_ID, storageCount - amount);
            onEnergyChanged(FORGE_ENERGY_ID, false);
        } else {
            storageEnergies.remove(FORGE_ENERGY_ID);
            onEnergyChanged(FORGE_ENERGY_ID, true);
        }
    }

    public void removeEnergy(String energyId, Long amount) {
        if (amount == null || amount <= 0 || !storageEnergies.containsKey(energyId)) return;
        long storageCount = storageEnergies.get(energyId);
        if (amount < storageCount) {
            storageEnergies.replace(energyId, storageCount - amount);
            onEnergyChanged(energyId, false);
        } else {
            storageEnergies.remove(energyId);
            onEnergyChanged(energyId, true);
        }
    }

    public boolean isEmpty() {
        return storageItems.isEmpty() && storageFluids.isEmpty() && storageEnergies.isEmpty();
    }

    public abstract boolean isRemoved();

    public String getName() {
        return channelName;
    }

    public void setName(String channelName) {
        this.channelName = channelName.substring(0, Math.min(channelName.length(), 64));
    }


    @Override
    public int getSlots() {
        return isRemoved() ? 0 : storageItems.size() + 54;
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        if (isRemoved() || slot >= itemKeys.length + 27 || slot < 27) return ItemStack.EMPTY;
        ItemStack itemStack = slotItemTemp[slot - 27];
        itemStack.setCount((int) Math.min(Integer.MAX_VALUE, storageItems.get(itemKeys[slot - 27])));
        return itemStack;
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (isRemoved() || stack.isEmpty() || !stack.isComponentsPatchEmpty()) return stack;
        String itemId = StorageUtils.getItemId(stack.getItem());
        ItemStack remainingStack = ItemStack.EMPTY;
        if (storageItems.containsKey(itemId)) {
            long storageCount = storageItems.get(itemId);
            long remainingSpaces = Long.MAX_VALUE - storageCount;
            if (remainingSpaces >= stack.getCount()) {
                if (!simulate) storageItems.replace(itemId, storageCount + stack.getCount());
            } else {
                if (!simulate) storageItems.replace(itemId, Long.MAX_VALUE);
                remainingStack = stack.copy();
                remainingStack.setCount(stack.getCount() - (int) remainingSpaces);
            }
            if (!simulate && remainingSpaces > 0) onItemChanged(itemId, false);
        } else {
            if (getChannelSize() >= maxChannelSize) return stack;
            if (!simulate) {
                storageItems.put(itemId, (long) stack.getCount());
                onItemChanged(itemId, true);
            }
        }
        return remainingStack;
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (isRemoved() || amount <= 0 || slot >= itemKeys.length + 27 || slot < 27) return ItemStack.EMPTY;
        String itemId = itemKeys[slot - 27];
        if (!storageItems.containsKey(itemId)) return ItemStack.EMPTY;
        ItemStack itemStack = new ItemStack(StorageUtils.getItem(itemId), 1);
        int count = Math.min(itemStack.getMaxStackSize(), amount);
        long storageCount = storageItems.get(itemId);
        if (count < storageCount) {
            if (!simulate) {
                storageItems.replace(itemId, storageCount - count);
                onItemChanged(itemId, false);
            }
        } else {
            if (!simulate) {
                storageItems.remove(itemId);
                onItemChanged(itemId, true);
            }
            count = (int) storageCount;
        }
        itemStack.setCount(count);
        return itemStack;
    }

    @Override
    public int getSlotLimit(int slot) {
        return isRemoved() ? 0 : Integer.MAX_VALUE;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return !isRemoved() && !stack.isEmpty() && stack.isComponentsPatchEmpty();
    }


    @Override
    public int getTanks() {
        return isRemoved() ? 0 : storageFluids.size() + 18;
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tank) {
        if (isRemoved() || tank >= fluidKeys.length + 9 || tank < 9) return FluidStack.EMPTY;
        FluidStack fluidStack = slotFluidTemp[tank - 9];
        fluidStack.setAmount((int) Math.min(Integer.MAX_VALUE, storageFluids.get(fluidKeys[tank - 9])));
        return fluidStack;
    }

    @Override
    public int getTankCapacity(int tank) {
        return isRemoved() ? 0 : Integer.MAX_VALUE;
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        return !isRemoved() && !stack.isEmpty() && stack.isComponentsPatchEmpty();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (isRemoved() || resource.isEmpty() || !resource.isComponentsPatchEmpty()) return 0;
        String fluidId = StorageUtils.getFluidId(resource.getFluid());
        if (storageFluids.containsKey(fluidId)) {
            long storageAmount = storageFluids.get(fluidId);
            long remainingSpaces = Long.MAX_VALUE - storageAmount;
            if (remainingSpaces >= resource.getAmount()) {
                if (action == FluidAction.EXECUTE) {
                    storageFluids.replace(fluidId, storageAmount + resource.getAmount());
                    onFluidChanged(fluidId, false);
                }
                return resource.getAmount();
            } else {
                if (action == FluidAction.EXECUTE) {
                    storageFluids.replace(fluidId, Long.MAX_VALUE);
                    if (remainingSpaces > 0) onFluidChanged(fluidId, false);
                }
                return (int) remainingSpaces;
            }
        } else {
            if (getChannelSize() >= maxChannelSize) return 0;
            if (action == FluidAction.EXECUTE) {
                storageFluids.put(fluidId, (long) resource.getAmount());
                onFluidChanged(fluidId, true);
            }
            return resource.getAmount();
        }
    }

    @Override
    public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
        if (isRemoved()) return FluidStack.EMPTY;
        String fluidId = StorageUtils.getFluidId(resource.getFluid());
        if (!storageFluids.containsKey(fluidId) || resource.getAmount() <= 0) return FluidStack.EMPTY;
        long storageAmount = storageFluids.get(fluidId);
        int count = resource.getAmount();
        if (count < storageAmount) {
            if (action == FluidAction.EXECUTE) {
                storageFluids.replace(fluidId, storageAmount - count);
                onFluidChanged(fluidId, false);
            }
        } else {
            if (action == FluidAction.EXECUTE) {
                storageFluids.remove(fluidId);
                onFluidChanged(fluidId, true);
            }
            count = (int) storageAmount;
        }
        return resource.copyWithAmount(count);
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
        if (isRemoved() || storageFluids.isEmpty() || maxDrain <= 0) return FluidStack.EMPTY;
        String fluidId = fluidKeys[0];
        long storageAmount = storageFluids.get(fluidId);
        if (maxDrain < storageAmount) {
            if (action == FluidAction.EXECUTE) {
                storageFluids.replace(fluidId, storageAmount - maxDrain);
                onFluidChanged(fluidId, false);
            }
        } else {
            if (action == FluidAction.EXECUTE) {
                storageFluids.remove(fluidId);
                onFluidChanged(fluidId, true);
            }
            maxDrain = (int) storageAmount;
        }
        return new FluidStack(StorageUtils.getFluid(fluidId), maxDrain);
    }


    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (isRemoved() || maxReceive <= 0) return 0;
        if (storageEnergies.containsKey(FORGE_ENERGY_ID)) {
            long storageAmount = storageEnergies.get(FORGE_ENERGY_ID);
            long remainingSpaces = Long.MAX_VALUE - storageAmount;
            if (remainingSpaces >= maxReceive) {
                if (!simulate) {
                    storageEnergies.replace(FORGE_ENERGY_ID, storageAmount + maxReceive);
                    onEnergyChanged(FORGE_ENERGY_ID, false);
                }
                return maxReceive;
            } else {
                if (!simulate) {
                    storageEnergies.replace(FORGE_ENERGY_ID, Long.MAX_VALUE);
                    if (remainingSpaces > 0) onEnergyChanged(FORGE_ENERGY_ID, false);
                }
                return (int) remainingSpaces;
            }
        } else {
            if (getChannelSize() >= maxChannelSize) return 0;
            if (!simulate) {
                storageEnergies.put(FORGE_ENERGY_ID, (long) maxReceive);
                onEnergyChanged(FORGE_ENERGY_ID, true);
            }
            return maxReceive;
        }
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (isRemoved() || maxExtract <= 0 || !storageEnergies.containsKey(FORGE_ENERGY_ID)) return 0;
        long storageCount = storageEnergies.get(FORGE_ENERGY_ID);
        if (maxExtract < storageCount) {
            if (!simulate) {
                storageEnergies.replace(FORGE_ENERGY_ID, storageCount - maxExtract);
                onEnergyChanged(FORGE_ENERGY_ID, false);
            }
            return maxExtract;
        } else {
            if (!simulate) {
                storageEnergies.remove(FORGE_ENERGY_ID);
                onEnergyChanged(FORGE_ENERGY_ID, true);
            }
            return (int) storageCount;
        }
    }

    @Override
    public int getEnergyStored() {
        return isRemoved() ? 0 : (int) Math.min(Integer.MAX_VALUE, storageEnergies.getOrDefault(FORGE_ENERGY_ID, 0L));
    }

    @Override
    public int getMaxEnergyStored() {
        return isRemoved() ? 0 : Integer.MAX_VALUE;
    }

    @Override
    public boolean canExtract() {
        return !isRemoved() && storageEnergies.containsKey(FORGE_ENERGY_ID);
    }

    @Override
    public boolean canReceive() {
        return !isRemoved() && storageEnergies.getOrDefault(FORGE_ENERGY_ID, 0L) < Long.MAX_VALUE;
    }
}
