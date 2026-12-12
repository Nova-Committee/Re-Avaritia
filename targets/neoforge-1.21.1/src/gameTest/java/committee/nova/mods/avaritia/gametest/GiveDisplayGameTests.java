package committee.nova.mods.avaritia.gametest;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(Const.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GiveDisplayGameTests {
    @GameTest(template = "portable_ui_empty")
    public static void give_display(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "GiveDisplayGT");
        var player = FakePlayerFactory.get(helper.getLevel(), profile);
        GiveDisplayScenario.run(helper, player);
    }
}
