# 构建与测试 Re:Avaritia

[English](building.md) · [返回项目首页](../README_CN.md)

在仓库根目录运行 `./gradlew build`，构建并测试九个目标。根 Wrapper 用 Java 25 运行 Gradle 9.8.2，各 Stonecutter 节点继续使用本目标的 Forge、NeoForge 或 Fabric 插件与编译工具链。

| 游戏和加载器 | 目标 | Java 工具链 | 主 JAR 任务 | 数据入口 |
| --- | --- | --- | --- | --- |
| Forge 1.20.1 | [`forge-1.20.1`](../targets/forge-1.20.1/) | 17 | `jar` | `runData` |
| Fabric 1.20.1 | [`fabric-1.20.1`](../targets/fabric-1.20.1/) | 17 | `remapJar` | [保留资源导出](#fabric-数据导出) |
| NeoForge 1.21.1 | [`neoforge-1.21.1`](../targets/neoforge-1.21.1/) | 21 | `jar` | `runData` |
| NeoForge 1.21.11 | [`neoforge-1.21.11`](../targets/neoforge-1.21.11/) | 21 | `jar` | `runClientData`、`runServerData` |
| NeoForge 26.1.2 | [`neoforge-26.1.2`](../targets/neoforge-26.1.2/) | 25 | `jar` | `runClientData`、`runServerData` |
| Fabric 26.3 | [`fabric-26.3`](../targets/fabric-26.3/) | 25 | `jar` | [保留资源导出](#fabric-数据导出) |
| Fabric 26.4 | [`fabric-26.4`](../targets/fabric-26.4/) | 25 | `jar` | [保留资源导出](#fabric-数据导出) |
| NeoForge 26.3 | [`neoforge-26.3`](../targets/neoforge-26.3/) | 25 | `jar` | `runClientData`、`runServerData` |
| NeoForge 26.4 | [`neoforge-26.4`](../targets/neoforge-26.4/) | 25 | `jar` | `runClientData`、`runServerData` |

NeoForge 26.4 目标使用 Minecraft 26.4、NeoForge `26.4.0.34-beta` 和 JDK 25。升级前备份 26.3 世界，用副本验证保存和重开。JEI、Jade 和 Curios 的版本见[依赖表](../targets/neoforge-26.4/gradle/libs.versions.toml)。KubeJS、Rhino 和 Equivox 沿用旧版编译依赖，尚未验证 26.4 运行组合。

NeoForge 26.3 使用 `26.3.0.45-beta` 和 JDK 25。[依赖表](../targets/neoforge-26.3/gradle/libs.versions.toml)指定 JEI 和 Jade。Curios `17.0.0-beta.2+26.3` 引用了本版加载器已移除的 `ModConfig.Type.COMMON`，只用于编译。KubeJS、Rhino 和 Equivox 也只用于编译，运行兼容性待验证。

两版 NeoForge 各自使用匹配游戏版本的 JAR。超立方体筛选后点击需要 `avaritia:c2s_tesseract_click`。从旧 26.3 构建切换时，请同时更新服务器和所有客户端，即使模组版本号一致。存档标识不变。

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
./gradlew -Ptarget=neoforge-26.3 :neoforge-26.3:build :neoforge-26.3:runGameTestServer
./gradlew -Ptarget=neoforge-26.4 :neoforge-26.4:build :neoforge-26.4:runGameTestServer
```

每个目标在 `targets/<目标>/build/libs/` 生成 `Re-Avaritia-<加载器>-<游戏版本>-<模组版本>.jar`。九端共用根 `gradle.properties` 中的 `mod_version`。部分目标提供辅助产物，文件名在 `.jar` 前保留 `-sources`、`-javadoc` 或 `-api`。Fabric 26.3 和 26.4 使用无混淆的 Minecraft，主 JAR 由 `jar` 生成。Fabric 1.20.1 使用 `remapJar`。

[构建工作流](../.github/workflows/build.yml) 和根配置使用同一份[目标清单](../gradle/targets.tsv)。每个作业构建一个目标并归档 JAR 与 JUnit XML。推送 `pilot/stonecutter`、`main` 或以 `v` 加数字开头的发布标签会触发构建。PR 和手动运行也可构建。用 `./scripts/build-targets.sh --matrix` 查看 CI 矩阵，或用 `./scripts/build-targets.sh forge-1.20.1` 构建该目标。

推送 `v1.4.5` 这类标签时，标签版本须与 `mod_version` 一致。九端构建通过后，九个主 JAR 与 `SHA256SUMS.txt` 会归入同一个 GitHub Release。CurseForge 和 Modrinth 各按 Minecraft 版本与加载器组合分别发布九份，使用仓库的 `CURSEFORGE_TOKEN` 与 `MODRINTH_TOKEN`。凭据缺失或平台未收录目标版本时，相应上传作业报错，GitHub Release 与其余上传作业仍可完成。处理原因后，可在 Actions 中用 **Re-run failed jobs** 重试受影响的上传。

## 源码归属

[目标清单](../gradle/targets.tsv)第二列给出实际游戏版本，第五列列出加载器和可使用的接口。[共享源脚本](../gradle/shared-sources.gradle)核对这两列，再用[主源规则](../gradle/shared-java.gradle)选出本目标要处理的 Java 文件。保留 `stonecutter active null`。新增或移植一个类时，先按适用范围选目录。

| 适用范围 | 编辑位置与示例 |
| --- | --- |
| 九端通用 | [common](../shared/common/src/main/java/) 同时存放普通类和条件模板。相同实现只写一份，例如 [IFilterItem](../shared/common/src/main/java/committee/nova/mods/avaritia/api/iface/IFilterItem.java)。[BlackHoleDisplayAccess](../shared/common/src/main/java/committee/nova/mods/avaritia/init/mixins/BlackHoleDisplayAccess.java) 只切换两处 `@Invoker` 的名称。 |
| 一个加载器的多个目标 | [fabric](../shared/fabric/src/) 的标准 Java 根覆盖三端，`java-components` 供两个使用物品组件的目标。[neoforge](../shared/neoforge/src/) 的标准根覆盖五端，`java-transfer` 供使用事务式转移接口的四端。`java-pipeline` 供 26.3 和 26.4 共用。`java-transfer-classic` 默认供 1.21.11 和 26.1.2 使用，26.3 仍用旧接口的类由 `only` 选入。 |
| 跨加载器的部分目标 | [compat](../shared/compat/src/) 按物品 NBT、组件、渲染接口、Forge 系接口和旧公共 API 选择独立实现。查看主源规则中的 `only` 例外。它只改变同一根里指定文件的范围，文件名在该根中必须唯一。 |
| 单个目标 | [targets](../targets/) 各自保留本地实现、构建脚本、元数据、资源和独有测试。直接编译的 Java 和测试根里不写预处理指令。 |

共享主源均经过 Stonecutter 0.9.5。小差异用局部条件，例如 [TierCraftInputSlot](../shared/common/src/main/java/committee/nova/mods/avaritia/common/menu/TierCraftInputSlot.java) 的 `//? if 26.4 {` 选择槽位分区参数，[VectorUtils](../shared/common/src/main/java/committee/nova/mods/avaritia/api/client/util/VectorUtils.java) 用 `//? if neoforge {` 选择导入。注册、存档或渲染体系相差较大时保留独立实现。迁移时一并移除同路径副本。

运行 `./gradlew -Ptarget=fabric-26.4 :fabric-26.4:validateSharedSources` 检查实际生成文件。`stageSharedJava` 把选中的文件同步到目标的 `build/shared-input/main/java/`。`stonecutterPrepare` 只缓存发生转换的文件，`stonecutterGenerate` 合并缓存和原样文件。编译、IDE 和源码包从 `build/generated/stonecutter/main/java/` 读取共享结果，注释里可能保留未启用的分支。修改原件后重新生成并刷新 Gradle 项目，生成目录和整个 `shared` 目录都无需手工标记。排查行号时看对应目标的生成结果。

资源、单测和游戏测试按独立源集选取。[公共资源](../shared/common/src/main/resources/) 保留内嵌资源包的运行路径。AE2 公共游戏测试只进入 Forge 1.20.1 和 NeoForge 1.21.1。Fabric 26.x 用 `-ParmorTests` 接入 `armorTest`。Fabric 26.x 的 EMI、KubeJS 和 CraftTweaker 以及 NeoForge 1.21.11 的 KubeJS 和 Equivox 保留源码并排除编译。NeoForge 的源码断言从 `collectContractSources` 获取本地和生成文件，包含保留的可选联动，去掉注释以免误读未生效的分支。

## Mixin 注册

在[统一清单](../gradle/mixins.gradle)中按目标和运行侧登记类，保留有依赖关系的先后顺序。主源使用 `committee.nova.mods.avaritia.init.mixins` 包，插件和业务类放在包外。每个目标的 `generateMixinConfig` 生成一份 `avaritia.mixins.json`，开发运行和正式包读取同一资源。`check` 会运行 `verifyMixins`，对照主输出、正式包、加载器声明及类名。Fabric 的[测试清单](../shared/fabric/src/gameTest/resources/avaritia.gametest.mixins.json)只供 `gameTest` 使用。

只有两个 1.20.1 目标生成并声明 refmap。`verifyMixins` 核对正式包中的实际映射，Forge 使用 `searge`，Fabric 使用 `named:intermediary`。NeoForge 和 Fabric 26.x 的开发与发行名称一致，省去 refmap，NeoForge 仍使用加载插件筛选联动。

向第三方类注入时，先在插件里判断运行侧、依赖是否安装及目标签名。关联注册使用同一判定。升级时用最小依赖、兼容版本和签名不匹配的夹具分别验证，并触发目标类首次加载，例如创建 AE2 存储网络。

## 数据生成

Forge 1.20.1 和 NeoForge 1.21.1 使用 `runData`。NeoForge 1.21.11、26.1.2、26.3 和 26.4 使用 `runClientData` 生成完整资源，写入所选目标的 `src/generated/resources/`。提交前先检查生成差异。NeoForge 26.3 和 26.4 的 `runServerData` 单独生成 `data/`，输出到该目标的 `build/server-data/`，以免服务端生成器清理客户端资源。

```bash
./gradlew -Ptarget=forge-1.20.1 :forge-1.20.1:runData
./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:runData
./gradlew -Ptarget=neoforge-1.21.11 :neoforge-1.21.11:runClientData
./gradlew -Ptarget=neoforge-26.3 :neoforge-26.3:runServerData
./gradlew -Ptarget=neoforge-26.3 :neoforge-26.3:runClientData
```

### Fabric 数据导出

三个 Fabric 目标以 `src/main/resources/` 与 `src/generated/resources/` 内提交的资源为输入。[三个版本共用的 `ModDataGen`](../shared/fabric/src/main/java/committee/nova/mods/avaritia/init/data/ModDataGen.java) 会导出目标和共享目录中的 `assets`、`data` 及可用的 `pack.mcmeta`。在对应目标的 Gradle `main` 运行类路径上执行 `main`，传入目标目录和独立输出目录两个绝对路径。可以在源码目录外保存以下 Gradle 初始化脚本，命名为 `export-fabric.gradle`。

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
