# Agent Note: 采收分级工作台时随台保留输入槽

Status: implemented

## Problem

生存玩家用合适的镐采收幽匿、炼狱、终末和终焉工作台时，旧移除回调会把格内物全部撒到地上。掉落表只给空台，两张装着不同材料的同级台会合成一叠，重新放置后无法分辨原来的两份网格。[采收强度修复](2026-12-13-neoforge-1211-table-mining.md)解决了空手秒破。这里更新其中正常采收时对输入槽的处理，徒手采收和强度判定保持原样。

## Decision

玩家采收先移除方块，再计算战利品。[分级工作台实体](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/common/tile/TierCraftBase.java)在允许掉落且工具有效时把原槽内容暂存到即将移除的实例，逐格清空真实库存，随后仅将输入写入一件同级台体。读取仍在世界中的方块掉落不会取走材料。没有合适台体时按原规则退料。创造拆台也走原移除逻辑。

[1.20.1 编码](../../../../shared/1.20.1/src/main/java/committee/nova/mods/avaritia/common/tile/TierCraftInputs.java)把带槽号的原版物品列表放在 `AvaritiaCraftingGrid` 子标签。相同内容可以堆叠，每放一台只消耗一件。[组件版本](../../../../shared/components/src/main/java/committee/nova/mods/avaritia/common/tile/TierCraftInputs.java)使用 `minecraft:container` 并把带料台的 `minecraft:max_stack_size` 设为 1。方块实体消费这两个组件，避免额外保存第二份网格。没有内容标记的旧物按空台放置。

[红石合成](../feature/2026-12-12-issue-455-redstone-crafting.md)已经扣料的 `PendingCraft` 仍在拆台时单独返还一次。放置后按新位置的实际电平建立基线。结果格只显示当前配方预览。带料台不能放进分级合成格，直接写入的嵌套台也会阻止手动和红石合成。空终焉台仍能参与终焉锻造台的配方。

[范围采收](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/util/AreaToolFilter.java)先查询战利品和检查过滤条件，再调用关闭自动掉落的 `destroyBlock`。只有过滤通过、当前方块一致且玩家能采收时，移除过程才暂存输入。移除成功后把网格交给先前查到的台体。带料台留在原位作为单独掉落，空台继续收进物质团。未返回台体的战利品表也不补造空台。

八个目标都用同一套网格保护。Fabric 26.4 使用[五参输入槽](../../../../targets/fabric-26.4/src/main/java/committee/nova/mods/avaritia/common/menu/TierCraftInputSlot.java)保留原有分区，其余七版通过[目标清单](../../../../gradle/targets.tsv)共用四参槽。Fabric 26.3 和 26.4 都在 `armorTest` 注册原生场景。

## Alternatives considered

整存方块实体最省字段映射，却会带入旧电平与待交付物。只保存非空栈可以节省空间，但丢弃槽号会破坏有序配方。查询战利品时直接清空库存能少一次交接，却会让预览改变世界状态。现代 NeoForge 的包装器还会返回列表副本，必须按格更新实际库存。

范围采收统一收进物质团最便于拾取，却会让带料台和普通材料一起进入可消耗的满团。单独掉落让玩家多捡一件，保住了材料与原台的对应关系。

## Consequences

创造模式放置通常保留手中物品，所以拒绝用无限材料能力放置带料台。可切回生存放置，取空材料后再作为普通台体使用。不同版本之间没有新增物品格式转换器，回退至未实现本功能的版本前应先取空所有随台携带的材料。第三方模组在战利品计算完成后取消或重写掉落仍可能改变最终结果。

[原生回归场景](../../../../shared/common/src/gameTest/java/committee/nova/mods/avaritia/gametest/TierCraftScenario.java)逐级验证旧网格回读、实际采收和使用物品放回、二次保存、重拆、无台体退料、同类异料、嵌套、旧菜单和空台配方。同时检查范围过滤、真实待发成品、带电恢复的电平和再次采收。以 `./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:runGameTestServer` 或 `./gradlew -Ptarget=fabric-26.4 -ParmorTests :fabric-26.4:runArmorTestServer` 运行。实际拾取、跨进程背包持久化及另一名玩家开窗需单独用双客户端复核。
