# Agent Note: 在原生测试结束前移除本场生成的大型实体

Status: implemented

## Problem

[随台携料场景](../../../../shared/common/src/gameTest/java/committee/nova/mods/avaritia/gametest/TierCraftScenario.java)用玩家的实际放置结果和手中是否为空判断一次放置。在另一个场景里，末影龙的部件受击后，龙本体已进入死亡态，生命值为零，仍能阻挡相邻位置。两个空模板彼此分开，实体的包围盒却可能越过模板边界。首次随机失败只留下停服时的位置，无法倒推交互当刻唯一的阻挡来源。

在 NeoForge 1.21.11、26.1.2 和 26.3 的隔离副本中，把台位安排在区块内水平坐标 (7, 15)，令死亡龙中心相对台位偏移 (-5.5, +0.1, -7.5)。实测放置时能查到龙，台位仍为空气，带料台完整留在手里。另在 26.1.2 看到四个装备场景成功返回后，五只宽四格的善良恶魂仍在世界中。召唤会在整个维度搜索候选，遗留的穿铠实体可能被下一场选中。

## Decision

[1.21.11](../../../../targets/neoforge-1.21.11/src/gameTest/java/committee/nova/mods/avaritia/gametest/InfinitySwordGameTests.java)、[26.1.2](../../../../targets/neoforge-26.1.2/src/gameTest/java/committee/nova/mods/avaritia/gametest/InfinitySwordGameTests.java)和[26.3（现迁到 26.4）](../../../../targets/neoforge-26.4/src/gameTest/java/committee/nova/mods/avaritia/gametest/InfinitySwordGameTests.java)都先验证部件交互、龙本体死亡和生命值，再在内层 `finally` 用实际生成的龙对象调用 `discard()`。外层 `finally` 独立恢复配置。失败会照常传出，只有正常清理结束才报告成功。

[26.1.2 装备场景](../../../../targets/neoforge-26.1.2/src/gameTest/java/committee/nova/mods/avaritia/gametest/NeutronEquipmentGameTests.java)每次调用新建局部列表，逐一登记本场生成的善良恶魂及护盾用狼。完成原有检查或中途抛错时，只移除列表里的实体。召唤候选、附近其他玩家和相邻测试的实体均不作为清理依据。

## Alternatives considered

加大场距依赖测试布局，等待死亡动画又依赖执行时机。重试放置会掩盖第一次交互的结果。按区域或类型清场会误删同一世界的其他测试实体。把死亡判断换成已移除判断会丢掉原先对终止状态的验证。

## Consequences

改动限于原生测试。配置、事件处理、工作台采收与放回、原有断言和测试注册保持不变。测试不再保留龙的后续死亡动画，若要验证动画全程，需要独立场景等待动画并在退出时回收自身实体。

运行 `./gradlew -Ptarget=neoforge-1.21.11 :neoforge-1.21.11:runGameTestServer`，另在两个 26 系目标运行对应套件。确定性对照在临时副本安排相同相对位置，再检查正常结束、断言抛出、无关实体与放回后原槽内容。固定坐标、故障注入和诊断输出均不进入日常套件。
