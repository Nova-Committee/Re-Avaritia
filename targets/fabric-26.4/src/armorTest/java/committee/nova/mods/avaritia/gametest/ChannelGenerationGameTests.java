package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.common.menu.TesseractChannelMenu;
import committee.nova.mods.avaritia.common.menu.TesseractMenu;
import committee.nova.mods.avaritia.common.menu.provider.ChannelSelectMenuProvider;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.core.channel.ServerChannelManager;
import committee.nova.mods.avaritia.init.registry.ModBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class ChannelGenerationGameTests {
    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void channel_selection_tracks_block_lock(GameTestHelper helper) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "SelectorGT"), false);
        var guest = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), guest, cookie);
        var pos = new BlockPos(1, 2, 2);
        helper.setBlock(pos, ModBlocks.tesseract.get());
        var tile = (TesseractTile) level.getBlockEntity(helper.absolutePos(pos));
        guest.setPos(Vec3.atCenterOf(tile.getBlockPos()));
        tile.setOwner(UUID.randomUUID());
        var manager = ServerChannelManager.getInstance();
        manager.tryAddChannel(guest, "original", false);
        manager.tryAddChannel(guest, "target", false);
        try {
            tile.setLocked(true);
            guest.openMenu(new ChannelSelectMenuProvider(tile));
            ((TesseractChannelMenu) guest.containerMenu).confirmChannel(guest, (byte) 0, 0);
            helper.assertTrue(guest.containerMenu instanceof TesseractMenu, "first binding is still possible");
            var openedLocked = guest.containerMenu;
            tile.setLocked(false);
            openedLocked.clickMenuButton(guest, 5);
            helper.assertTrue(guest.containerMenu instanceof TesseractChannelMenu, "unlock permits selection without reopening");
            var selector = (TesseractChannelMenu) guest.containerMenu;
            tile.setLocked(true);
            selector.confirmChannel(guest, (byte) 0, 1);
            helper.assertTrue(guest.containerMenu == selector && tile.getChannelID() == 0, "lock prevents rebinding");
            tile.setLocked(false);
            selector.confirmChannel(guest, (byte) 0, 1);
            helper.assertTrue(guest.containerMenu instanceof TesseractMenu && tile.getChannelID() == 1,
                    "an explicit retry after unlocking succeeds");
            var openedUnlocked = guest.containerMenu;
            tile.setLocked(true);
            openedUnlocked.clickMenuButton(guest, 5);
            helper.assertTrue(guest.containerMenu == openedUnlocked, "lock prevents opening a selector");
        } finally {
            guest.closeContainer();
            manager.tryRemoveChannel(guest.getUUID(), 0);
            manager.tryRemoveChannel(guest.getUUID(), 1);
        }
        helper.succeed();
    }

    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void dry_terminal_rejects_reused_channel_id(GameTestHelper helper) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "ChannelReuseGT"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var owner = player.getUUID();
        var manager = ServerChannelManager.getInstance();
        var oldPos = new BlockPos(1, 2, 2);
        var otherPos = new BlockPos(3, 2, 2);
        helper.setBlock(oldPos, ModBlocks.tesseract.get());
        helper.setBlock(otherPos, ModBlocks.tesseract.get());
        var old = (TesseractTile) level.getBlockEntity(helper.absolutePos(oldPos));
        var other = (TesseractTile) level.getBlockEntity(helper.absolutePos(otherPos));
        manager.tryAddChannel(player, "deleted", false);
        var deleted = manager.getChannel(owner, 0);
        old.setChannel(owner, 0);
        other.setChannel(owner, 0);
        helper.assertTrue(old.getItemHandler(Direction.UP) == deleted, "the engine terminal exposes the original channel");
        other.removeChannel(player);
        helper.runAfterDelay(8, () -> {
            manager.tryAddChannel(player, "replacement", false);
            var replacement = manager.getChannel(owner, 0);
            try {
                helper.assertTrue(deleted.isRemoved() && replacement != deleted && !replacement.isRemoved()
                                && !replacement.generation().equals(deleted.generation()), "channel slot zero is reused with fresh identity");
                helper.assertTrue(old.getItemHandler(Direction.UP) == null && old.getSlotsForFace(Direction.UP).length == 0,
                        "the untouched dry terminal exposes no automation ports after reuse");
                helper.assertTrue(old.getChannelInfo() == null && old.getChannel().isRemoved(), "the menu lookup has no binding either");
                old.setChannel(owner, 0);
                helper.assertTrue(old.getItemHandler(Direction.UP) == replacement, "explicit rebinding restores automation");
            } finally {
                manager.tryRemoveChannel(owner, 0);
            }
            helper.succeed();
        });
    }
}
