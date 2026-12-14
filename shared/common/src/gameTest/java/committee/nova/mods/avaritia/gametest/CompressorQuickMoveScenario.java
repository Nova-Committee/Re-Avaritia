package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Runs the production menu with one available destination at a time. */
final class CompressorQuickMoveScenario {
    private final ServerPlayer player;
    private final AbstractContainerMenu menu;
    private final List<String> failures = new ArrayList<>();

    CompressorQuickMoveScenario(ServerPlayer player, NeutronCompressorTile tile) {
        this.player = player;
        var pos = tile.getBlockPos();
        player.setPos(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5);
        menu = tile.createMenu(1, player.getInventory());
    }

    void run(GameTestHelper helper, ItemStack material) {
        helper.assertTrue(menu.stillValid(player) && menu.slots.size() == 38, "bound compressor menu");
        var rejected = new ItemStack(Items.SPAWNER, 7);
        helper.assertTrue(!menu.getSlot(1).mayPlace(rejected) && menu.getSlot(1).mayPlace(material), "recipe filters");
        for (int slot = 2; slot < 29; slot++) {
            int hotbar = 29 + (slot - 2) % 9;
            reset();
            check("empty", hotbar, slot, rejected, 0, 7);
            reset();
            check("merge", hotbar, slot, rejected, 57, 7);
            reset();
            check("partial", hotbar, slot, rejected, 62, 2);
        }
        reset();
        menu.getSlot(11).set(ItemStack.EMPTY);
        check("first empty", 29, 2, rejected, 0, 7);
        reset();
        menu.getSlot(11).set(ItemStack.EMPTY);
        check("merge before empty", 29, 2, rejected, 57, 7);
        reset();
        check("full", 29, 2, rejected, 64, 0);
        reset();
        check("reverse", 2, 37, rejected, 0, 7);
        reset();
        menu.getSlot(2).set(ItemStack.EMPTY);
        check("input first", 29, 1, material.copyWithCount(7), 0, 7);
        reset();
        menu.getSlot(1).set(material.copyWithCount(64));
        menu.getSlot(2).set(new ItemStack(material.getItem(), 57));
        check("full machine, distinct name", 37, 10, material.copyWithCount(7), 57, 7);
        reset();
        check("unload input", 1, 2, material.copyWithCount(7), 0, 7);
        reset();
        check("collect output", 0, 37, new ItemStack(Items.DIAMOND, 7), 0, 7);
        helper.assertTrue(failures.isEmpty(), failures.size() + " quick moves failed "
                + failures.subList(0, Math.min(failures.size(), 30)));
        helper.succeed();
    }

    private void reset() {
        menu.getSlot(0).set(ItemStack.EMPTY);
        menu.getSlot(1).set(ItemStack.EMPTY);
        for (int i = 2; i < 38; i++) menu.getSlot(i).set(new ItemStack(Items.DIRT, 64));
    }

    private void check(String name, int from, int to, ItemStack source, int existing, int moved) {
        menu.getSlot(from).set(source.copy());
        menu.getSlot(to).set(source.copyWithCount(existing));
        var expected = menu.slots.stream().map(slot -> slot.getItem().copy()).toArray(ItemStack[]::new);
        expected[from] = source.copyWithCount(source.getCount() - moved);
        expected[to] = source.copyWithCount(existing + moved);
        var result = menu.quickMoveStack(player, from);
        boolean matches = ItemStack.matches(result, moved == 0 ? ItemStack.EMPTY : source) && menu.getCarried().isEmpty();
        for (int i = 0; i < expected.length; i++) {
            matches &= ItemStack.matches(menu.getSlot(i).getItem(), expected[i]);
        }
        if (!matches) failures.add(name + " " + from + "->" + to + " got "
                + menu.getSlot(from).getItem().getCount() + "/" + menu.getSlot(to).getItem().getCount());
    }
}
