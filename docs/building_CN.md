# 构建与测试 Re:Avaritia

[English](building.md) · [返回项目首页](../README_CN.md)

在仓库根目录运行 `./gradlew build`，构建并测试八个目标。根 Wrapper 用 Java 25 运行 Gradle 9.8.2，各 Stonecutter 节点继续使用本目标的 Forge、NeoForge 或 Fabric 插件与编译工具链。

| 游戏和加载器 | 目标 | Java 工具链 | 主 JAR 任务 | 数据入口 |
| --- | --- | --- | --- | --- |
| Forge 1.20.1 | [`forge-1.20.1`](../targets/forge-1.20.1/) | 17 | `jar` | `runData` |
| Fabric 1.20.1 | [`fabric-1.20.1`](../targets/fabric-1.20.1/) | 17 | `remapJar` | [保留资源导出](#fabric-数据导出) |
| NeoForge 1.21.1 | [`neoforge-1.21.1`](../targets/neoforge-1.21.1/) | 21 | `jar` | `runData` |
| NeoForge 1.21.11 | [`neoforge-1.21.11`](../targets/neoforge-1.21.11/) | 21 | `jar` | `runClientData`、`runServerData` |
| NeoForge 26.1.2 | [`neoforge-26.1.2`](../targets/neoforge-26.1.2/) | 25 | `jar` | `runClientData`、`runServerData` |
| Fabric 26.3 | [`fabric-26.3`](../targets/fabric-26.3/) | 25 | `jar` | [保留资源导出](#fabric-数据导出) |
| Fabric 26.4 | [`fabric-26.4`](../targets/fabric-26.4/) | 25 | `jar` | [保留资源导出](#fabric-数据导出) |
| NeoForge 26.4 | [`neoforge-26.4`](../targets/neoforge-26.4/) | 25 | `jar` | `runClientData`、`runServerData` |

NeoForge 26.4 目标使用 Minecraft 26.4、NeoForge `26.4.0.34-beta` 和 JDK 25。升级前备份 26.3 世界，用副本验证保存和重开。JEI、Jade 和 Curios 的版本见[依赖表](../targets/neoforge-26.4/gradle/libs.versions.toml)。KubeJS、Rhino 和 Equivox 沿用旧版编译依赖，尚未验证 26.4 运行组合。

## 常用命令

将 `JAVA_HOME` 指向 JDK 25。Gradle 可自动探测 JDK 17 和 21，也可从下列变量读取路径。Legacy Forge ModDevGradle 另用 JDK 21 运行 NeoForm Runtime。根 `build` 在独立 Gradle 构建域中运行 Fabric 1.20.1，因为 Loom 1.10.5 与 Loom 1.18 加载在同一父项目下时无法执行重映射。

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

每个目标在 `targets/<目标>/build/libs/` 生成 `Re-Avaritia-<加载器>-<游戏版本>-<模组版本>.jar`。八端共用根 `gradle.properties` 中的 `mod_version`。部分目标提供辅助产物，文件名在 `.jar` 前保留 `-sources`、`-javadoc` 或 `-api`。Fabric 26.3 和 26.4 使用无混淆的 Minecraft，主 JAR 由 `jar` 生成。Fabric 1.20.1 使用 `remapJar`。

[构建工作流](../.github/workflows/build.yml) 和根配置使用同一份[目标清单](../gradle/targets.tsv)。每个作业构建一个目标并归档 JAR 与 JUnit XML。推送 `pilot/stonecutter`、`main` 或以 `v` 加数字开头的发布标签会触发构建。PR 和手动运行也可构建。用 `./scripts/build-targets.sh --matrix` 查看 CI 矩阵，或用 `./scripts/build-targets.sh forge-1.20.1` 构建该目标。

推送 `v1.4.5` 这类标签时，标签版本须与 `mod_version` 一致。八端构建通过后，八个主 JAR 与 `SHA256SUMS.txt` 会归入同一个 GitHub Release。CurseForge 和 Modrinth 各按 Minecraft 版本与加载器组合分别发布八份，使用仓库的 `CURSEFORGE_TOKEN` 与 `MODRINTH_TOKEN`。凭据缺失或平台未收录目标版本时，相应上传作业报错，GitHub Release 与其余上传作业仍可完成。处理原因后，可在 Actions 中用 **Re-run failed jobs** 重试受影响的上传。

## 源码归属

Stonecutter 0.9.5 按[目标清单](../gradle/targets.tsv)第二列的 Minecraft 版本，为每个目标预处理[公共 Java 源码](../shared/common/src/main/java/)。保持 `stonecutter active null`。八端都用、仅有小段版本差异的类放在这里。例如 [`TierCraftInputSlot`](../shared/common/src/main/java/committee/nova/mods/avaritia/common/menu/TierCraftInputSlot.java) 用 `//? if 26.4 {` 选择额外的槽位分区参数。[`IVertexConsumer`](../shared/common/src/main/java/committee/nova/mods/avaritia/api/client/model/IVertexConsumer.java) 仅在 26.3 切换 `VertexFormat` 的包名，从 26.1.2 起切换 `BakedQuad` 的包名。目标名前缀决定 `fabric`、`neoforge`、`forge` 中哪一个为真。两个 26.4 目标的 `Vector3` 包名不同，因此 [`VectorUtils`](../shared/common/src/main/java/committee/nova/mods/avaritia/api/client/util/VectorUtils.java) 用 `//? if neoforge {` 区分加载器。

运行 `./gradlew -Ptarget=fabric-26.4 :fabric-26.4:stonecutterGenerate` 后，在 `targets/fabric-26.4/build/generated/stonecutter/main/java/` 查看结果。编译与源码包使用生成后的 Java，未启用的分支可能保留在注释中。公共类只编辑 `shared/common/src/main/java` 中的原件。编译和源码包只读取其生成结果。单目标源码不写条件指令，迁入公共目录后清除同路径副本。

- `targets/<目标>/src/main` 放平台专用代码、资源、元数据与模板。`src/generated/resources` 放该目标使用的已提交生成资源或保留资源。`src/test` 放单元测试，部分目标另有 `src/gameTest`。
- 八个目标都编译[全局共享 Java](../shared/common/src/main/java/)。[目标清单](../gradle/targets.tsv)第五列选择其余共享组。[共享源码脚本](../gradle/shared-sources.gradle)按组登记完整的主源、资源、单测与游戏测试根。IDE 请用 Gradle 重新导入所选目标，不要将 `shared` 整体标为源码根。
- [兼容目录](../shared/compat/src/)下各根独立选取。`modern` 为两个 1.20.1 以外的目标加入物品组件实现和进度单测。`toml-config` 供 Forge 和 NeoForge 共用。`legacy-chest` 为 1.20.1 和 NeoForge 1.21.1 加入旧渲染及资源。`ae2` 仅为 Forge 1.20.1 与 NeoForge 1.21.1 加入主源和游戏测试。Fabric 26.x 通过 `-ParmorTests` 将公共游戏测试接入 `armorTest`。
- Fabric 26.3、Fabric 26.4 和 NeoForge 26.4 共用 [26.3-26.4](../shared/26.3-26.4/src/main/java/)。两个 26.4 目标另用 [26.4](../shared/26.4/src/main/java/)，仅 Fabric 26.3 使用的实现放在[该目标内](../targets/fabric-26.3/src/main/java/)。旧版 NeoForge 的菜单、音效和数据生成接口由 [neoforge](../shared/neoforge/src/main/java-pre264/) 与 [neoforge-modern](../shared/neoforge-modern/src/main/java-pre264/) 下的 `java-pre264` 根提供，具体分配见目标清单。不同共享组中，同一源集、同一相对路径且字节相同的文件只保留一份。
- [共享资源](../shared/common/src/main/resources/) 存放同路径、同字节的普通贴图和内嵌资源包贴图及动画元数据。运行时的内嵌资源包仍使用原路径，各目标保留自己的 `pack.mcmeta`、图集、模型和有差异的资源。[共享源检查](../gradle/shared-sources.gradle) 拒绝会覆盖共享文件的同路径副本。
- Forge 和 Fabric 1.20.1 共用 [`ResourceLocation` 工具类](../shared/1.20.1/src/main/java/committee/nova/mods/avaritia/api/util/ResourceUtil.java)。三个 Fabric 目标共用 [Fabric 主源和单测](../shared/fabric/src/)中的标准 `java` 根。仅 Fabric 26.3 和 26.4 额外编译 `main/java-26.3-26.4` 和 `test/java-26.3-26.4`，共用 [`Identifier` 工具类](../shared/fabric/src/main/java-26.3-26.4/committee/nova/mods/avaritia/api/util/ResourceUtil.java)。

## 数据生成

Forge 1.20.1 和 NeoForge 1.21.1 使用 `runData`。NeoForge 1.21.11、26.1.2 和 26.4 使用 `runClientData` 生成完整资源，写入所选目标的 `src/generated/resources/`。提交前先检查生成差异。NeoForge 26.4 的 `runServerData` 单独生成 `data/`，输出到该目标的 `build/server-data/`，以免服务端生成器清理客户端资源。

```bash
./gradlew -Ptarget=forge-1.20.1 :forge-1.20.1:runData
./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:runData
./gradlew -Ptarget=neoforge-1.21.11 :neoforge-1.21.11:runClientData
```

### Fabric 数据导出

三个 Fabric 目标以 `src/main/resources/` 与 `src/generated/resources/` 内提交的资源为输入。[1.20.1 的 `ModDataGen`](../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/init/data/ModDataGen.java)和 [26.3、26.4 共用的 `ModDataGen`](../shared/fabric/src/main/java-26.3-26.4/committee/nova/mods/avaritia/init/data/ModDataGen.java) 会导出目标和共享目录中的 `assets`、`data` 及可用的 `pack.mcmeta`。在对应目标的 Gradle `main` 运行类路径上执行 `main`，传入目标目录和独立输出目录两个绝对路径。可以在源码目录外保存以下 Gradle 初始化脚本，命名为 `export-fabric.gradle`。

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

## Forge 附属模组依赖

为 Forge 1.20.1 的 ForgeGradle 附属模组配置仓库后，将 `avaritia_version` 设为 Maven 坐标中的版本，例如 `1.20.1-1.4.5-release`。

```groovy
repositories { maven { url 'https://maven.nova-committee.cn/releases' } }
dependencies { implementation fg.deobf("committee.nova.mods:avaritia-forge:${avaritia_version}") }
```

本地开发时运行 `./gradlew -Ptarget=forge-1.20.1 :forge-1.20.1:publishToMavenLocal`，再加入 `mavenLocal()`。

## 维护分支

以下是合并构建树时导入的维护分支提交，原有独立工作流可在各提交的 `.github/` 查看。

- [Forge 1.20.1](https://github.com/Nova-Committee/Re-Avaritia/tree/a235038d46493225d2a80fc72ef115cff8e0fbbb/.github)
- [Fabric 1.20.1](https://github.com/Nova-Committee/Re-Avaritia/tree/4926d67b23e8e31fe2ecc68205640bfffd6236e5/.github)
- [NeoForge 1.21.1](https://github.com/Nova-Committee/Re-Avaritia/tree/5543b95c138b2cd692f90764122a50652a5d3e8c/.github)
- [NeoForge 1.21.11](https://github.com/Nova-Committee/Re-Avaritia/tree/dbd9e5b60524e97dacfc6160ad87ea7f8cf3dccf/.github)
- [NeoForge 26.1.2](https://github.com/Nova-Committee/Re-Avaritia/tree/86c930fc47a386159afcb870830f4634927a6f04/.github)
- [Fabric 26.3](https://github.com/Nova-Committee/Re-Avaritia/tree/a44c1aae9558aa6b8b24c7a869b42c9716607711/.github)
- [NeoForge 26.3](https://github.com/Nova-Committee/Re-Avaritia/tree/71763cb63e3e1558d0e3bf3b1f122bcf704af96c/.github)
