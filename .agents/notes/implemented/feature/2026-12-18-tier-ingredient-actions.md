# Agent Note: 分级工作台配方按材料决定余物

Status: implemented

## Problem

[#502](https://github.com/Nova-Committee/Re-Avaritia/issues/502) 中脚本作者要用刀切西瓜。KubeJS 接受脚本后把动作写在配方的附加字段里。旧版分级配方只读取材料、结果和工作台参数，手动和红石合成都可能消耗整把工具。无序配方的宽标签还可能先占用只有另一项能用的材料。

## Decision

[材料动作](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/common/crafting/recipe/TierIngredientActions.java)在配方求余物时运行。每格仅取首条命中规则，覆盖原余物。调用者仍然只扣一件。保留时复制一件，损耗时在副本上按指定点数扣耐久，达到最大值时不再退回。不可损坏的物品保持原样。替换时复制指定栈。没有规则的格子沿用配方原有的桶、瓶等余物。

`ingredient_actions` 是规则列表。`filter.item` 使用当前版本的原料格式，可指定物品或标签。`filter.index` 从零开始，有序按未镜像的行优先次序计数，内部空位占编号。1.20.1 依原解析器保留声明的整张图案，其余目标使用裁去外侧空行空列的图案。正向与镜像都匹配时优先正向。无序使用材料的声明次序。两个条件同时存在时均须命中。无序结算为每个配方项寻找一个不同的真实槽，冲突时回溯重排，重复的相同材料优先使用未分配的项。`action.type` 可用 `keep`、`damage`、`replace`、`consume`。`action.damage` 默认 1，`action.item` 为替换栈。

[现代配方字段](../../../../shared/compat/src/main/java-components/committee/nova/mods/avaritia/common/crafting/recipe/TierActionCodecs.java)读取 KubeJS 写出的 `kubejs:ingredient_actions`，不直接加载脚本类。无动作配方沿用原网络字节。有动作时将非负层级按位取反，原字段之后写非空规则，两端需要安装支持该扩展的版本。配方解码、构造以及写入首字节前都拒绝负等级。否则无动作的负等级会读取下一条配方，有动作的负等级会留下未读的规则。等级、索引及损耗在转为整数前校验，避免截断改变含义。解码和同步都按本条配方校验索引，裁边后的内空位占编号但不能作为动作目标。这类规则永远不命中，若静默忽略就会消耗工具。

[1.20.1 双端](../../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/common/crafting/recipe/TierActionCodecs.java)兼容 KubeJS 6 的 `kubejs:actions`。其 `filter_index`、`filter_ingredient` 和 `type` 在同一层。各版本均优先使用非空的 `ingredient_actions`。例如 `[{"filter":{"index":0},"action":{"type":"damage","damage":3}}]` 表示给第一个位置的工具扣 3 点耐久。旧端替换栈用 `item` 和可选的 `nbt`，新端使用本版结果栈的 `id` 与组件。跨版本时保留各自的原料和结果语法。

[替换物](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/common/crafting/recipe/TierActionReplacement.java)在 26.x 用物品模板。读配方时物品组件尚未绑定，提前构造真实物品会让整条配方加载失败。匹配时检查模板能否创建物品，失败时拒绝合成，结算时再生成独立栈。

[同台预览](../bug-fix/2026-12-13-tier-craft-preview.md)不结算物品。Shift 先检查背包能否接收完整结果。每次取件后比较输入的数量及物品数据，若网格完全不变就终止本次快捷连取。[红石合成](2026-12-12-issue-455-redstone-crafting.md)继续按一次上升沿结算一次，堵塞时沿用原有待发逻辑。

## Alternatives considered

用玩家合成事件返还工具容易取得操作者，但红石没有玩家，而且原生余物可能已返一次。直接使用 KubeJS 运行时能保留脚本引擎的全部自定义动作，却会让普通数据包依赖该模组。按格贪心查找无序材料实现较短，在橡木板先出现、首项又允许任意木板时会漏掉后面的专用项。

## Consequences

八个目标都能用数据包。Forge 与 Fabric 1.20.1 的 KubeJS 6、NeoForge 1.21.1 的 KubeJS 7 和 NeoForge 26.1.2 的 KubeJS 8 可沿用 `keepIngredient()`、`damageIngredient()` 和 `replaceIngredient()`。NeoForge 26.3 当前脚本依赖单独启动就报混入错误，NeoForge 1.21.11 和 Fabric 26.3、26.4 没有启用脚本集成。额外成本是带动作的配方需同步规则，快捷取件需临时保存输入。不会执行脚本的自定义回调。[专用催化剂配方](../bug-fix/2026-12-24-catalyst-consumption.md)单独决定余物。采收、挖掘属性和测试场隔离各自沿用原逻辑。

执行 `./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:test`。[配方测试](../../../../targets/neoforge-1.21.1/src/test/java/committee/nova/mods/avaritia/common/crafting/recipe/TierIngredientActionsTest.java)以有序和无序连续写入，交叉四种动作有无组合，逐条核对读指针和原格式字节。另验非法等级、越界与空位早拒、偏移镜像、损坏、替换、重复材料和重叠匹配。脚本引擎需单独在专服加载有序和无序配方，分别手动和红石取件，重载后重复对照。

[共用原生场景](../../../../shared/common/src/gameTest/java/committee/nova/mods/avaritia/gametest/TierCraftScenario.java#L122-L165)用已绑定的标签和物品组件复测偏移镜像、Shift 空间不足、末次红石磨损和反序替换。协议检查分别放在 [1.20.1](../../../../shared/compat/src/gameTest/java-nbt/committee/nova/mods/avaritia/gametest/TierActionWireChecks.java) 与 [现代](../../../../shared/compat/src/gameTest/java-components/committee/nova/mods/avaritia/gametest/TierActionWireChecks.java) 的测试源。Fabric 26.x 需用 `-ParmorTests` 和 `runArmorTestServer` 的显式源文件列表。Fabric 1.20.1 单独用 `-Ptarget=fabric-1.20.1 -PgameTests :fabric-1.20.1:runGameTestServer`。Forge 用 `runGametest`，NeoForge 用 `runGameTestServer`。
