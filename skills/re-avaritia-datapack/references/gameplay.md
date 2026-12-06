# Gameplay and server configuration

Start the exact game and loader once to generate the server's configuration. Stop the server, edit the generated file in place, and restart. In single-player use the instance's `config/` directory and restart the game. Keep the existing sections and key spelling. Use `/reload` for [datapack changes](datapack.md#reload-and-precedence).

| Target | Config file | Sword blacklist location |
| --- | --- | --- |
| [Forge 1.20.1](targets.md#forge-1201) | `config/avaritia-common.toml` | `sword_attack_entity_blacklist` in `[tools.config.avaritia]` |
| [Fabric 1.20.1](targets.md#fabric-1201) and [Fabric 26.3](targets.md#fabric-263) | `config/avaritia-common.json` | Top-level `tools/config.avaritia.sword_attack_entity_blacklist` |
| [NeoForge 1.21.1](targets.md#neoforge-1211) | `config/avaritia-common.toml` | `sword_attack_entity_blacklist` in `[tools]` |
| [NeoForge 1.21.11](targets.md#neoforge-12111) and [NeoForge 26.1.2](targets.md#neoforge-2612) | `config/avaritia-common.toml` | `sword_attack_entity_blacklist` in `[tools]` |
| [NeoForge 26.3](targets.md#neoforge-263) | `config/avaritia-local.toml` | `sword_attack_entity_blacklist` in `[tools]` |

Forge 1.20.1 uses nested TOML sections for the dotted keys. The axe count lives directly under `[tools]`.

```toml
[tools]
"Axe Chain Count" = 64

[tools.config.avaritia]
sword_attack_entity_blacklist = ["minecraft:zombie", "minecraft:chest_minecart"]
sword_attack_range = 32
```

Both Fabric targets use literal top-level keys. Merge these entries into the existing JSON object.

```json
{
  "tools/config.avaritia.sword_attack_entity_blacklist": ["minecraft:zombie", "minecraft:chest_minecart"],
  "tools/config.avaritia.sword_attack_range": 32,
  "tools/Axe Chain Count": 64
}
```

NeoForge 1.21.1 uses the following mix of short keys and quoted names.

```toml
[tools]
sword_attack_entity_blacklist = ["minecraft:zombie", "minecraft:chest_minecart"]
"Sword Attack Range" = 32
"Axe Chain Count" = 64
```

On NeoForge 1.21.11, 26.1.2 and 26.3 use the short names.

```toml
[tools]
sword_attack_entity_blacklist = ["minecraft:zombie", "minecraft:chest_minecart"]
sword_attack_range = 32
axe_chain_count = 64
```

## Settings used by custom packs

- The Forge 1.20.1 and Fabric configs expose `singularity_time_required` using the same prefix as their sword-range key. On NeoForge 1.21.1 use `"Singularity Time Required"` under `[tools]`. The singularity loader on these targets uses the configured value when both `timeCost` and its legacy alias are absent. On NeoForge 1.21.11 and both 26.x NeoForge targets the JSON codec defaults to 240 ticks. Set a positive `timeCost` in the JSON when specifying a custom time on any target. [Definition fields](datapack.md#singularity-fields)
- With `enable_projecte_singularity_count_boost` enabled, a loaded ProjectE raises the generated singularity input count to at least `10000`. NeoForge 1.21.11 and both 26.x NeoForge targets also check for the `equivox` mod ID. The option is under `[emc.config.avaritia]` on Forge 1.20.1 and NeoForge 1.21.1, under `[emc]` on the later NeoForge targets, and is the top-level `emc/config.avaritia.enable_projecte_singularity_count_boost` key on Fabric. This affects generated singularity recipes. A standalone compressor recipe has its own `inputCount`. [Fabric count resolver](../../../targets/fabric-26.3/src/main/java/committee/nova/mods/avaritia/core/singularity/Singularity.java#L187) · [Modern NeoForge count resolver](../../../shared/neoforge-modern/src/main/java/committee/nova/mods/avaritia/core/singularity/Singularity.java#L225) · [Config sources](targets.md)
- The declared defaults are 32 for sword area range, 10000 for configured range damage, 64 for axe chain count, and 8 for each of pickaxe and shovel area range. Look up the exact key in the target `ModConfig` before changing it. For instance, NeoForge 1.21.1 has `"Sword Range Damage"`, `"PickAxe Break Range"` and `"Shovel Break Range"` in `[tools]`, while NeoForge 1.21.11 uses `sword_range_damage`, `pickaxe_break_range` and `shovel_break_range` in that section. Mode switching, mining geometry, target checks and drop handling are Java behavior. [NeoForge 1.21.1 config](../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/config/ModConfig.java#L83) · [NeoForge 1.21.11 config](../../../targets/neoforge-1.21.11/src/main/java/committee/nova/mods/avaritia/init/config/ModConfig.java#L71)

## Infinity Sword and Shield

The sword blacklist defaults to `[]`. Both right-click variants apply it to entity type IDs. The sword separately excludes `lootr:lootr_minecart` and `lootr:chest_minecart` in Java. Direct attacks and the Infinity Totem use independent paths. NeoForge 1.21.11 and both 26.x NeoForge targets pass the endless-damage toggle to their area-attack helper. Forge/Fabric 1.20.1, NeoForge 1.21.1 and Fabric 26.3 pass the configured range damage through their own helper. Direct sword damage and third-party entity damage handling should be checked against the exact target and mod combination. [Target sword sources](targets.md) · [Modern NeoForge area attack call](../../../targets/neoforge-26.3/src/main/java/committee/nova/mods/avaritia/common/item/tools/infinity/InfinitySwordItem.java#L101) · [Fabric 26.3 area attack call](../../../targets/fabric-26.3/src/main/java/committee/nova/mods/avaritia/common/item/tools/infinity/InfinitySwordItem.java#L101)

Sneak and use the shield to cycle Normal, Defending, Ultimate Defense and Floating. Normal is active blocking. Defending covers blocked-hit reflection and held projectile deflection. Ultimate Defense covers passive protection while held, subject to damage-source exceptions. Floating behavior includes slower descent, sneak hover and buoyancy where the particular mode and situation permit. The recipe changes how the item is obtained. The shield and player handlers implement input, damage and movement. To customize a mode, start with the exact target's **shield** link. [Target shield sources](targets.md)

## Compressor automation and the Infinity Ring

A compressor recipe supplies the ingredient, output, input count and time. The compressor applies its tier multipliers, manages progress and decides which slots a side can access. Set sides in the machine controls relative to its facing. Input permits material insertion, Output permits product extraction, Mixed permits both, and Off closes access. Check the **compressor tile** link for the target's active transfer and external automation paths. Forge 1.20.1's external item handler prevents extraction from the input slot. [1.20.1 side configuration](../../../shared/1.20.1/src/main/java/committee/nova/mods/avaritia/core/io/SideConfiguration.java#L20) · [Forge compressor handler](../../../targets/forge-1.20.1/src/main/java/committee/nova/mods/avaritia/common/tile/NeutronCompressorTile.java#L216) · [Modern NeoForge side configuration](../../../shared/neoforge-modern/src/main/java/committee/nova/mods/avaritia/core/io/SideConfiguration.java#L17)

A datapack can change an Infinity Ring recipe and supply data-driven dimension assets where the version supports them. The mod's travel, ownership, access checks, personal dimension lifecycle and saved state are handled in Java. Inspect the **Infinity Ring** link for the target before writing an addon that changes those behaviors. [Target dimension implementations](targets.md)
