# Agent Note: 命名热带鱼回归测试的放鱼位置

Status: implemented

## Problem

NeoForge [1.21.11](../../../../targets/neoforge-1.21.11/src/gameTest/java/committee/nova/mods/avaritia/gametest/InfinityBucketGameTests.java)、[26.1.2](../../../../targets/neoforge-26.1.2/src/gameTest/java/committee/nova/mods/avaritia/gametest/InfinityBucketGameTests.java) 和 [26.3 和 26.4](../../../../shared/neoforge/src/gameTest/java-pipeline/committee/nova/mods/avaritia/gametest/InfinityBucketGameTests.java) 使用 `minecraft:empty`，内部只有一格。原水格相对模板为 `(8, 2, 4)`，可能落入尚未跟踪实体的区块。冷场中桶只放出一条鱼，服务端接受了它，原查询在同一刻仍返回零。停服后能按同一个 UUID 找到这条鱼。仅靠能读到水方块无法判断实体是否可查。

## Decision

水格在模板原点上方三格，与模板同列。相对测试实例块的偏移是 `(0, 4, 1)`，保证向下射线能先命中水源。存入前检查水格已进入实体刻，存入前和放鱼前都按原来的范围检查没有热带鱼、水格为空气。

放鱼时生产逻辑会重新生成实体 UUID。测试给源物品附加本轮随机实体标签，经过原菜单存入后先核对标签，向下使用一次。仍按原范围统计全部活鱼，同刻恰有一条后再核对身份、原属性和桶内余量。`finally` 在本刻撤回仍为原状态的水源，只移除查询中带本轮标签的鱼。退出后检查水格与鱼再报告成功。

## Alternatives considered

模板内部默认有顶，射线会先碰到屏障。开顶后成功路径会清除模板附近的非玩家实体，失败路径没有同样的清理。保留水槽可以独立诊断 UUID 落盘，但三版原址复跑都被上次水源阻挡。只撤水会留下旧鱼，既能干扰复跑，也可能掩盖新鱼未入场。延后一刻无法保证冷场已经可查。

## Consequences

测试不申请区块票，不再搭建水槽。生产桶、菜单和其余十项桶测试保持原样。Forge 和 Fabric 1.20.1 及 NeoForge 1.21.1 的原水格落在 16×8×8 模板内。Fabric 26.3 和 26.4 当前运行的 `armorTest` 没有选择旧桶测试。

三个受影响目标分别运行 `runGameTestServer`，核实常规场没有测试鱼、临时水源和玻璃。用独立诊断世界调用同一原生测试方块复跑，单独读取附加轮结果。检查交互失败、断言失败后的回收以及旧鱼、零鱼、双鱼和同名替代的拒绝路径。按 UUID 核实旁观鱼仍在。
