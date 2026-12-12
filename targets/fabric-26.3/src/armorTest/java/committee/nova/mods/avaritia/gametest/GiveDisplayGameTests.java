package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

import java.util.UUID;

public final class GiveDisplayGameTests {
    @GameTest(structure = "avaritia_armor_test:armor_empty", maxTicks = 100)
    public void give_display(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "GiveDisplayGT");
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        GiveDisplayScenario.run(helper, player);
    }
}
