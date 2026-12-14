# Agent Note: 现代 NeoForge 条件配方的单物品材料

Status: implemented

## Problem

NeoForge 26.1.2 安装 AE2 后，`avaritia:ae2_creative_energy_cell` 的 A 位先于合成匹配失败。生成器把单个振动仓写成了旧版 `type` 和 `ingredients` 组成的复合材料。原有的物品与标签兼容读取只翻译直接的 `item` 和 `tag`，复合对象会原样进入当前的 `Ingredient.CODEC`。启动和重载都跳过整条配方。没装 AE2 时前置条件会屏蔽这次解析，所以只测本体看不到故障。

## Decision

[条件配方生成器](../../../../shared/neoforge-modern/src/main/java/committee/nova/mods/avaritia/init/data/provider/AvaritiaCompatRecipeProvider.java)在 NeoForge 1.21.11、26.1.2 和 26.3 把每种单物品材料直接写为带命名空间的字符串。数据生成无需查询外部物品注册表。运行时先判断所有模组条件，再由[工作台图案编码](../../../../shared/neoforge-modern/src/main/java/committee/nova/mods/avaritia/api/common/crafting/ShapedRecipePatternCodecs.java)读取每个符号。两个标签保留原来的 `tag` 对象，沿用 `avaritia:tag`。产物组件、等级、图案和加载条件都保持原值。

## Alternatives considered

- 兼容读取器可以顺带接受旧式复合材料，但会扩大所有数据包的输入协议。这里每一项都只有一种物品，生成器直接写 ID 即可。
- 只改 AE2 文件能解除当次加载失败，但下次生成会还原，另外 18 份条件配方也共用出错的分支。改生成源后同步三个目标的对应文件。

## Consequences

NeoForge 1.21.1 的独立生成和读取路径继续使用它自己的格式。现有外部数据包的旧式复合写法不会自动迁移。若增加真正的多选材料，需要单独验证各版的复合材料格式。联动模组实装时仍须提供配方引用的物品和组件。

三版 `AvaritiaCompatRecipeProviderTest` 固定 AE2 材料映射及两个标签。26.1.2 的 `modern_ae2_creative_cell` 在装有 AE2 的原生测试服里读取管理器，验证四级台换错中心材料后取件被拒，恢复后 81 格合成一件。其余联动配方的生成检查不能代替对应模组实装。
