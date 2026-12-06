---
name: re-avaritia-datapack
description: Customize Re:Avaritia Java Edition on the seven Stonecutter targets from Minecraft 1.20.1 through 26.3. Use for datapack recipes, singularity definitions, the Neutron Compressor, tiered tables, and supported KubeJS, CraftTweaker or Java integrations.
---

# Customize Re:Avaritia

1. Identify the Minecraft version, loader, Re:Avaritia build and optional script engine. Find the exact row in the [target and source matrix](references/targets.md). For a build from another branch or release, check its own source sets and packaged resources before applying these rules.
2. Start with the [data formats and examples](references/datapack.md). Copy the example pack for the target, then use the user's namespace for additions. Use the original namespace and path for an intentional override. Treat the singularity definition and its compressor recipe as separate IDs.
3. Use a [supported script or Java entry point](references/scripts.md) when the target actually ships it. Keep ordinary recipe edits and singularity transaction operations separate. Consult the [gameplay and configuration reference](references/gameplay.md) for rules outside those extension points.
4. In an isolated world, install the pack under `datapacks/`, run `/datapack list enabled`, then `/reload`. Check the server log and test the recipe on the correct machine. For singularities, verify the ID, resulting stack and derived recipe independently. Repeat `/reload` when testing override order or script removal.
5. Return the files with exact placement paths and the tested Minecraft, loader, mod and script-engine versions. Report syntax checks, successful loading and actual crafting separately. Use `python3 skills/re-avaritia-datapack/verify_examples.py` from the repository root to check this skill's links and JSON examples.
