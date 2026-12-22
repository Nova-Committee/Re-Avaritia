# Script engines and Java API

The [target matrix](targets.md) distinguishes bundled integrations from excluded source. Install an engine and its dependencies for the exact Minecraft version and loader. Without an engine, use the corresponding datapack or a small Java addon.

## Integration entry points

| Target | KubeJS build / registration | CraftTweaker build / registration |
| --- | --- | --- |
| Forge 1.20.1 | `2001.6.5-build.20`, `init.compat.kubejs.KubeJSAvaritiaPlugin`. [Build](../../../targets/forge-1.20.1/gradle.properties) · [Plugin](../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/init/compat/kubejs/KubeJSAvaritiaPlugin.java#L29) | `14.0.12`, `init.compat.crafttweaker.CraftingTable` and shared `@ZenRegister` classes. [Build](../../../targets/forge-1.20.1/build.gradle#L131) · [Table](../../../targets/forge-1.20.1/src/main/java/committee/nova/mods/avaritia/init/compat/crafttweaker/CraftingTable.java#L30) |
| Fabric 1.20.1 | Same version, Fabric artifact and target-local `KubeJSAvaritiaPlugin`. [Build](../../../targets/fabric-1.20.1/build.gradle#L39) · [Plugin](../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/init/compat/kubejs/KubeJSAvaritiaPlugin.java#L29) | `14.0.12` Fabric artifact, target-local table and shared `@ZenRegister` classes. [Build](../../../targets/fabric-1.20.1/gradle.properties) · [Table](../../../shared/fabric/src/main/java/committee/nova/mods/avaritia/init/compat/crafttweaker/CraftingTable.java#L31) |
| NeoForge 1.21.1 | `2101.7.2-build.336`, `init.compat.kubejs.AvaritiaKubeJSPlugin`. [Build](../../../targets/neoforge-1.21.1/gradle.properties) · [Plugin](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/compat/kubejs/AvaritiaKubeJSPlugin.java#L38) | `21.0.27`, target-local `@ZenRegister` classes and recipe managers. [Build](../../../targets/neoforge-1.21.1/build.gradle#L161) · [Table](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/compat/crafttweaker/CraftingTable.java#L37) |
| NeoForge 1.21.11 | Plugin Java package excluded by build, despite plugin descriptor in resources. [Exclusion](../../../targets/neoforge-1.21.11/build.gradle#L23) · [Descriptor](../../../targets/neoforge-1.21.11/src/main/resources/kubejs.plugins.txt) | Absent. [Build](../../../targets/neoforge-1.21.11/build.gradle) |
| NeoForge 26.1.2 | `26.1.2-8.0.1+neoforge` compile dependency, `compat.kubejs.AvaritiaKubeJSPlugin`. [Catalog](../../../targets/neoforge-26.1.2/gradle/libs.versions.toml#L10) · [Plugin](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/compat/kubejs/AvaritiaKubeJSPlugin.java#L44) | Absent. [Build](../../../targets/neoforge-26.1.2/build.gradle) |
| NeoForge 26.3 | Plugin compiled, also against `26.1.2-8.0.1+neoforge`. A matching 26.3 KubeJS and Rhino pair is unverified. [Catalog](../../../targets/neoforge-26.3/gradle/libs.versions.toml#L10) · [Plugin](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/compat/kubejs/AvaritiaKubeJSPlugin.java#L44) · [Optional ranges](../../../targets/neoforge-26.3/src/main/templates/META-INF/neoforge.mods.toml#L65) | Absent. [Build](../../../targets/neoforge-26.3/build.gradle) |
| NeoForge 26.4 | Plugin compiled, also against `26.1.2-8.0.1+neoforge`. A matching 26.4 KubeJS and Rhino pair is unverified. [Catalog](../../../targets/neoforge-26.4/gradle/libs.versions.toml#L10) · [Plugin](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/compat/kubejs/AvaritiaKubeJSPlugin.java#L44) · [Optional ranges](../../../targets/neoforge-26.4/src/main/templates/META-INF/neoforge.mods.toml#L65) | Absent. [Build](../../../targets/neoforge-26.4/build.gradle) |
| Fabric 26.3 | Java implementation excluded. [Exclusion](../../../targets/fabric-26.3/build.gradle#L69) · [Descriptor](../../../targets/fabric-26.3/src/main/resources/kubejs.plugins.txt) | Java implementation excluded by the same build. |
| Fabric 26.4 | Java implementation excluded. [Exclusion](../../../targets/fabric-26.4/build.gradle#L93) · [Descriptor](../../../targets/fabric-26.4/src/main/resources/kubejs.plugins.txt) | Java implementation excluded by the same build. |

## KubeJS

Put `.js` files in `kubejs/server_scripts/`. Use `AvaritiaEvents.singularity` for singularities and `ServerEvents.recipes` with `event.recipes.avaritia` for ordinary recipe edits. `register(id[, builder])` accepts a full singularity ID. Colors are integers in overlay, underlay order. Use `setDisplayName`, `setColors`, `setCount`, `setTimeCost`, `setIngredient`, `setEnabled` and `setRecipeEnabled` for the definition. [1.20.1 event](../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/init/compat/kubejs/event/SingularityRegisterEventJS.java#L18) · [1.21.1 event](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/compat/kubejs/event/SingularityRegisterEventJS.java#L27) · [NeoForge 26.x event](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/compat/kubejs/event/SingularityRegisterEventJS.java#L32)

```javascript
AvaritiaEvents.singularity(event => {
    event.register('example:phantom_membrane', singularity => singularity
        .setDisplayName('Phantom Membrane Singularity')
        .setColors(0x496ACE, 0x24396A)
        .setCount(8)
        .setTimeCost(40)
        .setIngredient(Ingredient.of('minecraft:phantom_membrane'))
        .setEnabled(true)
        .setRecipeEnabled(true))
})

ServerEvents.recipes(event => {
    const avaritia = event.recipes.avaritia
    avaritia.compressor('minecraft:kelp', 'minecraft:dried_kelp').inputCount(4).timeCost(40)
        .id('example:script_compress')
    avaritia.shaped_table(2, 'minecraft:flint', ['GS'], { G: 'minecraft:gravel', S: 'minecraft:sand' })
        .id('example:script_shaped')
})
```

| Entry | Forge / Fabric 1.20.1 | NeoForge 1.21.1 / compiled NeoForge 26.x |
| --- | --- | --- |
| `compressor` | `ingredient, result` then `.inputCount(n).timeCost(ticks)` | Same schema order, followed by optional `inputCount`, `timeCost`. Set both explicitly in portable scripts. |
| `shaped_table` | `tier, result, pattern, key` | `tier, result, pattern, key[, compatible]` |
| `shapeless_table` | `tier, result, ingredients` | `result, ingredients` or `result, tier, ingredients` |
| `infinity_catalyst` | `group, ingredients[, count]` | Same constructor forms |
| `eternal_singularity` | `ingredients[, count]` | `ingredients, count` or `group, ingredients, count`. The JSON eternal recipe uses the singularity-dependent matcher described in the [data reference](datapack.md#recipe-fields-and-matching). |
| `extreme_smithing` | `result, template, base, addition` | Same constructor order |
| `no_consume_catalyst_shaped` | Use JSON; plugin does not register this schema | `pattern, key, result, tier` |

Check native KubeJS wrappers such as `Ingredient.of` and the engine's script log on the actual install. Check the [1.20.1 plugins](../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/init/compat/kubejs/), [shared schemas](../../../shared/compat/src/main/java-legacy-api/committee/nova/mods/avaritia/init/compat/kubejs/), [NeoForge 1.21.1 schemas](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/compat/kubejs/schema/) and [NeoForge 26.1.2, 26.3 and 26.4 schemas](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/compat/kubejs/schema/).

### Keep, damage or replace a table ingredient

With KubeJS 6 on Forge or Fabric 1.20.1, KubeJS 7 on NeoForge 1.21.1, or KubeJS 8 on NeoForge 26.1.2, attach an action to the table recipe. This example needs a populated `forge:tools/knives` item tag. Use your pack's actual tag in both places.

```javascript
ServerEvents.recipes(event => {
    const knife = '#forge:tools/knives'
    const recipe = event.recipes.avaritia.shaped_table(
        4, Item.of('minecraft:melon_slice', 9), ['AB'], { A: knife, B: 'minecraft:melon' }
    ).id('example:slice_melon')
    recipe.damageIngredient(knife)
})
```

One melon gives nine slices and costs one durability point. To change the behavior, replace the final call with `recipe.damageIngredient(knife, 3)`, `recipe.keepIngredient(knife)` or `recipe.replaceIngredient(knife, 'minecraft:emerald')`. These calls also work with `shapeless_table` using the version-specific argument order above. Test the actual output and tool after `/reload`. An accepted script alone does not confirm that the installed table supports the action.

Matching KubeJS and Rhino pairs remain unverified on 26.3 and 26.4. Treat the older artifacts as compile-time references only. Use [data pack rules](datapack.md#tiered-table-ingredient-actions) there and on targets without KubeJS integration, including NeoForge 1.21.11 and Fabric 26.3 and 26.4.

## CraftTweaker

Put `.zs` files in `scripts/`. On Forge/Fabric 1.20.1 use `mods.avaritia.Compressor` and `mods.avaritia.CraftingTable` for the static methods. On NeoForge 1.21.1 use the recipe managers `<recipetype:avaritia:compressor_recipe>` and `<recipetype:avaritia:crafting_table_recipe>` for instance methods. Use a unique path such as `example/compress` as a recipe name. The managers assign the `crafttweaker` namespace; a singularity registration takes its full namespaced ID. [Legacy compressor](../../../shared/compat/src/main/java-legacy-api/committee/nova/mods/avaritia/init/compat/crafttweaker/CompressorCrafting.java#L24) · [NeoForge manager IDs](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/registry/ModRecipeTypes.java#L25) · [NeoForge compressor](../../../shared/compat/src/main/java-legacy-api/committee/nova/mods/avaritia/init/compat/crafttweaker/CompressorCrafting.java#L24)

- `mods.avaritia.Singularity.register(id, displayName, overlayColor, underlayColor, count, timeCost, ingredient, enabled, recipeEnabled)` is static on all three supported targets. Also exposes `removeRecipe(id)`, `remove(id)`, `removeAllRecipe()` and `removeAll()`. [1.20.1](../../../shared/compat/src/main/java-classic/committee/nova/mods/avaritia/init/compat/crafttweaker/SingularityCrafting.java#L19) · [1.21.1](../../../shared/compat/src/main/java-classic/committee/nova/mods/avaritia/init/compat/crafttweaker/SingularityCrafting.java#L15)
- Compressor: `addRecipe(name, input, output, inputCount, timeCost)`. Table: `addShaped(name, tier, output, rows)`, `addShapeless(name[, tier], output, inputs)`, `addCatalyst(name[, group], inputs, count)`, and `addEnternal(name, inputs[, count])` with the spelling shown. The three-argument `addEnternal` is a Forge 1.20.1 instance method on `<recipetype:avaritia:crafting_table_recipe>`; the two-argument overload is static. Both are static on Fabric 1.20.1 and instance methods on NeoForge 1.21.1. `remove(output)` filters by result item. The compressor's `remove` is static on all three targets. The table's `remove` is static on 1.20.1 and an instance method on NeoForge 1.21.1. [Forge](../../../targets/forge-1.20.1/src/main/java/committee/nova/mods/avaritia/init/compat/crafttweaker/CraftingTable.java#L35) · [Fabric](../../../shared/fabric/src/main/java/committee/nova/mods/avaritia/init/compat/crafttweaker/CraftingTable.java#L36) · [NeoForge](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/compat/crafttweaker/CraftingTable.java#L40)
- Extreme smithing: `addRecipe(name, template, base, additions, output)`, static on 1.20.1. On NeoForge 1.21.1 call the instance method on `<recipetype:avaritia:extreme_smithing_recipe>`. [Legacy](../../../shared/compat/src/main/java-legacy-api/committee/nova/mods/avaritia/init/compat/crafttweaker/ExtremeSmithingCrafting.java#L24) · [NeoForge](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/compat/crafttweaker/ExtremeSmithingCrafting.java#L24)

```zenscript
mods.avaritia.Singularity.register("example:echo_shard", "Echo Shard Singularity", 0x496ACE, 0x24396A,
    8, 40, <item:minecraft:echo_shard>, true, true);

// NeoForge 1.21.1. On 1.20.1 use mods.avaritia.Compressor for this call.
<recipetype:avaritia:compressor_recipe>.addRecipe("example/compress", <item:minecraft:clay_ball>,
    <item:minecraft:brick>, 4, 40);
```

## Java API

All nine targets ship `committee.nova.mods.avaritia.ModApi`. Call `registerSingularity(id, Consumer<Singularity>)` from the addon's platform initialization, before server data is loaded. IDs use `ResourceLocation` through 1.21.1 and `Identifier` for 1.21.11 and 26.x. `addModShapelessRecipe(ItemStack result, List<ItemStack> ingredients, int tier)` and `addSingularityRecipe(Singularity)` build recipe objects. The NeoForge targets return `RecipeHolder`s; Forge 1.20.1 and Fabric return the recipe object. The caller still needs the target's recipe registration path. For singularity definitions, the reload handler generates the eligible compressor recipe from the registered definition. [Each target's `ModApi`](targets.md) · [Modern NeoForge registration](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/ModApi.java#L63) · [Modern Fabric registration](../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/ModApi.java#L50)

## Precedence and reload

- Effective singularity definitions are merged in order `datapack < Java API < CraftTweaker < KubeJS`. Higher sources replace the same ID and later operations in the same source run last. The target must compile the source's integration to use it. This is the singularity operation order, independent of ordinary recipe engine priority. [1.20.1 merge](../../../targets/forge-1.20.1/src/main/java/committee/nova/mods/avaritia/core/singularity/SingularityReloadListener.java#L225) · [NeoForge 1.21.1 merge](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/core/singularity/SingularityReloadListener.java#L271) · [Modern NeoForge merge](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/core/singularity/SingularityReloadListener.java#L284) · [Fabric 26.3 merge](../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/core/singularity/SingularityReloadListener.java#L220)
- `removeRecipe(id)` suppresses the derived recipe while keeping the definition. `remove(id)` removes the definition and suppresses its derived recipe. The bulk methods are named `removeAllRecipe()` and `removeAll()`. On modern NeoForge, a removal also marks the conventional recipe ID for deletion before regeneration. A later `register` can restore the definition and allow the generated recipe to be rebuilt. See [independent datapack recipe behavior](datapack.md#reload-and-precedence).
- Edits in server scripts and datapacks are picked up at the next successful server-resource transaction (world load or `/reload`). The Java declarations persist in process; editing Java code requires rebuilding the addon and restarting. On 26.x NeoForge with KubeJS the plugin clears the script operations in `beforeRecipeLoading`. NeoForge 26.3 and 26.4 commit during recipe finalization. 1.20.1 and NeoForge 1.21.1 use a reload finalizer after script operations. Confirm the result after reload and then a second reload after removing or changing a script. [KubeJS transaction](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/compat/kubejs/AvaritiaKubeJSPlugin.java#L64) · [NeoForge 26.3 and 26.4 commit](../../../shared/neoforge/src/main/java-pipeline/committee/nova/mods/avaritia/mixin/RecipeManagerMixin.java#L58) · [Fabric 1.20.1 barrier](../../../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/init/mixins/SingularityServerResourcesMixin.java#L34) · [Forge and NeoForge finalizers](targets.md)
