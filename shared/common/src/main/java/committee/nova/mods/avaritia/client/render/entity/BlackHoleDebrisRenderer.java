package committee.nova.mods.avaritia.client.render.entity;

import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Exposes the native block display renderer for debris with our own lifespan. */
public final class BlackHoleDebrisRenderer extends DisplayRenderer.BlockDisplayRenderer {
    public BlackHoleDebrisRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
