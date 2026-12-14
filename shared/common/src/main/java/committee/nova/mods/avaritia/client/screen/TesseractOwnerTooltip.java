package committee.nova.mods.avaritia.client.screen;

import com.mojang.authlib.GameProfile;
import committee.nova.mods.avaritia.Const;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.UUID;
import java.util.function.Function;

/** One binding per lock button. Only the open menu identifies the device owner. */
final class TesseractOwnerTooltip {
    private final Button button;
    private final UUID owner;
    private final UUID publicOwner;
    private final Function<GameProfile, UUID> id;
    private final Function<GameProfile, String> name;
    private Label displayed;

    TesseractOwnerTooltip(Button button, UUID owner, Function<GameProfile, UUID> id, Function<GameProfile, String> name) {
        this.button = button;
        this.owner = owner;
        this.publicOwner = id.apply(Const.AVARITIA_FAKE_PLAYER);
        this.id = id;
        this.name = name;
        update();
    }

    void update() {
        GameProfile profile = currentProfile(Minecraft.getInstance());
        Label next = resolve(owner, publicOwner, profile == null ? null : id.apply(profile),
                profile == null ? null : name.apply(profile));
        if (!next.equals(displayed)) {
            button.setTooltip(Tooltip.create(Component.translatable("gui.avaritia.owner", next.component())));
            displayed = next;
        }
    }

    private GameProfile currentProfile(Minecraft client) {
        if (owner == null || publicOwner.equals(owner) || client.getConnection() == null) return null;
        if (client.player != null && owner.equals(client.player.getUUID())) return client.player.getGameProfile();
        var info = client.getConnection().getPlayerInfo(owner);
        return info == null ? null : info.getProfile();
    }

    static Label resolve(UUID owner, UUID publicOwner, UUID profileId, String name) {
        if (owner == null || (owner.getMostSignificantBits() == 0 && owner.getLeastSignificantBits() == 0)) {
            return new Label("gui.avaritia.owner.unknown", null);
        }
        if (owner.equals(publicOwner)) return new Label("gui.avaritia.owner.public", null);
        if (owner.equals(profileId) && name != null && !name.isBlank()) return new Label(null, name);
        // An absent roster entry alone cannot distinguish a disconnect from a hidden player.
        return new Label("gui.avaritia.owner.unavailable", owner.toString().substring(0, 8));
    }

    record Label(String key, String value) {
        Component component() {
            if (key == null) return Component.literal(value);
            return value == null ? Component.translatable(key) : Component.translatable(key, value);
        }
    }
}
