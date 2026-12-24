# Datapack formats and recipes

Use the corresponding [target and source row](targets.md) for each format. Paths below are relative to the root of a datapack.

## Pack layout

Place `pack.mcmeta` and `data/` at the root of a folder or ZIP under `<world>/datapacks/`. Copy one of the complete examples into that directory. Each contains three recipes and a singularity definition. For each of 26.3 and 26.4, the two loaders share a server-data format and use different singularity encodings.

| Minecraft / loader | Example folder | `pack` metadata | Vanilla directories under `data/<namespace>/` |
| --- | --- | --- | --- |
| 1.20.1 Forge or Fabric | [avaritia-example-1.20.1](../examples/avaritia-example-1.20.1/) | `pack_format: 15` | `recipes/`, `tags/items/`, `tags/blocks/`, `loot_tables/`, `advancements/` |
| 1.21.1 NeoForge | [avaritia-example-1.21.1](../examples/avaritia-example-1.21.1/) | `pack_format: 48` | `recipe/`, `tags/item/`, `tags/block/`, `loot_table/`, `advancement/` |
| 1.21.11 NeoForge | [avaritia-example-1.21.11](../examples/avaritia-example-1.21.11/) | `min_format` and `max_format` both `[94, 1]` | Same singular vanilla directories |
| 26.1.2 NeoForge | [avaritia-example-26.1.2](../examples/avaritia-example-26.1.2/) | Both `[101, 1]` | Same singular vanilla directories |
| 26.3 NeoForge | [avaritia-example-26.3-neoforge](../examples/avaritia-example-26.3-neoforge/) | Both `[121, 0]` | Same singular vanilla directories |
| 26.4 NeoForge | [avaritia-example-26.4-neoforge](../examples/avaritia-example-26.4-neoforge/) | Both `[129, 0]` | Same singular vanilla directories |
| 26.3 Fabric | [avaritia-example-26.3-fabric](../examples/avaritia-example-26.3-fabric/) | Both `[121, 0]` | Same singular vanilla directories |
| 26.4 Fabric | [avaritia-example-26.4-fabric](../examples/avaritia-example-26.4-fabric/) | Both `[129, 0]` | Same singular vanilla directories |

The mod uses `singularities/` in every target. Preserve nested paths in IDs, for example `data/example/singularities/minerals/tin.json` has ID `example:minerals/tin`. `name` must match that ID and the listener skips IDs whose path starts with `_`. Use the same namespace and relative path as the lower-priority pack for intentional overrides. [Target assets and listeners](targets.md)

## Ingredient and result formats

| Family | Ingredient for new files | Ordinary result | Serializer path |
| --- | --- | --- | --- |
| Forge / Fabric 1.20.1 | `{"item":"minecraft:iron_ingot"}` or `{"tag":"minecraft:logs"}` | `{"item":"minecraft:iron_ingot","count":1}` | `fromJson` and `Ingredient.fromJson`. The compressor reads an ingredient object. Table ingredient entries can use supported vanilla alternatives. [Forge](targets.md#forge-1201) · [Fabric](targets.md#fabric-1201) |
| NeoForge 1.21.1 | Same item/tag objects | `{"id":"minecraft:iron_ingot","count":1}` with optional `components` | `Ingredient.CODEC` and `ItemStack.STRICT_CODEC`. [NeoForge 1.21.1](targets.md#neoforge-1211) |
| NeoForge 1.21.11 | `"minecraft:iron_ingot"` or `"#minecraft:logs"` | `{"id":"minecraft:iron_ingot","count":1}` with optional `components` | Native `Ingredient` and `ItemStack` under the recipe compatibility codecs. [NeoForge 1.21.11](targets.md#neoforge-12111) |
| NeoForge 26.1.2 / 26.3 / 26.4 and Fabric 26.3 / 26.4 | Modern item/tag strings | Same `id` / `count` / `components` | Native `Ingredient` and `ItemStackTemplate` under the recipe compatibility codecs. [26.1.2 NeoForge](targets.md#neoforge-2612) · [26.3 NeoForge](targets.md#neoforge-263) · [26.4 NeoForge](targets.md#neoforge-264) · [26.3 Fabric](targets.md#fabric-263) · [26.4 Fabric](targets.md#fabric-264) |

On 1.21.11 and 26.x the mod's recipe compatibility codecs accept legacy ingredient objects and map legacy result `item` to `id`. On modern NeoForge, the legacy tag object is routed through `avaritia:tag`. Modern Fabric also translates the legacy `avaritia:nbt` recipe ingredient into a `fabric:components` ingredient matching `minecraft:custom_data`. The singularity definition has its own parser. On modern NeoForge it goes directly through the conditional singularity codec. Use ingredient strings there even if an old generated singularity file shows an object. Modern Fabric's singularity parser explicitly normalizes both forms. [NeoForge recipe codec](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/api/common/crafting/RecipeCodecs.java#L86) · [Ingredient registration](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/init/registry/ModIngredients.java#L20) · [Fabric singularity parser](../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/util/SingularityUtils.java#L35)

Use registered item IDs and positive result counts within the stack's limits. For a result with a specific singularity ID, prefer a generated result. Its ID lives in NBT `Id` on 1.20.1, in `avaritia:singularity_id` on NeoForge 1.21.1 and later, and in `minecraft:custom_data` with string `Id` on Fabric 26.3 and 26.4. For explicit 1.21+ results use a `components` object. On Fabric 1.20.1, the `RecipeIngredients.resultFromJson` helper supports optional `nbt` as SNBT or a JSON object. It is used by the table, compressor and smithing recipe readers. [Forge stack](../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/util/SingularityUtils.java#L103) · [NeoForge 1.21.1 component](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/registry/ModDataComponents.java#L47) · [Modern NeoForge component](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/init/registry/ModDataComponents.java#L82) · [Fabric 26.3 stack](../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/util/SingularityUtils.java#L127) · [Fabric 1.20.1 result reader](../../../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/common/crafting/recipe/RecipeIngredients.java#L45)

## Recipe fields and matching

Use the serializer ID as JSON `type`. Each serializer and all target variants are linked under **Recipes** in the [target matrix](targets.md).

| `type` | Fields and behavior |
| --- | --- |
| `avaritia:compressor` | `ingredient`, `result`, `timeCost` required. `inputCount` defaults to `1000`. `timeCost` is in ticks. Supply positive integers for both. The recipe readers use integer decoding without a positive range check, and the machine applies its tier's input and time multipliers. |
| `avaritia:shaped_table` | `pattern`, `key`, `result`; `tier` defaults to `0`, `compatible` to `false`. Use equal-width rows, reserve spaces for empty slots, define each used symbol and keep the pattern within the chosen grid. The 1.20.1 shaped parser checks dimensions against an explicit tier at load time. Later codecs validate the pattern and matching checks the selected grid/tier. |
| `avaritia:shapeless_table` | `ingredients`, `result`; `tier` defaults to `0`. Use a nonempty list with at most one ingredient for each grid slot. Newer codecs reject empty or over-81-entry lists. The actual machine grid still limits what can match. |
| `avaritia:no_consume_catalyst_shaped` | `pattern`, `key`, `result`, optional `tier` (all NeoForge targets default to `4`, Forge 1.20.1 and both Fabric targets to `0`). Put `avaritia:infinity_catalyst` in `key` and reference its symbol in `pattern`. The recipe returns one catalyst from each matching occupied catalyst slot. Catalyst identity is fixed in the serializer's recipe class. |
| `avaritia:infinity_catalyst` | `ingredients`, optional `group` (default `"default"`) and `count` (default `1`). Output is fixed to the Infinity Catalyst at tier 4. The default group combines the current singularity set with the listed inputs. A different group uses the listed inputs. Supply a nonempty list, which the modern codecs require. On NeoForge 1.21.1 the constructor stores `count` but builds a one-item result. |
| `avaritia:eternal_singularity` | `ingredients` (can be `[]`), optional `count` (default `1`). Output is the Eternal Singularity at tier 4. The current singularity snapshot supplies ingredients. Forge and NeoForge use special matching for each eligible singularity, so listing extra inputs is not a portable way to require them. Forge 1.20.1 and NeoForge 1.21.1 store `count` but construct a one-item result. |
| `avaritia:full_matter_cluster` | `ingredients`, optional `group` and `count` (default `"default"` / `1`). Fixed full matter cluster output, tier 1. The recipe also checks for a matter cluster with at least 4096 stored items. |
| `avaritia:extreme_smithing` | Required `template`, `base`, `addition`, `result`, with the target's ingredient and stack format. Use the Extreme Smithing Table. |

The Sculk Table recipe for disc 5 now uses `avaritia:music_disc_5` and the matching `avaritia:recipes/misc/music_disc_5` advancement. Update data pack paths, recipe unlocks and script filters that previously targeted `minecraft:music_disc_5` to modify the mod route. The old ID now selects vanilla's nine `minecraft:disc_fragment_5` recipe. Both routes output `minecraft:music_disc_5`, so output-only filters can affect both. Existing advancement progress is not copied to the new ID.

Mod tables map `tier` `1` to Sculk 3×3, `2` to Nether 5×5, `3` to End 7×7 and `4` to Extreme 9×9. A nonzero tier is an exact tier match. At `0`, the matcher checks whether the recipe fits the available mod grid. For the vanilla 3×3 bench use the vanilla serializer. The `compatible` flag is separately stored by the shaped serializer. Retain the shipped value when overriding an existing recipe. [1.20.1 tier and matching](../../../targets/forge-1.20.1/src/main/java/committee/nova/mods/avaritia/common/crafting/recipe/ShapedTableCraftingRecipe.java#L188) · [Modern tier enum](../../../shared/compat/src/main/java-components/committee/nova/mods/avaritia/init/registry/enums/ModCraftTier.java#L14) · [1.21.1 pattern codec](../../../shared/neoforge/src/main/java/committee/nova/mods/avaritia/api/common/crafting/ShapedRecipePatternCodecs.java#L30)

For a minimal Eternal Singularity recipe use `{"type":"avaritia:eternal_singularity","ingredients":[]}`. For a minimal alternate Infinity Catalyst recipe (NeoForge 26.x ingredient form) use this in a test pack. The given item forms and paths can be adapted using the table above.

```json
{
  "type": "avaritia:infinity_catalyst",
  "group": "example_alternate",
  "ingredients": ["minecraft:echo_shard"],
  "count": 1
}
```

## Tiered table ingredient actions

`avaritia:shaped_table` and `avaritia:shapeless_table` accept an optional `ingredient_actions` array with up to 81 rules. The array works without a script engine. Install a build that reads these actions on both the client and server before enabling the recipe. Older builds may consume the tool. Recipes without actions keep their original network format.

This [NeoForge 1.21.1 recipe](../../../targets/neoforge-1.21.1/src/gameTest/resources/data/avaritia_gametest/recipe/tier_action_damage.json) turns a melon into nine slices on the Extreme table and takes one durability point from the pickaxe. You can substitute your pack's knife tag. Use the ingredient and output syntax for [1.20.1](../../../targets/forge-1.20.1/src/gameTest/resources/data/avaritia_gametest/recipes/tier_action_damage.json) or [newer versions](../../../shared/neoforge/src/gameTest/resources-pipeline/data/avaritia_gametest/recipe/tier_action_damage.json) as appropriate.

```json
{
  "type": "avaritia:shaped_table",
  "tier": 4,
  "pattern": ["AB"],
  "key": {"A": {"tag": "minecraft:pickaxes"}, "B": {"item": "minecraft:melon"}},
  "result": {"id": "minecraft:melon_slice", "count": 9},
  "ingredient_actions": [{"filter": {"index": 0}, "action": {"type": "damage"}}]
}
```

Each occupied slot uses its first matching rule. A slot with no match keeps the usual recipe remainder, including empty buckets and bottles. Omitting `filter` selects every ingredient. A nonempty `ingredient_actions` list takes precedence over KubeJS rules.

- `filter.item` accepts an ingredient, including a tag. If you also set `filter.index`, both conditions must match.
- `filter.index` counts from zero in the recipe. For a shaped recipe, count across rows before mirroring. The 1.20.1 parser keeps the full pattern. Later parsers trim outer blank rows and columns. Internal blanks take an index but cannot be selected. For a shapeless recipe, use the ingredient's position in the declared list. The table matches each entry to a distinct occupied slot. See the [shapeless example](../../../targets/neoforge-1.21.1/src/gameTest/resources/data/avaritia_gametest/recipe/tier_action_replace.json).
- `action.type` can be `keep`, `damage`, `replace` or `consume`. `keep` restores the original unit with its data. `damage` subtracts a positive integer number of durability points from a damageable tool, defaulting to one. Set `action.damage` to change the amount. The final craft still produces its result when the tool breaks. Items that cannot take damage are retained. `consume` suppresses the usual remainder.
- `replace` requires `action.item` in the target's output stack format. Supply a registered item and a valid stack size. Air and unknown IDs can prevent the entire pack from loading on 26.3 and 26.4. Check the server log after a reload. To consume an ingredient without a remainder, use `consume`.

Previewing a recipe leaves the grid intact. Shift-click requires space for the complete result. When the grid is unchanged after a craft, that Shift-click stops after one result. Redstone applies the same rules once per successful craft.

## Singularity fields

| Family | Color format and defaults | `ingredient` | Count and timing |
| --- | --- | --- | --- |
| Forge / Fabric 1.20.1 | Required hex RGB strings such as `"e1e1e1"`, without `#` | Optional item/tag object. Missing ingredient gives no generated recipe. | `count` is positive, default `1000`. `timeCost` is positive, default the configured singularity time (initially `240`). |
| NeoForge 1.21.1 | RGB integers such as `14803425`, default `3876692` (`0x3B2754`); legacy hex strings normalized | Required `Ingredient.CODEC` value. Include it even with `recipeEnabled: false`. | Positive `count` / `timeCost`, default `1000` / configured time (initially `240`). |
| NeoForge 1.21.11 / 26.1.2 / 26.3 / 26.4 | RGB integers, same default | Optional native ingredient value, normally an item or `#tag` string | `count` defaults to `1000`; `-1` also resolves to `1000`, `0` and values below `-1` are rejected. `timeCost` must be positive and the JSON codec defaults to `240`. |
| Fabric 26.3 | Required hex RGB strings as in Fabric 1.20.1 | Optional modern ingredient; the parser also accepts legacy item/tag objects and normalizes alternatives | Positive `count` and `timeCost`, default `1000` and the configured time (initially `240`). |
| Fabric 26.4 | Required hex RGB strings as in Fabric 1.20.1 | Optional modern ingredient; the parser also accepts legacy item/tag objects and normalizes alternatives | Positive `count` and `timeCost`, default `1000` and the configured time (initially `240`). |

`displayName` can be a literal or a translation key. The 1.20.1, NeoForge 1.21.1 and modern Fabric models fall back to the ID for missing or blank values. Modern NeoForge's codec defaults to an empty string, so provide a display name for a named result. Set `enabled` and `recipeEnabled` explicitly when changing availability. Both default to `true`. The former disables normal availability of the definition and its auto recipe; the latter preserves the definition and suppresses its auto recipe. Check consumers that enumerate the snapshot separately, especially the catalyst and Eternal Singularity matchers, which inspect ingredient eligibility. Use `conditions` on Forge 1.20.1 and on the two Fabric singularity parsers. Forge evaluates Forge conditions and Fabric evaluates its `ResourceConditions`. NeoForge uses `neoforge:conditions` through `WithConditions`. A failed condition skips the definition. [Parsers and models](targets.md) · [Modern validation and merge](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/core/singularity/SingularityReloadListener.java#L357)

The 1.20.1, NeoForge 1.21.1 and modern Fabric parsers accept deprecated `timeRequired` and `recipeDisabled` only when the corresponding canonical field is absent. The JSON alias `recipeDisabled` copies the boolean verbatim into `recipeEnabled` for historical packs. In code, `setRecipeDisabled(true)` in those versions inverts its argument. For new JSON always use `timeCost` and `recipeEnabled`; modern NeoForge does not normalize those old aliases. [Forge aliases](../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/util/SingularityUtils.java#L44) · [NeoForge 1.21.1 aliases](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/core/singularity/SingularityReloadListener.java#L232) · [Fabric 26.3 aliases](../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/util/SingularityUtils.java#L43)

## Reload and precedence

An eligible singularity `example:chorus_fruit` generates the compressor ID `example:chorus_fruit_singularity`. On 1.20.1, NeoForge 1.21.1 and modern Fabric, the finalizer can install a generated entry over an existing recipe with that ID. `recipeEnabled: false` prevents generation. On modern Fabric the finalizer also removes each previously generated ID before inserting replacements. Give standalone datapack recipes distinct IDs to keep them independent of this cleanup. On NeoForge 1.21.11 and all three 26.x NeoForge targets, the handler keeps an existing recipe with the generated ID when eligible, but removes that ID if the singularity snapshot lists a removal from a flag or script operation. Use a distinct ID for a replacement intended to survive disabling the derived recipe. Built-in explicit compressor recipes must be inspected independently when removing definitions from packs. [Forge finalizer](../../../targets/forge-1.20.1/src/main/java/committee/nova/mods/avaritia/init/handler/SingularityScriptTransactionFinalizer.java#L46) · [NeoForge 1.21.1 finalizer](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/handler/SingularityScriptTransactionFinalizer.java#L55) · [Fabric 26.3 finalizer](../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/init/handler/SingularityScriptTransactionFinalizer.java#L66) · [Modern NeoForge handler](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/init/handler/InternalRecipeHandler.java#L20)

1. Use a fresh isolated world without unrelated scripts. If adding the pack to an existing test world, list available packs and enable the new one with `/datapack enable "file/<pack-folder>"`; confirm with `/datapack list enabled`. Then run `/reload` and wait for completion. Inspect the server log for parse failures, conditions and singularity/recipe regeneration. An enabled pack can still contain rejected files.
2. Test `example:shaped_brick` on the Sculk table with clay ball and charcoal side by side. Test `example:shapeless_cookie` on the Nether table with wheat and cocoa beans in separate slots. Verify the brick and two cookies are actually taken from the output slots.
3. Test `example:compress_rabbit_hide` with four rabbit hides and `example:chorus_fruit_singularity` with eight chorus fruits in a base-tier compressor for 40 ticks each. Verify the leather and a singularity carrying the expected ID. Leave ProjectE out of the initial check or account for the [count boost](gameplay.md#settings-used-by-custom-packs).
4. Set the example definition's `recipeEnabled` to `false`, reload, and verify the singularity persists and compression stops. When editing an ordinary recipe, check that the changed ingredients or count reach the server. On 26.3 and 26.4 the mod uses the recipe registry and finalization path. If a live resource reload keeps the old ordinary recipe, cold-reopen the isolated world with the edited pack and record which action exposed the change. [NeoForge 26.3 and 26.4 finalization](../../../shared/neoforge/src/main/java-pipeline/committee/nova/mods/avaritia/mixin/RecipeManagerMixin.java#L58) · [Fabric 26.3 finalization](../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/init/mixins/SingularityServerResourcesMixin.java#L19)
5. When conflicts involve scripts, follow the [singularity transaction rules](scripts.md#precedence-and-reload) and repeat `/reload`. As a final check, compare the actual server recipe and item identity. A cached JEI/EMI view can lag the server.
