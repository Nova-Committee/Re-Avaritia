package committee.nova.mods.avaritia.core.singularity;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static committee.nova.mods.avaritia.ContractSources.MAIN_SOURCES;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecentParityP0ContractTest {
    private static final Path ANVIL = MAIN_SOURCES.resolve("common/menu/ExtremeAnvilMenu.java");
    private static final Path CATALYST_RECIPE = MAIN_SOURCES.resolve("common/crafting/recipe/NoConsumeCatalystShapedRecipe.java");
    private static final Path LISTENER = MAIN_SOURCES.resolve("core/singularity/SingularityReloadListener.java");
    private static final Path RECIPE_MIXIN = MAIN_SOURCES.resolve("init/mixins/RecipeManagerMixin.java");
    private static final Path RELOAD_HANDLER = MAIN_SOURCES.resolve("init/handler/ResourceReloadHandler.java");
    private static final Path KUBE_PLUGIN = MAIN_SOURCES.resolve("compat/kubejs/AvaritiaKubeJSPlugin.java");

    @Test
    void extremeAnvilUsesTargetAnvilContractWithoutOverridingFinalResultCalculation() throws IOException {
        String source = compact(Files.readString(ANVIL));

        assertAll(
                () -> assertTrue(source.contains("classExtremeAnvilMenuextendsAnvilMenu")),
                () -> assertFalse(source.contains("voidcreateResult(")),
                () -> assertTrue(source.contains("protectedvoidcreateResultInternal()")),
                () -> assertTrue(source.contains("super.createResultInternal();")),
                () -> assertTrue(source.contains("CommonHooks.fireAnvilCraftPre(")),
                () -> assertTrue(source.contains("CommonHooks.fireAnvilCraftPost(")),
                () -> assertTrue(source.contains("this.setCost(0);"))
        );
    }

    @Test
    void catalystAlwaysReturnsExactlyOneItem() throws IOException {
        String source = compact(Files.readString(CATALYST_RECIPE));

        assertTrue(source.contains("remaining.set(i,stack.copyWithCount(1));"));
        assertFalse(source.contains("remaining.set(i,stack.copy());"));
    }

    @Test
    void singularityPublicationRollsBackAndFinalizesRecipeDerivationAtomically() throws IOException {
        String listener = compact(Files.readString(LISTENER));
        String mixin = compact(Files.readString(RECIPE_MIXIN));
        String reloadHandler = compact(Files.readString(RELOAD_HANDLER));
        String kubePlugin = compact(Files.readString(KUBE_PLUGIN));

        assertAll(
                () -> assertTrue(listener.contains("EnumMap<ScriptSource,List<ScriptOperation>>scriptOperations")),
                () -> assertTrue(listener.contains("AtomicSnapshotTransaction<Snapshot>snapshotTransaction")),
                () -> assertTrue(listener.contains("this.snapshotTransaction.commit(candidate,()->")),
                () -> assertTrue(mixin.contains("finalizeScriptTransaction(()->NeoForge.EVENT_BUS.post(")),
                () -> assertTrue(mixin.contains("recipes.clear();recipes.addAll(originalRecipes);")),
                () -> assertFalse(reloadHandler.contains("addDependency(RELOAD_LISTENER_ID,VanillaServerListeners.RECIPES)"),
                        "26.3 起配方不再是重载监听器，注册顺序由 RecipeManager#finalizeRecipeLoading 注入点保证"),
                () -> assertTrue(mixin.contains("finalizeRecipeLoading"),
                        "配方扩展事件必须在配方加载收尾时触发"),
                () -> assertTrue(kubePlugin.contains(
                        "SingularityReloadListener.INSTANCE.beginScriptTransaction();"))
        );
    }

    private static String compact(String value) {
        return value.replaceAll("\\s+", "");
    }
}
