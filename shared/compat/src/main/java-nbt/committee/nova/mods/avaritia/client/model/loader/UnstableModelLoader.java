package committee.nova.mods.avaritia.client.model.loader;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import committee.nova.mods.avaritia.client.model.loader.base.BaseGeometry;
import committee.nova.mods.avaritia.client.model.loader.base.BaseModelLoader;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.resources.ResourceLocation;
//? if forge {
/*import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
*///?}

import java.util.List;
import java.util.function.Function;


public class UnstableModelLoader extends BaseModelLoader<UnstableModelLoader.UnstableGeometry> {
    public static final UnstableModelLoader INSTANCE = new UnstableModelLoader();

    @Override
    public UnstableGeometry read(JsonObject modelContents, JsonDeserializationContext deserializationContext) throws JsonParseException {
        BlockModel baseModel = deserializationContext.deserialize(clear(modelContents, "unstable"), BlockModel.class);
        List<ResourceLocation> unstableMaskTexture = getMasks(modelContents, "unstable");

        return new UnstableModelLoader.UnstableGeometry(baseModel, unstableMaskTexture);
    }

    public static class UnstableGeometry extends BaseGeometry<UnstableGeometry> {
        private final List<ResourceLocation> maskTextures;

        public UnstableGeometry(final BlockModel baseModel, final List<ResourceLocation> maskTextures) {
            super(baseModel);
            this.maskTextures = maskTextures;
        }

        @Override
        //? if forge {
        /*public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ItemOverrides overrides, ResourceLocation modelLocation) {
            BakedModel baseBakedModel = this.baseModel.bake(baker, this.baseModel, spriteGetter, modelState, modelLocation, true);
        *///?} else {
        public BakedModel bake(BakedModel nativeBase, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState, ItemOverrides overrides, ResourceLocation modelLocation) {
            BakedModel baseBakedModel = nativeBase;
        //?}
            return new UnstableBakeModel(baseBakedModel, maskTextures);
        }
    }
}
