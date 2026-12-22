package committee.nova.mods.avaritia.client.model.loader.base;

import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
//? if forge {
/*import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
*///?} else {
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.jetbrains.annotations.NotNull;
//?}

import java.util.function.Function;

/**
 * @author cnlimiter
 */
public abstract class BaseGeometry<U extends IUnbakedGeometry<U>> implements IUnbakedGeometry<U> {
    public final BlockModel baseModel;

    public BaseGeometry(BlockModel baseModel) {
        this.baseModel = baseModel;
    }


    @Override
    //? if forge {
    /*public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
    *///?} else {
    public void resolveParents(@NotNull Function<ResourceLocation, UnbakedModel> modelGetter, @NotNull IGeometryBakingContext context) {
    //?}
        baseModel.resolveParents(modelGetter);
    }
}
