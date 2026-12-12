package committee.nova.mods.avaritia.gametest;

import committee.nova.mods.avaritia.common.entity.ImmortalItemEntity;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

public final class GiveDisplayScenario {
    private GiveDisplayScenario() {
    }

    public static void run(GameTestHelper helper, ServerPlayer player) {
        var level = helper.getLevel();
        // The empty template can end at a chunk boundary. Only its own chunk is guaranteed to tick.
        var pos = helper.absolutePos(new BlockPos(0, 3, 0));
        var area = new AABB(pos).inflate(4);
        var item = ModItems.eternal_singularity.get();
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        var server = level.getServer();
        var source = server.createCommandSourceStack().withLevel(level).withEntity(player).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "give @s avaritia:eternal_singularity 1");
        helper.assertTrue(player.getInventory().countItem(item) == 1, "give must commit exactly one item");
        var displays = level.getEntitiesOfClass(ItemEntity.class, area, drop -> drop.getItem().is(item));
        helper.assertTrue(displays.size() == 1 && displays.get(0).hasPickUpDelay(), "expected the vanilla give display");
        var display = displays.get(0);
        boolean savesDisplay = display.shouldBeSaved();

        var bow = ModItems.infinity_bow.get();
        server.getCommands().performPrefixedCommand(source, "give @s avaritia:infinity_bow 1");
        var bows = level.getEntitiesOfClass(ItemEntity.class, area, drop -> drop.getItem().is(bow));
        helper.assertTrue(bows.size() == 1 && bows.get(0).hasPickUpDelay(), "expected a bow display");
        var bowDisplay = bows.get(0);

        var vanilla = new ItemEntity(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Items.DIAMOND));
        vanilla.makeFakeItem();
        helper.assertTrue(vanilla.shouldBeSaved(), "unprotected display must keep vanilla persistence");

        var changed = new ItemEntity(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(item));
        changed.makeFakeItem();
        changed.setUnlimitedLifetime();
        helper.assertTrue(changed.shouldBeSaved(), "an explicitly permanent item must be saved");
        changed.makeFakeItem();
        changed.setNoPickUpDelay();
        helper.assertTrue(changed.shouldBeSaved(), "an unlocked item must be saved");
        changed.makeFakeItem();
        changed.setItem(new ItemStack(item, 2));
        helper.assertTrue(changed.shouldBeSaved(), "a replacement stack must be saved");

        var stack = new ItemStack(item, 2);
        var real = new ItemEntity(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, stack.copy());
        real.setNeverPickUp();
        helper.assertTrue(real.shouldBeSaved() && level.addFreshEntity(real), "real locked drop must be accepted");
        helper.runAfterDelay(10, () -> {
            var drops = level.getEntitiesOfClass(ItemEntity.class, area, drop -> drop.getItem().is(item));
            helper.assertTrue(display.isRemoved() && drops.size() == 1, "only the real drop should survive, found " + drops.size());
            helper.assertTrue(bowDisplay.isRemoved() && player.getInventory().countItem(bow) == 1
                    && level.getEntitiesOfClass(ItemEntity.class, area, drop -> drop.getItem().is(bow)).isEmpty(),
                    "the bow must not extend its display lifetime, age=" + bowDisplay.getAge());
            var survivor = drops.get(0);
            helper.assertTrue(real.isRemoved() && survivor instanceof ImmortalItemEntity && survivor.hasPickUpDelay()
                    && survivor.shouldBeSaved() && ItemStack.matches(survivor.getItem(), stack),
                    "the real locked stack must convert once and remain locked");
            helper.assertTrue(!savesDisplay && player.getInventory().countItem(item) == 1,
                    "saving before the first tick must not turn the display into a real item");
            survivor.discard();
            helper.succeed();
        });
    }
}
