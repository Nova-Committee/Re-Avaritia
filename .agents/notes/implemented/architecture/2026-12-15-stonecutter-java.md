# Agent Note: 用 Stonecutter 生成八端共用的 Java 变体

Status: implemented

## Problem

八个目标共用一套[工作台输入保护](../bug-fix/2026-12-13-tier-table-carry-inputs.md)，却要为一个构造参数维护两个槽位类和一个专用源码根。顶点接口有六份源码，只有两项导入随版本变化。修改公共方法时容易漏改某版。

## Decision

[目标清单](../../../../gradle/targets.tsv)第二列给出游戏版本。[根 Java 源码](../../../../src/main/java/)存放每个目标都需要、只有局部版本差异的类。Stonecutter 保持 `active null`，为每个目标分别生成源码。`TierCraftInputSlot` 只在 26.4 传入 `Slot.Section.CONTAINER`。`IVertexConsumer` 仅在 26.3 使用 RenderPearl 的 `VertexFormat`，从 26.1.2 起使用 `geometry.BakedQuad`。这两个判断相互独立。`VectorUtils` 在相同版本的不同加载器上使用不同的公开类型。目标名前缀决定加载器常量，NeoForge 保留 `api.utils.vec.Vector3`，其余目标保留 `api.util.vec.Vector3`。

[共享源检查](../../../../gradle/shared-sources.gradle)等待主源生成，核对模板、生成目录和实际主源集。迁入时移除所有旧副本。相同的共享实现继续直接编译，单目标实现和大段平台差异留在目标目录。

## Alternatives considered

在原共享目录内写条件可以保留路径，但这些目录和目标本地源码都直接传给编译器，条件只会当作普通注释。只合并部分版本可以缩小首次变动范围，但根源码会进入所有目标。同路径的本地实现可能遮住生成文件，编译仍会成功。

## Consequences

十二份源码收为三份，移除一个兼容根。条件注释增加了调试行号偏移，排查堆栈和审查源码包时应对照同一目标的生成文件。[NeoForge 26.4 迁移](2026-12-21-neoforge-26-4.md)沿用这些条件。新增游戏版本时要复查两个导入和槽位构造，若条件开始跨越大段实现，重新评估按目标分组。

用[构建说明](../../../../docs/building_CN.md)中的单目标命令分别构建八端，再执行 `./gradlew build`。核查编译输入中每个类只有一份生成文件，检查主包类描述符和指令，并在提供源码包的目标上核对有效分支。向目标本地根放回同名类后，直接运行 `validateSharedSources` 或 `sourcesJar` 应失败。
