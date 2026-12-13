# Agent Note: NeoForge 1.21.1 分级工作台的破坏强度和采收条件

Status: implemented

## Problem

四台在注册时都传入亮度为 15 的方块属性。[工作台构造器](../../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/common/block/craft/TierCraftTableBlock.java)还传入地图颜色、各级音效、硬度、抗爆值和采收限制。旧的六参构造器只保留原属性。生存玩家在平地空手开挖时，硬度为零使首刻进度达到正无穷，且空手也能拿回台体。

## Decision

[BaseBlock 六参构造器](../../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/api/common/block/BaseBlock.java)在传入的 `Properties` 上应用颜色、音效与强度，`tool` 为真时追加 `requiresCorrectToolForDrops()`。注册方继续决定亮度，[ModCraftTier](../../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/registry/enums/ModCraftTier.java)决定幽匿、炼狱、终末和终焉的硬度与抗爆值。现有镐标签覆盖木镐。

## Alternatives considered

直接在四处注册时写强度可以局部止住秒破，但会重复各级参数，还会让六参入口继续忽略其余属性。改用已有的五参构造器可以复用工具判定，但它创建新属性，丢失调用方设定的亮度。

## Consequences

生存拆台更费时，空手挖到底会损失台体。合适工具采收时[输入随台保留](2026-12-13-tier-table-carry-inputs.md)，没有台体时原槽材料直接返还。[红石合成的待交付物](../feature/2026-12-12-issue-455-redstone-crafting.md)始终单独结算。原有工作台直接使用修正后的注册值，存档字段和槽位保持原样。终焉锻造台有单独的瞬破设置。

运行 `./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:runGameTestServer`。[四项采收测试](../../../../targets/neoforge-1.21.1/src/gameTest/java/committee/nova/mods/avaritia/gametest/TierCraftGameTests.java)读取已放置方块的属性和空手进度，检查木镐准入，再通过服务端拆台核对台体与材料。实际持续输入和中断后的开窗需用图形客户端另验。
