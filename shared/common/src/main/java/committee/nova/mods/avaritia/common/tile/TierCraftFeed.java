package committee.nova.mods.avaritia.common.tile;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.api.common.wrapper.ItemStackWrapper;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntBinaryOperator;

/** The grid is the only inventory. Layouts remember item identities, never stacks or their contents. */
public final class TierCraftFeed {
    static final String KEY = "AvaritiaCraftingFeed";
    private static final StringTag ANY_ITEM = StringTag.valueOf("minecraft:air");

    private record Rule(int limit, Item item) {
        static final Rule FREE = new Rule(-1, Items.AIR);
        static final Rule BLOCKED = new Rule(0, Items.AIR);
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.intRange(-1, 64).fieldOf("limit").forGetter(Rule::limit),
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Rule::item)
        ).apply(b, Rule::new));
    }

    private record Layout(boolean enabled, List<Rule> rules) {
        static final Codec<Layout> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.BOOL.fieldOf("enabled").forGetter(Layout::enabled),
                Rule.CODEC.listOf().fieldOf("slots").forGetter(Layout::rules)
        ).apply(b, Layout::new));
    }

    private final TierCraftBase table;
    private final ItemStackWrapper grid;
    private final Rule[] rules;
    private boolean unlocked;
    private boolean enabled;

    TierCraftFeed(TierCraftBase table, ItemStackWrapper grid) {
        this.table = table;
        this.grid = grid;
        rules = new Rule[grid.getSlots()];
        Arrays.fill(rules, Rule.FREE);
    }

    public boolean unlocked() { return unlocked; }
    public boolean enabled() { return unlocked && enabled; }

    public boolean mayEdit(Player player) {
        return player.level() instanceof ServerLevel server && server == table.getLevel() && live()
                && player.isAlive() && !player.isSpectator()
                && player.getAbilities().mayBuild && table.isUsableByPlayer(player)
                && server.mayInteract(player, table.getBlockPos()) && table.canOpen(player);
    }

    /** Called from the upgrade's useOn. Check the live held stack before committing either side. */
    public boolean unlock(UseOnContext context) {
        if (unlocked || !(context.getPlayer() instanceof ServerPlayer player) || !player.isShiftKeyDown()
                || context.getLevel() != table.getLevel() || !context.getClickedPos().equals(table.getBlockPos())
                || !mayEdit(player)) return false;
        var stack = player.getItemInHand(context.getHand());
        if (stack != context.getItemInHand() || !stack.is(ModItems.infinity_upgrade.get())
                || stack.isEmpty() || stack.getDamageValue() >= stack.getMaxDamage()) return false;
        unlocked = true;
        stack.setDamageValue(stack.getDamageValue() + 1);
        table.setChangedAndDispatch();
        return true;
    }

    public int slots() { return rules.length; }
    public int limit(int slot) { return valid(slot) ? rules[slot].limit : 0; }
    public ItemStack filter(int slot) {
        return valid(slot) && rules[slot].item != Items.AIR ? new ItemStack(rules[slot].item) : ItemStack.EMPTY;
    }

    private boolean valid(int slot) { return slot >= 0 && slot < slots(); }

    CompoundTag save() {
        var tag = (CompoundTag) Layout.CODEC.encodeStart(NbtOps.INSTANCE, new Layout(enabled, List.of(rules))).result().orElseThrow();
        tag.putBoolean("upgraded", unlocked);
        return tag;
    }

    private void clearRules() {
        enabled = false;
        Arrays.fill(rules, Rule.FREE);
    }

    void load(CompoundTag data) {
        boolean previous = enabled();
        readRules(data);
        if (previous != enabled()) table.feedModeChanged();
    }

    private Layout decodeLayout(CompoundTag data) {
        // Numeric codecs coerce fractional and oversized values before range checks.
        var flag = data.get("enabled");
        if (!ByteTag.valueOf(true).equals(flag) && !ByteTag.valueOf(false).equals(flag)) return null;
        if (!(data.get("slots") instanceof ListTag entries) || entries.size() != slots()) return null;
        var layout = Layout.CODEC.parse(NbtOps.INSTANCE, data).result().orElse(null);
        if (layout == null || layout.rules.size() != slots()) return null;
        for (int i = 0; i < slots(); i++) {
            if (!(entries.get(i) instanceof CompoundTag rule) || !(rule.get("limit") instanceof IntTag)) return null;
            // Defaulted registries can resolve a missing item to air. Only explicit air means any item.
            if (layout.rules.get(i).item == Items.AIR && !ANY_ITEM.equals(rule.get("item"))) return null;
        }
        return layout;
    }

    private void readRules(CompoundTag data) {
        clearRules();
        unlocked = data != null && ByteTag.valueOf(true).equals(data.get("upgraded"));
        if (!unlocked) return;
        var layout = decodeLayout(data);
        if (layout == null) {
            // A broken filter must not silently become a wildcard for a working supply line.
            enabled = true;
            Arrays.fill(rules, Rule.BLOCKED);
            return;
        }
        enabled = layout.enabled;
        layout.rules.toArray(rules);
    }

    boolean live() {
        return !table.isRemoved() && table.getLevel() instanceof ServerLevel level
                && level.isLoaded(table.getBlockPos()) && level.getBlockEntity(table.getBlockPos()) == table
                && grid.getSlots() == slots();
    }

    public boolean configure(int button, int slot) {
        if (!unlocked || !live()) return false;
        boolean previous = enabled();
        switch (button) {
            case 81, 82 -> enabled = button == 81;
            case 83, 94 -> {
                // Build the whole pattern before publishing it to a connected supplier.
                // The original uncapped action (83) also accepts an empty grid.
                int limit = button == 94 ? 1 : -1;
                var pattern = new Rule[slots()];
                boolean hasSample = false;
                for (int i = 0; i < slots(); i++) {
                    var stack = grid.getStackInSlot(i);
                    if (stack.isEmpty()) {
                        pattern[i] = Rule.BLOCKED;
                    } else {
                        pattern[i] = new Rule(limit, stack.getItem());
                        hasSample = true;
                    }
                }
                if (button == 94 && !hasSample) return false;
                System.arraycopy(pattern, 0, rules, 0, slots());
                enabled = true;
            }
            case 84 -> {
                for (int i = 0; i < slots(); i++) {
                    if (limit(i) != 0) rules[i] = new Rule(1, rules[i].item);
                }
                enabled = true;
            }
            case 85 -> clearRules();
            case 86, 87, 88, 89, 90, 91, 92 -> {
                if (!valid(slot)) return false;
                var rule = rules[slot];
                var sample = rule.item == Items.AIR ? grid.getStackInSlot(slot) : filter(slot);
                int max = grid.getSlotLimit(slot);
                if (!sample.isEmpty()) max = Math.min(max, sample.getMaxStackSize());
                int delta = switch (button) {
                    case 88 -> -1;
                    case 89 -> 1;
                    case 90 -> -8;
                    case 91 -> 8;
                    default -> 0;
                };
                int start = rule.limit == -1 && delta < 0 ? max : Math.max(0, rule.limit);
                rules[slot] = switch (button) {
                    case 86 -> Rule.FREE;
                    case 87 -> new Rule(0, rule.item);
                    case 92 -> new Rule(1, rule.item);
                    default -> new Rule(Math.max(1, Math.min(max, start + delta)), rule.item);
                };
            }
            default -> { return false; }
        }
        if (previous != enabled()) table.feedModeChanged();
        table.setChangedAndDispatch();
        return true;
    }

    int capacity(int slot, ItemStack stack) {
        if (!valid(slot) || stack.isEmpty() || !grid.isItemValid(slot, stack)) return 0;
        var rule = rules[slot];
        if (enabled && rule.item != Items.AIR && !stack.is(rule.item)) return 0;
        int max = Math.min(grid.getSlotLimit(slot), stack.getMaxStackSize());
        return enabled && rule.limit >= 0 ? Math.min(max, rule.limit) : max;
    }

    int room(int slot, ItemStack stack) {
        if (!valid(slot)) return 0;
        var current = grid.getStackInSlot(slot);
        if (!current.isEmpty() && !ItemStack.matches(current.copyWithCount(1), stack.copyWithCount(1))) return 0;
        return Math.max(0, capacity(slot, stack) - current.getCount());
    }

    boolean accepts(ItemStack stack) {
        if (!enabled() || stack.isEmpty() || !live()) return false;
        for (int i = 0; i < slots(); i++) if (capacity(i, stack) > 0) return true;
        return false;
    }

    ItemStack offer(ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return stack;
        int accepted = distribute(stack, stack.getCount(), (i, n) ->
                n - grid.insertItem(i, stack.copyWithCount(n), simulate).getCount());
        return accepted == 0 ? stack : stack.copyWithCount(stack.getCount() - accepted);
    }

    /** Calculate the entire offer before writing. Simulation uses the same plan without touching the grid. */
    int distribute(ItemStack stack, int amount, IntBinaryOperator insert) {
        if (!enabled() || amount <= 0 || stack.isEmpty() || !live() || TierCraftBase.isPackedTable(stack)) return 0;
        int[] plan = new int[slots()];
        int left = amount;
        for (int i = 0; i < slots() && left > 0; i++) {
            if (grid.getStackInSlot(i).isEmpty() && capacity(i, stack) > 0) {
                plan[i] = 1;
                left--;
            }
        }
        for (int i = 0; i < slots() && left > 0; i++) {
            int extra = Math.min(left, room(i, stack) - plan[i]);
            plan[i] += extra;
            left -= extra;
        }
        int accepted = 0;
        for (int i = 0; i < slots(); i++) {
            if (plan[i] > 0) accepted += insert.applyAsInt(i, plan[i]);
        }
        return accepted;
    }
}
