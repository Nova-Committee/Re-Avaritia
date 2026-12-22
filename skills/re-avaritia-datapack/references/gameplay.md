# Gameplay and server configuration

Start the exact game and loader once to generate the server's configuration. Stop the server, edit the generated file in place, and restart. In single-player use the instance's `config/` directory and restart the game. Keep the existing sections and key spelling. Use `/reload` for [datapack changes](datapack.md#reload-and-precedence).

| Target | Config file | Sword blacklist location |
| --- | --- | --- |
| [Forge 1.20.1](targets.md#forge-1201) | `config/avaritia-common.toml` | `sword_attack_entity_blacklist` in `[tools]` |
| [Fabric 1.20.1](targets.md#fabric-1201), [Fabric 26.3](targets.md#fabric-263) and [Fabric 26.4](targets.md#fabric-264) | `config/avaritia-common.json` | `sword_attack_entity_blacklist` in the `tools` object |
| [NeoForge 1.21.1](targets.md#neoforge-1211) | `config/avaritia-common.toml` | `sword_attack_entity_blacklist` in `[tools]` |
| [NeoForge 1.21.11](targets.md#neoforge-12111) and [NeoForge 26.1.2](targets.md#neoforge-2612) | `config/avaritia-common.toml` | `sword_attack_entity_blacklist` in `[tools]` |
| [NeoForge 26.3](targets.md#neoforge-263) and [NeoForge 26.4](targets.md#neoforge-264) | `config/avaritia-local.toml` | `sword_attack_entity_blacklist` in `[tools]` |

The categorized configuration uses the same setting names on all loaders. At first startup, existing values move to the new sections and take effect immediately. If both forms are present, values under the new paths take precedence. The first original file is copied to a sibling ending in `.pre-categories.bak`.

For Fabric, merge the fields into the corresponding objects.

```json
{
  "tools": {
    "sword_attack_entity_blacklist": ["minecraft:zombie", "minecraft:chest_minecart"],
    "sword_attack_range": 32,
    "axe_chain_count": 64
  },
  "black_hole": {
    "endest_pearl_absorption_limit": 256,
    "endest_pearl_entity_radius": 8,
    "endest_pearl_block_radius": 8,
    "endest_pearl_suction_speed": 160
  }
}
```

For Forge and NeoForge, use TOML sections.

```toml
[tools]
sword_attack_entity_blacklist = ["minecraft:zombie", "minecraft:chest_minecart"]
sword_attack_range = 32
axe_chain_count = 64

[black_hole]
endest_pearl_absorption_limit = 256
endest_pearl_entity_radius = 8
endest_pearl_block_radius = 8
endest_pearl_suction_speed = 160
```

The two black hole radii are measured in blocks. Set `endest_pearl_block_radius` to `0` to disable block suction. The speed is a percentage from 25 to 300.

## Settings used by custom packs

- `singularity_time_required` is in `machines_storage`. Forge 1.20.1, all three Fabric targets and NeoForge 1.21.1 use this value when the definition omits `timeCost` and its legacy alias. The JSON codec for NeoForge 1.21.11 and all three 26.x NeoForge targets defaults to 240 ticks. Set a positive `timeCost` in a datapack definition to specify a custom time. [Definition fields](datapack.md#singularity-fields)
- The `emc` setting `enable_projecte_singularity_count_boost` raises the generated singularity input count to at least `10000` with ProjectE loaded. NeoForge 1.21.11 and all three 26.x NeoForge targets also check for the `equivox` mod ID. A standalone compressor recipe has its own `inputCount`. [Fabric count resolver](../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/core/singularity/Singularity.java#L187) · [Modern NeoForge count resolver](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/core/singularity/Singularity.java#L225) · [Config sources](targets.md)
- The `tools` defaults are `sword_attack_range = 32`, `sword_range_damage = 10000`, `axe_chain_count = 64`, `pickaxe_break_range = 8`, and `shovel_break_range = 8`. Mode switching, mining geometry, target checks and drop handling are implemented in Java. [Target sources](targets.md)

## Infinity Sword and Shield

The sword blacklist defaults to `[]`. Both right-click variants apply it to entity type IDs. The sword separately excludes `lootr:lootr_minecart` and `lootr:chest_minecart` in Java. Direct attacks and the Infinity Totem use independent paths. NeoForge 1.21.11 and all three 26.x NeoForge targets pass the endless-damage toggle to their area-attack helper. Forge/Fabric 1.20.1, NeoForge 1.21.1 and modern Fabric pass the configured range damage through their own helper. Direct sword damage and third-party entity damage handling should be checked against the exact target and mod combination. [Target sword sources](targets.md) · [Modern NeoForge area attack call](../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/common/item/tools/infinity/InfinitySwordItem.java#L105) · [Fabric 26.3 area attack call](../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/common/item/tools/infinity/InfinitySwordItem.java#L101)

Sneak and use the shield to cycle Normal, Defending, Ultimate Defense and Floating. Normal is active blocking. Defending covers blocked-hit reflection and held projectile deflection. Ultimate Defense covers passive protection while held, subject to damage-source exceptions. Floating behavior includes slower descent, sneak hover and buoyancy where the particular mode and situation permit. The recipe changes how the item is obtained. The shield and player handlers implement input, damage and movement. To customize a mode, start with the exact target's **shield** link. [Target shield sources](targets.md)

## Compressor automation and the Infinity Ring

A compressor recipe supplies the ingredient, output, input count and time. The compressor applies its tier multipliers, manages progress and decides which slots a side can access. Set sides in the machine controls relative to its facing. Input permits material insertion, Output permits product extraction, Mixed permits both, and Off closes access. Check the **compressor tile** link for the target's active transfer and external automation paths. Forge 1.20.1's external item handler prevents extraction from the input slot. [1.20.1 side configuration](../../../shared/compat/src/main/java-legacy-api/committee/nova/mods/avaritia/core/io/SideConfiguration.java#L20) · [Forge compressor handler](../../../targets/forge-1.20.1/src/main/java/committee/nova/mods/avaritia/common/tile/NeutronCompressorTile.java#L216) · [Modern NeoForge side configuration](../../../shared/neoforge/src/main/java/committee/nova/mods/avaritia/core/io/SideConfiguration.java#L17)

A datapack can change an Infinity Ring recipe and supply data-driven dimension assets where the version supports them. The mod's travel, ownership, access checks, personal dimension lifecycle and saved state are handled in Java. Inspect the **Infinity Ring** link for the target before writing an addon that changes those behaviors. [Target dimension implementations](targets.md)
