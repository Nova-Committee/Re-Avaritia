package committee.nova.mods.avaritia.compat;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.api.common.crafting.ICompressorRecipe;
import committee.nova.mods.avaritia.init.registry.ModRecipeTypes;
import committee.nova.mods.avaritia.util.CompressorRecipeEpoch;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

import java.lang.reflect.Method;

@EventBusSubscriber(modid = Const.MOD_ID, value = Dist.CLIENT)
public final class ClientRecipeMaps {
    private static RecipeMap syncedRecipes = RecipeMap.EMPTY;

    private ClientRecipeMaps() {
    }

    public static RecipeMap get() {
        if (!syncedRecipes.values().isEmpty()) {
            return syncedRecipes;
        }

        RecipeMap jeiRecipes = getJeiClientSyncedRecipes();
        if (!jeiRecipes.values().isEmpty()) {
            return jeiRecipes;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.hasSingleplayerServer() && minecraft.getSingleplayerServer() != null) {
            return minecraft.getSingleplayerServer().getRecipeManager().recipeMap();
        }

        return RecipeMap.EMPTY;
    }

    public static ICompressorRecipe compressorRecipe(CraftingInput input, Level level) {
        return get().getRecipesFor(ModRecipeTypes.COMPRESSOR_RECIPE.get(), input, level)
                .findFirst().map(RecipeHolder::value).orElse(null);
    }

    @SubscribeEvent
    public static void onRecipesReceived(RecipesReceivedEvent event) {
        // 缓存 NeoForge 同步到客户端的自定义配方，供 JEI、Jade 等客户端集成共用。
        syncedRecipes = event.getRecipeMap();
        CompressorRecipeEpoch.clientReloaded();
    }

    @SubscribeEvent
    public static void onClientPlayerLoggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        syncedRecipes = RecipeMap.EMPTY;
        CompressorRecipeEpoch.clientReloaded();
    }

    private static RecipeMap getJeiClientSyncedRecipes() {
        try {
            Class<?> internal = Class.forName("mezz.jei.common.Internal");
            Method method = internal.getMethod("getClientSyncedRecipes");
            Object recipes = method.invoke(null);
            if (recipes instanceof RecipeMap recipeMap) {
                return recipeMap;
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
        }
        return RecipeMap.EMPTY;
    }
}
