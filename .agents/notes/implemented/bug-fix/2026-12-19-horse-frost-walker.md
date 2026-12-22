# Agent Note: 把中子马铠的冰霜行者限定到马身位置效果

Status: implemented

## Problem

NeoForge 1.21.11、26.1.2、26.3 与 Fabric 26.3、26.4 的马铠描述有冰霜行者 X。附魔遍历时 `matchingSlot` 跳过马身槽，进入 `Enchantment.runLocationChangedEffects` 后也会再检查一次。马走过静止水源时没有结冰。两条路径各自只修一处仍然失败。

## Decision

[共用模板](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/mixin/HorseArmorLocationMixin.java)只补上穿戴、移动和停止位置效果的分发。服务器从当前注册表取得冰霜行者，从中子马铠读出内置等级。数据包已接受马身槽时，沿用原分发。卸甲传旧物品，保持实际马身槽用于释放旧效果。

[执行处](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/mixin/HorseArmorFrostWalkerMixin.java)只在普通马的实际马身槽仍装备该物品时，对当前注册的冰霜行者允许位置效果。落地、半径、静水与阻挡检查归当前数据定义，生效记录和停止时的释放归游戏。其他附魔、伤害判定和装备属性沿用原逻辑。加载器的包名由 [Stonecutter](../architecture/2026-12-15-stonecutter-java.md) 选择。

## Alternatives considered

全局放宽附魔槽可以沿用已有遍历。但 1.21.1 的旧覆盖使尸壳手持马铠或手持附魔靴也能冻水。补入普通装备遍历省去区分生命周期入口的代码，也会连带改变伤害免疫等消费者。独立扫描方块容易控制半径，却要另行实现数据包谓词与游戏事件，容易出现与原版靴子不同的行为。

## Consequences

[共用场景](../../../../shared/compat/src/gameTest/java-components/committee/nova/mods/avaritia/gametest/NeutronHorseArmorScenario.java)校验等级、普通甲与手持、腾空、穿戴、移动、阻挡和卸甲。升级时要核对位置分发的两个重载、停止的两个重载，以及执行处的槽位检查。若游戏合并分发或移除第二层检查，应减少对应注入。现有 1.20.1 的装备读取与 1.21.1 的全局覆盖各自独立。

现有有效笔记无马铠或冰霜行者决策，模板选择沿用已有架构。经典包相关记录处理着色器与包版本，与本次马身资源寻址无交叉。
