# Build and test Re:Avaritia

[简体中文](building_CN.md) · [Project home](../README.md)

Run `./gradlew build` from the repository root to build and test all eight targets. The root Wrapper uses Gradle 9.8.2 on Java 25. Each Stonecutter node keeps its original Forge, NeoForge or Fabric build plugin and Java toolchain.

| Game and loader | Target | Java toolchain | Main JAR task | Data entry |
| --- | --- | --- | --- | --- |
| Forge 1.20.1 | [`forge-1.20.1`](../targets/forge-1.20.1/) | 17 | `jar` | `runData` |
| Fabric 1.20.1 | [`fabric-1.20.1`](../targets/fabric-1.20.1/) | 17 | `remapJar` | [Retained resource exporter](#fabric-data-export) |
| NeoForge 1.21.1 | [`neoforge-1.21.1`](../targets/neoforge-1.21.1/) | 21 | `jar` | `runData` |
| NeoForge 1.21.11 | [`neoforge-1.21.11`](../targets/neoforge-1.21.11/) | 21 | `jar` | `runClientData`, `runServerData` |
| NeoForge 26.1.2 | [`neoforge-26.1.2`](../targets/neoforge-26.1.2/) | 25 | `jar` | `runClientData`, `runServerData` |
| Fabric 26.3 | [`fabric-26.3`](../targets/fabric-26.3/) | 25 | `jar` | [Retained resource exporter](#fabric-data-export) |
| Fabric 26.4 | [`fabric-26.4`](../targets/fabric-26.4/) | 25 | `jar` | [Retained resource exporter](#fabric-data-export) |
| NeoForge 26.4 | [`neoforge-26.4`](../targets/neoforge-26.4/) | 25 | `jar` | `runClientData`, `runServerData` |

The NeoForge 26.4 target uses Minecraft 26.4, NeoForge `26.4.0.34-beta` and JDK 25. Back up 26.3 worlds and test saving and reopening a copy before upgrading. Check the [version catalog](../targets/neoforge-26.4/gradle/libs.versions.toml) for JEI, Jade and Curios. KubeJS, Rhino and Equivox use older compile-only dependencies. Their 26.4 runtime compatibility remains unverified.

## Common commands

Set `JAVA_HOME` to a JDK 25 installation. Gradle discovers JDKs 17 and 21 or reads their paths from the variables below. Legacy Forge ModDevGradle also uses JDK 21 for NeoForm Runtime. The root `build` runs Fabric 1.20.1 in a separate Gradle build scope because Loom 1.10.5 cannot remap with Loom 1.18 loaded as a sibling.

```bash
export AVARITIA_JAVA17_HOME=/path/to/jdk-17
export AVARITIA_JAVA21_HOME=/path/to/jdk-21
export JAVA_HOME=/path/to/jdk-25
./gradlew build
./gradlew -Ptarget=neoforge-1.21.11 :neoforge-1.21.11:test
./gradlew -Ptarget=fabric-1.20.1 :fabric-1.20.1:build --offline
./gradlew -Ptarget=fabric-26.4 :fabric-26.4:runClient
./gradlew -Ptarget=forge-1.20.1 :forge-1.20.1:runServer
./gradlew -Ptarget=neoforge-26.4 :neoforge-26.4:build :neoforge-26.4:runGameTestServer
```

Each target writes `Re-Avaritia-<loader>-<game>-<mod-version>.jar` to `targets/<target>/build/libs/`. The root `gradle.properties` supplies `mod_version` for all targets. Supplementary artifacts use the same name with `-sources`, `-javadoc` or `-api` before `.jar` where provided. Fabric 26.3 and 26.4 use unobfuscated Minecraft and build their main JARs with `jar`. Fabric 1.20.1 uses `remapJar`.

The [build workflow](../.github/workflows/build.yml) reads the same [target list](../gradle/targets.tsv) as the root settings. Each job builds one target and archives its JARs and JUnit XML. Push builds run for `pilot/stonecutter`, `main` and release tags with names beginning with `v` followed by a digit. Pull requests and manual dispatch can also run the build. Run `./scripts/build-targets.sh --matrix` to print the CI matrix or `./scripts/build-targets.sh forge-1.20.1` to build that target.

A pushed tag such as `v1.4.5` must match `mod_version`. After all eight builds pass, one GitHub Release receives the eight main JARs and `SHA256SUMS.txt`. CurseForge and Modrinth each receive eight separate uploads, one per Minecraft version and loader combination. Their jobs use the repository's `CURSEFORGE_TOKEN` and `MODRINTH_TOKEN` respectively. A missing credential or version catalog entry fails the affected platform job. The GitHub Release and the other platform jobs can still complete. After correcting the cause, use **Re-run failed jobs** in Actions to retry the affected uploads.

## Source ownership

Stonecutter 0.9.5 preprocesses [common Java sources](../shared/common/src/main/java/) for every target using the Minecraft version in column two of the [target list](../gradle/targets.tsv). Keep `stonecutter active null`. Put small version differences here when all targets use the class. [`TierCraftInputSlot`](../shared/common/src/main/java/committee/nova/mods/avaritia/common/menu/TierCraftInputSlot.java) uses `//? if 26.4 {` for the extra slot section. [`IVertexConsumer`](../shared/common/src/main/java/committee/nova/mods/avaritia/api/client/model/IVertexConsumer.java) switches `VertexFormat` only on 26.3 and `BakedQuad` from 26.1.2 onward. The target name sets one of `fabric`, `neoforge` and `forge` to true. [`VectorUtils`](../shared/common/src/main/java/committee/nova/mods/avaritia/api/client/util/VectorUtils.java) uses `//? if neoforge {` because the two 26.4 loaders expose `Vector3` in different packages.

Run `./gradlew -Ptarget=fabric-26.4 :fabric-26.4:stonecutterGenerate` to inspect `targets/fabric-26.4/build/generated/stonecutter/main/java/`. Compilation and source JARs use the generated Java, which can retain disabled branches in comments. Edit only the original in `shared/common/src/main/java`. The generated directory is the only common main Java input to the compiler and to source archives. Keep target-local implementations free of directives and remove same-path copies.

- `targets/<target>/src/main` holds loader- and version-specific code, resources, metadata and templates. `src/generated/resources` holds checked-in generator output or retained resources used by that target. `src/test` holds unit tests. Some targets also provide `src/gameTest`.
- All eight targets compile the [global Java sources](../shared/common/src/main/java/). Column five of the [target list](../gradle/targets.tsv) selects the other shared groups. The [shared source script](../gradle/shared-sources.gradle) registers separate roots for production code, resources, unit tests and game tests. Reimport the selected Gradle project in your IDE and leave the parent `shared` directory unmarked.
- The [compatibility roots](../shared/compat/src/) are selected individually. `modern` supplies item components and advancement tests to all targets except 1.20.1. `toml-config` serves Forge and NeoForge. `legacy-chest` supplies legacy rendering and resources to both 1.20.1 targets and NeoForge 1.21.1. `ae2` adds production code and game tests only for Forge 1.20.1 and NeoForge 1.21.1. On Fabric 26.x, `-ParmorTests` adds common game tests to `armorTest`.
- Fabric 26.3, Fabric 26.4 and NeoForge 26.4 share [26.3-26.4](../shared/26.3-26.4/src/main/java/). Both 26.4 targets also use [26.4](../shared/26.4/src/main/java/). Keep Fabric 26.3-specific implementations in [that target](../targets/fabric-26.3/src/main/java/). Earlier NeoForge targets select the `java-pre264` roots under [neoforge](../shared/neoforge/src/main/java-pre264/) and [neoforge-modern](../shared/neoforge-modern/src/main/java-pre264/) for older menu, sound and data APIs as specified in the target list. Across shared groups, keep one copy of each byte-identical file with the same source set and relative path.
- [Shared resources](../shared/common/src/main/resources/) hold identical textures and their animation metadata for the main and embedded resource packs. The built-in pack keeps its runtime paths. Target-specific `pack.mcmeta`, atlases, models and differing resources live with each target. [Shared source checks](../gradle/shared-sources.gradle) reject copies that would shadow a shared file.
- Forge and Fabric 1.20.1 compile the shared [`ResourceLocation` utility](../shared/1.20.1/src/main/java/committee/nova/mods/avaritia/api/util/ResourceUtil.java). The three Fabric targets use the standard `java` roots for [Fabric code and tests](../shared/fabric/src/). Only Fabric 26.3 and 26.4 also use `main/java-26.3-26.4` and `test/java-26.3-26.4`. They share the [`Identifier` utility](../shared/fabric/src/main/java-26.3-26.4/committee/nova/mods/avaritia/api/util/ResourceUtil.java).

## Data generation

Forge 1.20.1 and NeoForge 1.21.1 use `runData`. Use `runClientData` on NeoForge 1.21.11, 26.1.2 and 26.4 to generate the full pack in the chosen target's `src/generated/resources/`. Review the changes before committing generated files. On NeoForge 26.4, `runServerData` generates just `data/` in that target's `build/server-data/` so the server run cannot prune client assets.

```bash
./gradlew -Ptarget=forge-1.20.1 :forge-1.20.1:runData
./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:runData
./gradlew -Ptarget=neoforge-1.21.11 :neoforge-1.21.11:runClientData
```

### Fabric data export

The three Fabric targets keep their source data under `src/main/resources/` and `src/generated/resources/`. [`ModDataGen` (1.20.1)](../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/init/data/ModDataGen.java) and [`ModDataGen` (26.3 and 26.4)](../shared/fabric/src/main/java-26.3-26.4/committee/nova/mods/avaritia/init/data/ModDataGen.java) export `assets`, `data`, and any `pack.mcmeta` from the target and shared resource roots. To use either entry point, run its `main` on the target's Gradle `main` runtime classpath with two arguments: the absolute target directory and a separate output directory. For example, save this Gradle init script outside the source directories as `export-fabric.gradle`.

```groovy
gradle.projectsEvaluated {
    def target = gradle.rootProject.project(":" + gradle.startParameter.projectProperties.target)
    target.tasks.register('exportRetainedResources', JavaExec) {
        dependsOn target.tasks.named('classes')
        classpath = target.sourceSets.main.runtimeClasspath
        javaLauncher = target.javaToolchains.launcherFor(target.java.toolchain)
        mainClass.set('committee.nova.mods.avaritia.init.data.ModDataGen')
        args target.projectDir.absolutePath,
                target.layout.buildDirectory.dir('retained-resources').get().asFile.absolutePath
    }
}
```

```bash
./gradlew -Ptarget=fabric-1.20.1 :fabric-1.20.1:exportRetainedResources -I /path/to/export-fabric.gradle
./gradlew -Ptarget=fabric-26.3 :fabric-26.3:exportRetainedResources -I /path/to/export-fabric.gradle
./gradlew -Ptarget=fabric-26.4 :fabric-26.4:exportRetainedResources -I /path/to/export-fabric.gradle
```

## Forge addon dependencies

For a Forge 1.20.1 addon built with ForgeGradle, set `avaritia_version` to the Maven coordinate version, for example `1.20.1-1.4.5-release`.

```groovy
repositories { maven { url 'https://maven.nova-committee.cn/releases' } }
dependencies { implementation fg.deobf("committee.nova.mods:avaritia-forge:${avaritia_version}") }
```

For a local build, run `./gradlew -Ptarget=forge-1.20.1 :forge-1.20.1:publishToMavenLocal` and add `mavenLocal()` to the addon's repositories.

## Maintenance branches

These are the revisions originally imported into the combined tree. They contain the standalone targets' original CI and release workflows under `.github/`.

- [Forge 1.20.1](https://github.com/Nova-Committee/Re-Avaritia/tree/a235038d46493225d2a80fc72ef115cff8e0fbbb/.github)
- [Fabric 1.20.1](https://github.com/Nova-Committee/Re-Avaritia/tree/4926d67b23e8e31fe2ecc68205640bfffd6236e5/.github)
- [NeoForge 1.21.1](https://github.com/Nova-Committee/Re-Avaritia/tree/5543b95c138b2cd692f90764122a50652a5d3e8c/.github)
- [NeoForge 1.21.11](https://github.com/Nova-Committee/Re-Avaritia/tree/dbd9e5b60524e97dacfc6160ad87ea7f8cf3dccf/.github)
- [NeoForge 26.1.2](https://github.com/Nova-Committee/Re-Avaritia/tree/86c930fc47a386159afcb870830f4634927a6f04/.github)
- [Fabric 26.3](https://github.com/Nova-Committee/Re-Avaritia/tree/a44c1aae9558aa6b8b24c7a869b42c9716607711/.github)
- [NeoForge 26.3](https://github.com/Nova-Committee/Re-Avaritia/tree/71763cb63e3e1558d0e3bf3b1f122bcf704af96c/.github)
