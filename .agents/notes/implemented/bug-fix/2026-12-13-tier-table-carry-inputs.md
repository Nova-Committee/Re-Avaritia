# Agent Note: 采收分级工作台时随台保留输入槽

Status: implemented

## Problem

生存玩家用合适的镐采收幽匿、炼狱、终末和终焉工作台时，旧移除回调会把格内物全部撒到地上。掉落表只给空台，两张装着不同材料的同级台会合成一叠，重新放置后无法分辨原来的两份网格。[采收强度修复](2026-12-13-neoforge-1211-table-mining.md)解决了空手秒破。这里更新其中正常采收时对输入槽的处理，徒手采收和强度判定保持原样。

第一次实现随台携带后，关闭方块掉落再用无尽镐挖邻近石头，范围内的四级工作台会消失，输入在地面、背包和物质团中都找不到。同一规则下普通镐拆台能退回全部材料。

## Decision

玩家采收先移除方块，再计算战利品。[分级工作台实体](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/common/tile/TierCraftBase.java)在允许掉落且工具有效时把原槽内容暂存到即将移除的实例，逐格清空真实库存，随后仅将输入写入一件同级台体。读取仍在世界中的方块掉落不会取走材料。没有合适台体时按原规则退料。创造拆台也走原移除逻辑。

[1.20.1 编码](../../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/common/tile/TierCraftInputs.java)把带槽号的原版物品列表放在 `AvaritiaCraftingGrid` 子标签。相同内容可以堆叠，每放一台只消耗一件。[组件版本](../../../../shared/compat/src/main/java-components/committee/nova/mods/avaritia/common/tile/TierCraftInputs.java)使用 `minecraft:container` 并把带料台的 `minecraft:max_stack_size` 设为 1。方块实体消费这两个组件，避免额外保存第二份网格。没有内容标记的旧物按空台放置。

[红石合成](../feature/2026-12-12-issue-455-redstone-crafting.md)已经扣料的 `PendingCraft` 仍在拆台时单独返还一次。放置后按新位置的实际电平建立基线。结果格只显示当前配方预览。带料台不能放进分级合成格，直接写入的嵌套台也会阻止手动和红石合成。空终焉台仍能参与终焉锻造台的配方。

[范围采收](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/util/AreaToolFilter.java)先查战利品、过滤条件、工具和当前方块，再调用关闭自动掉落的 `destroyBlock`。范围采收和普通拆台共用各版本的 `blockDropsEnabled`。开启方块掉落时，移除成功后把暂存的网格交给先前查到的台体。带料台在原位单独掉落，空台继续收进物质团。没有合适台体时只退料。

关闭方块掉落时，`Block.popResource` 不会生成带料台。若提前清槽，普通移除回调就拿不到待退的材料。因此在移除前就跳过暂存，由原回调退还输入。范围采收仍按过滤规则收集空台，普通拆台只退料。

八个目标共用[输入槽](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/common/menu/TierCraftInputSlot.java)。[按版本预处理](../architecture/2026-12-15-stonecutter-java.md)为两个 26.4 目标添加第五个参数 `Slot.Section.CONTAINER`，其余六端保留四参构造。Fabric 26.3 和 26.4 都在 `armorTest` 注册原生场景。

## Alternatives considered

整存方块实体最省字段映射，却会带入旧电平与待交付物。只保存非空栈可以节省空间，但丢弃槽号会破坏有序配方。查询战利品时直接清空库存能少一次交接，却会让预览改变世界状态。现代 NeoForge 的包装器还会返回列表副本，必须按格更新实际库存。

范围采收统一收进物质团最便于拾取，却会让带料台和普通材料一起进入可消耗的满团。单独掉落让玩家多捡一件，保住了材料与原台的对应关系。关闭方块掉落时直接跳过工作台也能保住输入，但会让范围工具留下原先能拆掉的工作台。绕过规则强制生成带料台则改变了原来的退料和收集行为。

## Consequences

创造模式放置通常保留手中物品，所以拒绝用无限材料能力放置带料台。可切回生存放置，取空材料后再作为普通台体使用。不同版本之间没有新增物品格式转换器，回退至未实现本功能的版本前应先取空所有随台携带的材料。第三方模组在战利品计算完成后取消或重写掉落仍可能改变最终结果。

[原生回归场景](../../../../shared/common/src/gameTest/java/committee/nova/mods/avaritia/gametest/TierCraftScenario.java)逐级验证旧网格回读、实际采收和使用物品放回、二次保存、重拆、无台体退料、同类异料、嵌套、旧菜单和空台配方。同时检查范围过滤、真实待发成品、带电恢复的电平和再次采收。关闭方块掉落后逐级对比普通和范围采收，检查每栈只退一次、仅范围工具收空台、目标过期不改槽，最后还原规则。另用两次空列表查询检查无台体时不会重复退料。以 `./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:runGameTestServer` 或 `./gradlew -Ptarget=fabric-26.4 -ParmorTests :fabric-26.4:runArmorTestServer` 运行。实际拾取、跨进程背包持久化及另一名玩家开窗需单独用双客户端复核。
