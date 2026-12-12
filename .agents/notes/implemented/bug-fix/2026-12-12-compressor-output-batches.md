# Agent Note: 压缩机按整批产物检查输出槽

Status: implemented

## Problem

最致密档的基岩配方每批消耗 5,000 块深板岩，基础产量为 1，倍率为 2。Forge 和 Fabric 1.20.1 用基础数检查余位，槽内已有 63 件时仍会扣料并写出 65 件。空槽又只写倍率，会把基础 3 件的结果写成 2 件。四版 NeoForge 在检查前用整数乘法，空槽直接放行，内建的满载物质团会在上限为 1 的槽中堆出 2 件。Fabric 26.3 已限制物品上限，仍会越过更小的槽上限。

## Decision

七目标在服务端完成配方组装后调用 `CompressorOutput.tryInsert`。槽 0 的容量取物品上限和槽上限的较小值。基础结果须为能独立放入空槽的正数栈，倍率须为正数。基础数量乘倍率用 `long` 计算，按完整容量限制加成。沿用 Fabric 26.3 的口径，最致密档空槽每批产出 1 个满载物质团，基础 9 颗的末影珍珠每批产出 16 颗。

已有产物须通过各目标原用的物品、损伤及标签或组件比较。现有数量加整批产量也用 `long` 计算。已有 63 件基岩时保留满进度和已投入材料，取走 1 件后把 62 件一次补到 64 件。只有写入成功才执行 `finishCycle`。沿用[分级进料](2026-12-12-compressor-tiered-input.md)的材料分账和[机器同步](2026-12-11-issue-451-machine-sync.md)的断料计时。

## Alternatives considered

- 按当前余位限制产量可以让机器持续运转，但剩一个位置时会消耗一批原料只给一件，实际产量随漏斗时序变化。
- 分批交付能保留超过单栈的全部加成，但需要持久化欠付数量，定义拆机、取出和重载规则，也改变了 Fabric 26.3 现有的单批口径。
- 只改通用合栈工具能拦下部分越界，但它看不到槽容量，且两版 1.20.1 在判断之后才应用倍率。继续由压缩机拥有整批结算规则。

## Consequences

双倍加成在超过单栈时封顶。基础结果本身超过容量、为空或槽内已有超栈时，机器等待可写入，材料和进度保留。旧档不迁移、不修剪，已有超栈可先取出。若将来配方要求每批保证多栈产量，需要重新设计欠付和回收规则。

## Verification

在各目标执行 `build`，共用的 `CompressorOutputTest` 核对整数边界和容量。原生 `outputBatches` 对照四档、窄槽、异物、异组件、实际满载物质团配方和阻塞后重载取出。Forge 使用 `runGametest`，NeoForge 使用 `runGameTestServer`，Fabric 1.20.1 单独指定 `-Ptarget=fabric-1.20.1 -PgameTests` 运行 `runGameTestServer`，Fabric 26.3 指定 `-ParmorTests` 运行 `runArmorTestServer`。本地证据目录 `.dsh/evidence/batches/` 保存基线与修后包、专服磁盘区块、漏斗和双端菜单记录。
