# Build and test Re:Avaritia

[简体中文](building_CN.md) · [Project home](../README.md)

Run `./gradlew build` from the repository root to build and test all nine targets. The root Wrapper uses Gradle 9.8.2 on Java 25. Each Stonecutter node keeps its original Forge, NeoForge or Fabric build plugin and Java toolchain.

| Game and loader | Target | Java toolchain | Main JAR task | Data entry |
| --- | --- | --- | --- | --- |
| Forge 1.20.1 | [`forge-1.20.1`](../targets/forge-1.20.1/) | 17 | `jar` | `runData` |
| Fabric 1.20.1 | [`fabric-1.20.1`](../targets/fabric-1.20.1/) | 17 | `remapJar` | [Retained resource exporter](#fabric-data-export) |
| NeoForge 1.21.1 | [`neoforge-1.21.1`](../targets/neoforge-1.21.1/) | 21 | `jar` | `runData` |
| NeoForge 1.21.11 | [`neoforge-1.21.11`](../targets/neoforge-1.21.11/) | 21 | `jar` | `runClientData`, `runServerData` |
| NeoForge 26.1.2 | [`neoforge-26.1.2`](../targets/neoforge-26.1.2/) | 25 | `jar` | `runClientData`, `runServerData` |
| Fabric 26.3 | [`fabric-26.3`](../targets/fabric-26.3/) | 25 | `jar` | [Retained resource exporter](#fabric-data-export) |
| Fabric 26.4 | [`fabric-26.4`](../targets/fabric-26.4/) | 25 | `jar` | [Retained resource exporter](#fabric-data-export) |
| NeoForge 26.3 | [`neoforge-26.3`](../targets/neoforge-26.3/) | 25 | `jar` | `runClientData`, `runServerData` |
| NeoForge 26.4 | [`neoforge-26.4`](../targets/neoforge-26.4/) | 25 | `jar` | `runClientData`, `runServerData` |

The NeoForge 26.4 target uses Minecraft 26.4, NeoForge `26.4.0.34-beta` and JDK 25. Back up 26.3 worlds and test saving and reopening a copy before upgrading. Check the [version catalog](../targets/neoforge-26.4/gradle/libs.versions.toml) for JEI, Jade and Curios. KubeJS, Rhino and Equivox use older compile-only dependencies. Their 26.4 runtime compatibility remains unverified.

NeoForge 26.3 uses `26.3.0.45-beta` and JDK 25. See its [catalog](../targets/neoforge-26.3/gradle/libs.versions.toml) for JEI and Jade. Keep Curios `17.0.0-beta.2+26.3` on the compile classpath only. It references `ModConfig.Type.COMMON`, which this loader no longer provides. KubeJS, Rhino and Equivox are also compile-only and remain unverified at runtime.

Use the JAR for your exact game and loader. Filtered Tesseract clicks require `avaritia:c2s_tesseract_click` on both NeoForge versions. When replacing an older 26.3 build, update the server and all clients together even if the mod version matches. Save identifiers are unchanged.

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
./gradlew -Ptarget=neoforge-26.3 :neoforge-26.3:build :neoforge-26.3:runGameTestServer
./gradlew -Ptarget=neoforge-26.4 :neoforge-26.4:build :neoforge-26.4:runGameTestServer
```

Each target writes `Re-Avaritia-<loader>-<game>-<mod-version>.jar` to `targets/<target>/build/libs/`. The root `gradle.properties` supplies `mod_version` for all targets. Supplementary artifacts use the same name with `-sources`, `-javadoc` or `-api` before `.jar` where provided. Fabric 26.3 and 26.4 use unobfuscated Minecraft and build their main JARs with `jar`. Fabric 1.20.1 uses `remapJar`.

The [build workflow](../.github/workflows/build.yml) reads the same [target list](../gradle/targets.tsv) as the root settings. Each job builds one target and archives its JARs and JUnit XML. Push builds run for `pilot/stonecutter`, `main` and release tags with names beginning with `v` followed by a digit. Pull requests and manual dispatch can also run the build. Run `./scripts/build-targets.sh --matrix` to print the CI matrix or `./scripts/build-targets.sh forge-1.20.1` to build that target.

A pushed tag such as `v1.4.5` must match `mod_version`. After all nine builds pass, one GitHub Release receives the nine main JARs and `SHA256SUMS.txt`. CurseForge and Modrinth each receive nine separate uploads, one per Minecraft version and loader combination. Their jobs use the repository's `CURSEFORGE_TOKEN` and `MODRINTH_TOKEN` respectively. A missing credential or version catalog entry fails the affected platform job. The GitHub Release and the other platform jobs can still complete. After correcting the cause, use **Re-run failed jobs** in Actions to retry the affected uploads.

## Source ownership

Column two of the [target list](../gradle/targets.tsv) gives the game version. Column five lists the loader and API groups. The [source-set script](../gradle/shared-sources.gradle) checks both columns and applies the [Java selection rules](../gradle/shared-java.gradle). Keep `stonecutter active null`. Choose an editing location by the targets that use the class.

| Scope | Location and examples |
| --- | --- |
| All nine targets | [common](../shared/common/src/main/java/) holds plain Java and templates together. Keep one copy of identical code such as [IFilterItem](../shared/common/src/main/java/committee/nova/mods/avaritia/api/iface/IFilterItem.java). [BlackHoleDisplayAccess](../shared/common/src/main/java/committee/nova/mods/avaritia/init/mixins/BlackHoleDisplayAccess.java) switches only the two `@Invoker` names. |
| Multiple targets on one loader | The standard [fabric](../shared/fabric/src/) root covers three targets. `java-components` covers the two with item components. The standard [neoforge](../shared/neoforge/src/) root covers five targets. `java-transfer` serves the four with transactional transfers. `java-pipeline` covers 26.3 and 26.4. `java-transfer-classic` defaults to 1.21.11 and 26.1.2, with `only` rules for classes that still use the older APIs on 26.3. |
| A subset spanning loaders | [compat](../shared/compat/src/) separates implementations for item NBT, components, rendering, Forge APIs and older shared APIs. An `only` rule changes membership for named files within a root. Each name must be unique in that root. |
| One target | [targets](../targets/) keeps the local implementation, build script, metadata, resources and specific tests together. Keep directives out of directly compiled local code and tests. |

Stonecutter 0.9.5 processes all shared main Java. Use local conditions for small differences. [TierCraftInputSlot](../shared/common/src/main/java/committee/nova/mods/avaritia/common/menu/TierCraftInputSlot.java) selects the slot section argument with `//? if 26.4 {`. [VectorUtils](../shared/common/src/main/java/committee/nova/mods/avaritia/api/client/util/VectorUtils.java) selects an import with `//? if neoforge {`. Keep separate implementations for substantially different registration, persistence and rendering APIs. Remove same-path copies when moving a class.

Run `./gradlew -Ptarget=fabric-26.4 :fabric-26.4:validateSharedSources` to check the generated files. `stageSharedJava` syncs selected inputs into the target's `build/shared-input/main/java/`. `stonecutterPrepare` caches only transformed files. `stonecutterGenerate` combines them with unchanged files. The compiler, IDE and source archives consume shared Java from `build/generated/stonecutter/main/java/`. Disabled branches can remain in comments. Edit the originals, regenerate and refresh the Gradle project. Leave source root marking to Gradle. Use the generated file for the target when tracing line numbers.

Resources, unit tests and game tests have separate roots. [Common resources](../shared/common/src/main/resources/) preserve the runtime paths of embedded packs. Shared AE2 game tests run on Forge 1.20.1 and NeoForge 1.21.1. Fabric 26.x uses `-ParmorTests` to enable `armorTest`. Fabric 26.x retains EMI, KubeJS and CraftTweaker sources outside compilation. NeoForge 1.21.11 does the same for KubeJS and Equivox. NeoForge source assertions use `collectContractSources` to inspect target-local and generated files including retained integrations. It removes comments to keep inactive branches out of assertions.

## Mixin registration

Register hooks in the [ordered list](../gradle/mixins.gradle) by target and side. Keep Mixins under `committee.nova.mods.avaritia.init.mixins` and the plugin and game logic outside that package. Each target's `generateMixinConfig` writes one `avaritia.mixins.json` shared by development runs and the release JAR. `check` runs `verifyMixins` to compare main output, release contents, loader metadata and class names. Fabric uses a separate [test configuration](../shared/fabric/src/gameTest/resources/avaritia.gametest.mixins.json) only in `gameTest`.

Only the two 1.20.1 targets generate and declare a refmap. `verifyMixins` checks the packaged mappings against the `searge` namespace on Forge and `named:intermediary` on Fabric. NeoForge and Fabric 26.x use the same names in development and release and must omit the refmap. Keep the selection plugin on NeoForge.

For third-party hooks, check the side, installed mods and target signatures in the plugin. Gate related registrations on the same decision. Test upgrades with minimal dependencies, supported versions and an incompatible signature fixture. Trigger the target class, for example by creating an AE2 storage network.

## Data generation

Forge 1.20.1 and NeoForge 1.21.1 use `runData`. Use `runClientData` on NeoForge 1.21.11, 26.1.2, 26.3 and 26.4 to generate the full pack in the chosen target's `src/generated/resources/`. Review the changes before committing generated files. On NeoForge 26.3 and 26.4, `runServerData` generates just `data/` in that target's `build/server-data/` so the server run cannot prune client assets.

```bash
./gradlew -Ptarget=forge-1.20.1 :forge-1.20.1:runData
./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:runData
./gradlew -Ptarget=neoforge-1.21.11 :neoforge-1.21.11:runClientData
./gradlew -Ptarget=neoforge-26.3 :neoforge-26.3:runServerData
./gradlew -Ptarget=neoforge-26.3 :neoforge-26.3:runClientData
```

### Fabric data export

The three Fabric targets keep their source data under `src/main/resources/` and `src/generated/resources/`. [The shared `ModDataGen`](../shared/fabric/src/main/java/committee/nova/mods/avaritia/init/data/ModDataGen.java) exports `assets`, `data`, and any `pack.mcmeta` from the target and shared resource roots. To export a target, run its `main` on the target's Gradle `main` runtime classpath with two arguments: the absolute target directory and a separate output directory. For example, save this Gradle init script outside the source directories as `export-fabric.gradle`.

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
