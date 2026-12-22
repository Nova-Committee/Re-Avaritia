# Agent Note: Fabric 配方与奇点的条件归属

Status: implemented

## Problem

Fabric 1.20.1 在 [RecipeManager.apply 入口](../../../../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/init/mixins/RegistryRecipeConditionsMixin.java)遍历所有命名空间。其他模组的普通配方只要在 `conditions` 中写了 `forge:mod_loaded`，即使检查的是已加载的 `minecraft`，本体也会因未知条件中断冷启或整个重载。移除本体后，这种外部字段由原有加载链处理。26.3 和 26.4 没有启用这个配方钩子。

三个 Fabric 目标另有一条共同路径。外部奇点定义的 `conditions` 属于本体，遇到同一个旧条件会丢掉该条定义。重载仍会成功，单看退出码或 GameTest 总数容易漏掉这个错误。

## Decision

[1.20.1 配方入口](../../../../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/api/init/data/ResourceConditions.java)以 `avaritia:conditions` 为优先。没有这个键时，只逐项执行裸数组中显式使用 `avaritia:` 的旧条件。其他字段留给原来的加载器或配方作者，资源和配方 ID 均不改写。自家显式条件仍用原有的严格解析器，包括缺失依赖跳过、全部依赖满足才生效，以及未知类型报错。

[奇点兼容处理](../../../../shared/fabric/src/main/java/committee/nova/mods/avaritia/core/singularity/SingularityConditions.java)只在旧奇点 `conditions` 的副本中把 `forge:mod_loaded` 转成 `avaritia:mod_loaded`，沿用 Fabric Loader 检查 `modid`。同时识别本体已有的 `not`、`and`、`or` 子条件。[1.20.1](../../../../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/core/singularity/SingularityReloadListener.java)和[新版](../../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/core/singularity/SingularityReloadListener.java)入口都会把同一份定义交给预检与反序列化。后续[自动配方生成](../../../../shared/fabric/src/main/java/committee/nova/mods/avaritia/init/handler/InternalRecipeHandler.java)会再次检查保存下来的条件。

## Alternatives considered

全局兼容 Forge 条件会改变第三方配方在未安装本体时的加载结果。按配方命名空间过滤会漏掉由数据包明确声明的本体条件。删掉对裸数组的支持会使原有金属奇点的标签判断失效。只在预检时改名还会让生成配方时再次出现未知条件。

## Consequences

原有 19 份联动配方继续使用本体的 20 个模组判断。没有引入 Forge 依赖，也没有改写 Fabric 原生条件、战利品、Forge 或 NeoForge 数据。外部普通配方若只写 Forge 字段，能否由原加载链执行取决于其自身环境。兼容范围只包括上述奇点条件，其他 Forge 条件及 `forge:conditional` 包装器没有移植。

[配方回归](../../../../targets/fabric-1.20.1/src/test/java/committee/nova/mods/avaritia/api/init/data/RecipeConditionsTest.java)覆盖混合数组、优先级、错误诊断和原文保留。[奇点回归](../../../../shared/fabric/src/test/java/committee/nova/mods/avaritia/core/singularity/SingularityConditionsTest.java)覆盖嵌套、原有判断和不识别的类型。运行时要在有无本体的专服上比较冷启和重载后实际注册的配方，并核查依赖有无与复合条件各自的结果。
