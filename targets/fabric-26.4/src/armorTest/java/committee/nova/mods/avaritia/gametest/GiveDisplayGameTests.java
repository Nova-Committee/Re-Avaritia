package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.common.entity.ImmortalItemEntity;
import committee.nova.mods.avaritia.init.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

public final class GiveDisplayGameTests {
    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void give_display(GameTestHelper helper) {
        GiveDisplayScenario.run(helper, player(helper, "GiveDisplayGT", GameType.SURVIVAL));
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void give_display_contact(GameTestHelper helper) {
        var level = helper.getLevel();
        var item = ModItems.eternal_singularity.get();
        var first = player(helper, "GiveFirst", GameType.SURVIVAL);
        var second = player(helper, "GiveSecond", GameType.CREATIVE);
        var area = new AABB(first.blockPosition()).inflate(4);
        give(first, 1);
        give(second, 1);
        var copies = level.getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(item));
        helper.assertTrue(copies.size() == 2, "one display per command");
        long eligible = copies.stream().filter(ItemEntity::shouldBeSaved).count();
        copies.forEach(copy -> {
            copy.playerTouch(first);
            copy.playerTouch(second);
        });
        helper.runAfterDelay(10, () -> {
            var left = level.getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(item));
            for (int i = 0; i < left.size(); i++) left.get(i).playerTouch(i == 0 ? first : second);
            int a = first.getInventory().countItem(item);
            int b = second.getInventory().countItem(item);
            String counts = "saveable=" + eligible + " remaining=" + left.size() + " survival=" + a + " creative=" + b;
            System.out.println("GIVE contact " + counts);
            helper.assertTrue(eligible == 0 && left.isEmpty() && a == 1 && b == 1, counts);
            helper.succeed();
        });
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void permanent_drop_with_display_age(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = player(helper, "LockedOwner", GameType.SURVIVAL);
        var item = new ItemStack(ModItems.eternal_singularity.get(), 2);
        var original = new ItemEntity(level, owner.getX(), owner.getY(), owner.getZ(), item.copy());
        original.setTarget(owner.getUUID());
        original.setNeverPickUp();
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        helper.assertTrue(original.save(saved), "save the real drop");
        var tag = saved.buildResult();
        tag.putShort("Age", (short) 5999);
        original.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        helper.assertTrue(original.getAge() == 5999 && original.shouldBeSaved() && level.addFreshEntity(original),
                "a real drop with the same age and delay as a display must survive");
        original.tick();
        var area = new AABB(owner.blockPosition()).inflate(4);
        var converted = level.getEntitiesOfClass(ImmortalItemEntity.class, area, e -> owner.getUUID().equals(e.target));
        helper.assertTrue(original.isRemoved() && converted.size() == 1, "real locked item converts exactly once");
        var survivor = converted.getFirst();
        for (int i = 0; i < 10; i++) survivor.tick();
        var result = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        helper.assertTrue(survivor.shouldBeSaved() && survivor.save(result), "real protected item remains saveable");
        int delay = result.buildResult().getShortOr("PickupDelay", (short) -1);
        survivor.playerTouch(owner);
        helper.assertTrue(delay == Short.MAX_VALUE && owner.getInventory().isEmpty() && !survivor.isRemoved()
                && ItemStack.matches(survivor.getItem(), item), "real drop lost permanent lock, delay=" + delay
                + " owner count=" + owner.getInventory().countItem(item.getItem()));
        survivor.discard();
        helper.succeed();
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void give_real_remainders(GameTestHelper helper) {
        var level = helper.getLevel();
        var item = ModItems.eternal_singularity.get();
        var peer = player(helper, "GivePeer", GameType.SURVIVAL);
        for (int space : new int[]{0, 2}) {
            var owner = player(helper, "GiveOwner" + space, GameType.SURVIVAL);
            var inventory = owner.getInventory();
            for (int slot = 0; slot < 36; slot++) inventory.setItem(slot, new ItemStack(Items.STONE, 64));
            int limit = new ItemStack(item).getMaxStackSize();
            inventory.setItem(0, new ItemStack(item, limit - space));
            give(owner, 5);
            var area = new AABB(owner.blockPosition()).inflate(4);
            var originals = level.getEntitiesOfClass(ItemEntity.class, area, e -> owner.getUUID().equals(e.target));
            helper.assertTrue(originals.size() == 1 && inventory.countItem(item) == limit, "give fills available space only");
            var original = originals.getFirst();
            helper.assertTrue(original.shouldBeSaved() && ItemStack.matches(original.getItem(), new ItemStack(item, 5 - space)),
                    "the exact remainder must be saveable before conversion");
            original.tick();
            var converted = level.getEntitiesOfClass(ImmortalItemEntity.class, area, e -> owner.getUUID().equals(e.target));
            helper.assertTrue(original.isRemoved() && converted.size() == 1, "convert one owner-bound drop");
            var drop = converted.getFirst();
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            helper.assertTrue(drop.shouldBeSaved() && drop.save(saved), "save the real drop");
            drop.discard();
            var input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult());
            var restored = (ImmortalItemEntity) EntityType.create(drop.getType(), input, level, EntitySpawnReason.LOAD).orElseThrow();
            helper.assertTrue(owner.getUUID().equals(restored.target) && restored.getItem().getCount() == 5 - space,
                    "persistence must retain the owner and remaining quantity");
            for (int i = 0; i < 6; i++) restored.tick();
            helper.assertTrue(!restored.hasPickUpDelay(), "real remainder becomes available");
            restored.playerTouch(peer);
            helper.assertTrue(peer.getInventory().isEmpty() && !restored.isRemoved(), "peer cannot pick up the owner's drop");
            inventory.setItem(1, ItemStack.EMPTY);
            restored.playerTouch(owner);
            helper.assertTrue(restored.isRemoved() && inventory.countItem(item) == limit - space + 5,
                    "owner can recover the exact remainder once");
            System.out.println("GIVE space=" + space + " ground=" + (5 - space) + " recovered=" + inventory.countItem(item));
        }
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper, String name, GameType mode) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player, cookie);
        player.gameMode.changeGameModeForPlayer(mode);
        helper.assertTrue(player.gameMode.getGameModeForPlayer() == mode, "expected game mode " + mode);
        var pos = helper.absolutePos(new BlockPos(0, 3, 0));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    private static void give(ServerPlayer player, int count) {
        var server = player.level().getServer();
        var source = server.createCommandSourceStack().withLevel(player.level()).withEntity(player).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "give @s avaritia:eternal_singularity " + count);
    }
}
