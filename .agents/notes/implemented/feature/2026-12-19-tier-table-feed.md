# Agent Note: 四级工作台的外部进料布局

Status: implemented

## Problem

[#493](https://github.com/Nova-Committee/Re-Avaritia/issues/493) 要求自动化能给配方中多个相同的材料格分料。终焉工作台的星燃料配方需要八个精炼煤块围绕一个永恒奇点。普通库存会把八件堆在第一格。NeoForge 上原来连分级台的输入接口也没有。旧版 Forge 和 Fabric 已经允许自动化读写工作台。

## Decision

玩家手持无尽升级组件潜行右击任一分级台时，[组件](../../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/common/item/misc/InfinityUpgradeItem.java)交给[当前工作台的进料规则](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/common/tile/TierCraftFeed.java)处理。服务端按实际手、距离、建造权限、区块权限、容器锁和原实例核对。第一次成功只扣一点耐久，耗尽保留。重复请求和同刻第二名玩家都不会再次扣费。其他机器仍走各版本原来的升级和修理逻辑。

`AvaritiaCraftingFeed.upgraded` 是每台单独保存的升级标记。旧档没有这个标记时保留各平台的原有接口行为。升级时不开启限制，也不记当前材料。清除只重置规则，不撤销升级。带升级的空台和带料台都按携带物品处理，正常采收只给一件，拒绝创造模式重复放置和嵌套。每格只记录物品标识和限量。记布局按实物种类过滤并禁入空位，任意名称、损伤的同种物品都能匹配，向已有堆叠补料仍须满足完整堆叠条件。批量分配先给每个可用空位放一件，再补至物品、原槽和用户上限三者中的最低值。已有超量只停补。设置不会改动真实槽或阻止[红石合成](2026-12-12-issue-455-redstone-crafting.md)返还余物。

[菜单](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/common/menu/TierCraftPreviewMenu.java)复用原版按钮包。选格编号从 0 到实际末格，每个窗口仅能在下一次请求使用自己的选择。服务器逐次核对玩家、当前菜单、距离、权限和原台体。81 和 82 开关规则，83 记布局，84 将有效格限一件，85 清除并关闭。86 到 92 依次解除单格限制、禁入、减一、加一、减八、加八、限一件。93 仍拒绝。94 为「套用摆法 ×1」，服务端从当前材料格一次生成完整规则，有物品的格按种类限一，空格禁入。若材料已全部取走，拒绝 94，保留此前的过滤、数量和启用状态。旧请求 83 的不限量行为保持兼容。[旁观窗口](../bug-fix/2026-12-13-tier-craft-preview.md)沿用实体同步和菜单刷新。

[旧版 Forge](../../../../targets/forge-1.20.1/src/main/java/committee/nova/mods/avaritia/common/tile/TierCraftAutomation.java)与 [NeoForge 1.21.1](../../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/common/tile/TierCraftFeedHandler.java)用一个虚拟入口接整批报价，真实格仍可查询。Forge 保留原有提取，关闭时只报告真实格数并支持逐槽写入。NeoForge 只有开启后才对外提供接口，禁止提取。两端都在启停时通知缓存失效，避免接在工作台上的物流装置保留旧的可见性和槽数。[新版 NeoForge](../../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/common/tile/TierCraftFeedHandler.java)区分定格和整批插入，直接使用调用者的事务。[Fabric](../../../../shared/fabric/src/main/java/committee/nova/mods/avaritia/common/tile/TierCraftAutomation.java)单独处理会原地合堆的原版漏斗与内部物流。安装转移 API 时，[各面共用同一个事务记录](../../../../shared/fabric/src/main/java/committee/nova/mods/avaritia/common/tile/TierCraftFeedStorage.java)，写时替换堆叠，最外层提交后才发更新。旧版只装加载器也需保留原生容器路径。

正常[采收](../bug-fix/2026-12-13-tier-table-carry-inputs.md)时配置随台携带，包括空台。配置字段 `AvaritiaCraftingFeed` 在 1.20.1 写入道具标签，后续版本写入自定义数据。真实材料仍按原有槽号保存。仅字节值 `1` 能恢复升级。缺少标记沿用旧行为。有升级标记但布局解析失败、格数不符、限量类型错误或过滤物品丢失时封锁进料，玩家可清除重设。两个 1.20.1 目标会把未知物品解为默认物品，因此只有存档明确写出 `minecraft:air` 才允许将空气解释为无过滤。

## Alternatives considered

如果客户端连续发送 83 和 84，收到第一个请求时台面已允许不限量进料。此时自动化可能提前塞入整叠材料，第二个请求也可能因玩家离开而失效。独立的 94 只发布一次最终规则，空台拒绝时也不会先清掉原有设置。

修改真实槽容量会同时改变手动操作和余物去向。额外缓冲库存需要再次解决拆台返料、阻塞和同步。只提供逐格写入时，按槽号顺序遍历的供应器会先填满第一个匹配格。保留单一真实库存并在入口分配可避免这三类问题。

## Consequences

[原生场景](../../../../shared/common/src/gameTest/java/committee/nova/mods/avaritia/gametest/TierCraftScenario.java)覆盖旧档、两名玩家同时选格、拒绝远距与过期菜单、单格调限、空台和带料台正常采收、六面报价、送五收三、错料和超量、漏斗补齐九件、持续通电及第二次脉冲。新版 NeoForge 的 `getStacks()` 返回副本，测试通过真实菜单槽清空并先验证预览消失。旧版 Forge 和 NeoForge 1.21.1 通过模拟接口检查拒收，支持事务的目标还检查嵌套撤销和异面读取。示例命令为 `./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:runGameTestServer`。Fabric 1.20.1 需独立构建并加 `-PgameTests`，Fabric 26.3 和 26.4 使用 `-ParmorTests` 和 `runArmorTestServer`。真实界面、跨进程重启和 AE2 订单需要独立验证。
