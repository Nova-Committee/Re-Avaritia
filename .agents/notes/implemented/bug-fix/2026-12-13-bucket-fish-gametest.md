# Agent Note: 命名热带鱼回归测试的放鱼位置

Status: implemented

## Problem

NeoForge [1.21.11](../../../../targets/neoforge-1.21.11/src/gameTest/java/committee/nova/mods/avaritia/gametest/InfinityBucketGameTests.java)、[26.1.2](../../../../targets/neoforge-26.1.2/src/gameTest/java/committee/nova/mods/avaritia/gametest/InfinityBucketGameTests.java) 和 [26.3](../../../../targets/neoforge-26.3/src/gameTest/java/committee/nova/mods/avaritia/gametest/InfinityBucketGameTests.java) 使用 `minecraft:empty`，内部只有一格。原水格相对模板为 `(8, 2, 4)`，可能落入尚未跟踪实体的区块。冷场中桶只放出一条鱼，服务端接受了它，原查询在同一刻仍返回零。停服后能按同一个 UUID 找到这条鱼。仅靠能读到水方块无法判断实体是否可查。

## Decision

放鱼用例在菜单操作前先检查模板原点上方三格的实际位置是否已进入实体刻，并确认水格和玻璃槽所需的五格都是空气。槽底高于模板顶的屏障，四边封住水源，顶部留给玩家的竖直射线。水格与模板原点同列，距测试实例块 `(0, 4, 1)`。这两个原点相差 `(0, 1, 1)`，实例块在区块边缘时尤其需要区分。

保留一次菜单存入、一次向下使用和原地半径一格的同刻查询。只改这三份测试的布置，不申请区块票，不清除其他实体。

## Alternatives considered

模板内部默认有顶，射线会先碰到屏障。只开顶可以命中，但 `helper.succeed()` 会移除模板内的鱼，停服后无法核对原 UUID。把裸水源留在上方可能造成外流，立即撤水又在 26.3 的长套件里导致鱼缺水死亡。只等一刻也不可靠，观察到有的冷场五刻内都查不到，有的场在下一刻可见后立即卸载。

## Consequences

测试世界留下一个单格玻璃水槽和释放的鱼。模板同列的上方需要空位，非空时测试在布置前失败。生产桶、菜单、掉落逻辑和其他十项桶测试保持原样。Forge 和 Fabric 1.20.1 及 NeoForge 1.21.1 的原水格落在 16×8×8 模板内。Fabric 26.3 和 26.4 当前运行的 `armorTest` 没有选择旧桶测试。

在三个受影响的目标上分别运行 `runGameTestServer`。对照时固定实例块并另做保持绝对水格不变的一组，检查射线和实体加入位置、同刻唯一 UUID 与停服存档。原断言应拒绝零条和两条活鱼。邻场另放同类时核对各自身份与数量。
