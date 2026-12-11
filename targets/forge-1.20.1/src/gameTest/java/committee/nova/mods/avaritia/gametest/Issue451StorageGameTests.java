package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Issue451StorageGameTests {
    @GameTest(template = "portable_ui_empty")
    public static void channelBindsAfterTheTerminalJoinsTheServerLevel(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "ChannelColdGT"));
        var manager = ServerChannelManager.getInstance();
        manager.tryAddChannel(player, "loaded terminal", false);
        try {
            var tile = new TesseractTile(helper.absolutePos(new BlockPos(2, 2, 2)),
                    ModBlocks.tesseract.get().defaultBlockState());
            var channel = new CompoundTag();
            channel.putUUID("channelOwner", player.getUUID());
            channel.putInt("channelID", 0);
            channel.putString("generation", manager.getChannel(player.getUUID(), 0).generation());
            var stored = new CompoundTag();
            stored.put("channel", channel);
            tile.load(stored);
            helper.assertTrue(!tile.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent(),
                    "loading an unattached terminal preserves its identity without resolving a server channel");
            tile.setLevel(level);
            tile.onLoad();
            helper.assertTrue(tile.getChannel() == manager.getChannel(player.getUUID(), 0)
                            && tile.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent(),
                    "the attached server terminal exposes the persisted channel and its capabilities");
        } finally {
            manager.tryRemoveChannel(player.getUUID(), 0);
        }
        helper.succeed();
    }

    @GameTest(template = "portable_ui_empty")
    public static void reusedChannelAndExplicitSwitchInvalidateCachedCapabilities(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "ChannelReuseGT"));
        var owner = player.getUUID();
        var manager = ServerChannelManager.getInstance();
        var firstPos = new BlockPos(1, 2, 2);
        var secondPos = new BlockPos(3, 2, 2);
        helper.setBlock(firstPos, ModBlocks.tesseract.get());
        helper.setBlock(secondPos, ModBlocks.tesseract.get());
        var first = (TesseractTile) level.getBlockEntity(helper.absolutePos(firstPos));
        var second = (TesseractTile) level.getBlockEntity(helper.absolutePos(secondPos));
        first.setOwner(owner);
        second.setOwner(owner);
        manager.tryAddChannel(player, "deleted", false);
        var deleted = manager.getChannel(owner, 0);
        first.setChannel(owner, 0);
        second.setChannel(owner, 0);
        var cached = first.getCapability(ForgeCapabilities.ENERGY);
        helper.assertTrue(cached.resolve().orElseThrow() == deleted, "the pipe caches the original channel");
        var invalidations = new AtomicInteger();
        cached.addListener(ignored -> invalidations.incrementAndGet());
        second.removeChannel(player);
        helper.assertTrue(invalidations.get() == 1 && !cached.isPresent(), "deletion invalidates the held handle before a new query");
        helper.runAfterDelay(8, () -> {
            manager.tryAddChannel(player, "replacement", false);
            manager.tryAddChannel(player, "switch target", false);
            var replacement = manager.getChannel(owner, 0);
            var switchTarget = manager.getChannel(owner, 1);
            try {
                helper.assertTrue(deleted.isRemoved() && replacement != deleted && !replacement.isRemoved()
                                && !replacement.generation().equals(deleted.generation()), "channel id 0 is reused with new identity");
                helper.assertTrue(!first.getCapability(ForgeCapabilities.ENERGY).isPresent() && first.getChannelInfo() == null,
                        "the untouched dry terminal has no automation or menu binding after id reuse");
                first.setChannel(owner, 0);
                var previous = first.getCapability(ForgeCapabilities.ENERGY);
                helper.assertTrue(previous.resolve().orElseThrow() == replacement, "explicit selection repairs the binding");
                previous.addListener(ignored -> invalidations.incrementAndGet());
                first.setChannel(owner, 0);
                helper.assertTrue(previous.isPresent() && invalidations.get() == 1, "reselecting the same channel preserves the handle");
                first.setChannel(owner, 1);
                var switched = first.getCapability(ForgeCapabilities.ENERGY);
                helper.assertTrue(!previous.isPresent() && invalidations.get() == 2 && switched.resolve().orElseThrow() == switchTarget,
                        "a manual switch retires the cached handle and exposes the replacement immediately");
                switched.addListener(ignored -> invalidations.incrementAndGet());
                helper.assertTrue(switched.resolve().orElseThrow().receiveEnergy(37, false) == 37
                                && replacement.getFEAmount() == 0 && switchTarget.getFEAmount() == 37,
                        "the refreshed pipe changes only its newly selected channel");
                first.setChannel(null, -1);
                helper.assertTrue(!switched.isPresent() && invalidations.get() == 3
                                && !first.getCapability(ForgeCapabilities.ENERGY).isPresent(), "manual unbinding retires the last handle");
            } finally {
                switchTarget.extractEnergy(37, false);
                manager.tryRemoveChannel(owner, 0);
                manager.tryRemoveChannel(owner, 1);
            }
            helper.succeed();
        });
    }
}
