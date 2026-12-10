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
}
