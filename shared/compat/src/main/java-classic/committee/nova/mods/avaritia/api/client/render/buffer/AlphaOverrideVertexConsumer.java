package committee.nova.mods.avaritia.api.client.render.buffer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.jetbrains.annotations.NotNull;

/**
 * Created by covers1624 on 29/3/22.
 */
public class AlphaOverrideVertexConsumer extends DelegatingVertexConsumer {

    private final int alpha;

    public AlphaOverrideVertexConsumer(VertexConsumer delegate, double alpha) {
        this(delegate, (int) (255 * alpha));
    }

    public AlphaOverrideVertexConsumer(VertexConsumer delegate, int alpha) {
        super(delegate);
        this.alpha = alpha;
    }

    @Override
    //? if 1.21.1 {
    /*public @NotNull VertexConsumer setColor(int red, int green, int blue, int alpha) {
        return super.setColor(red, green, blue, this.alpha);
    *///?} else {
    public @NotNull VertexConsumer color(int r, int g, int b, int a) {
        return super.color(r, g, b, alpha);
    //?}
    }
}
