package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.UUID;

public final class GiveDisplayGameTests {
    @GameTest(template = "avaritia:portable_ui_empty")
    public static void give_display(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "GiveDisplayGT");
        var player = NativeTestPlayers.get(helper.getLevel(), profile);
        GiveDisplayScenario.run(helper, player);
    }
}
