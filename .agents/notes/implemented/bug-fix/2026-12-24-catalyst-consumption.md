# Agent Note: 合成无尽催化剂时消耗奇点

Status: implemented

## Problem

Forge 和 Fabric 1.20.1 的默认配方会在工作台扣料后把每种奇点写回原槽。只需补齐七种普通材料就能反复合成。查看器也沿用了这条错误规则。

## Decision

[无尽催化剂配方](../../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/common/crafting/recipe/InfinityCatalystCraftRecipe.java)继续依照当前启用的奇点逐种匹配，余物沿用普通无序配方。每次成功合成，每个参与格消耗一件。永恒路线消耗一颗永恒奇点。JEI 和 EMI 共用各自的无序配方展示。

[特殊有序配方](../../../../shared/compat/src/main/java-nbt/committee/nova/mods/avaritia/common/crafting/recipe/NoConsumeCatalystShapedRecipe.java)明确要求保留作为输入的催化剂。远古残骸配方保留一个，复制升级模板保留八个。普通配方中的催化剂照常扣除。[分级台材料动作](../feature/2026-12-18-tier-ingredient-actions.md)仍由对应的配方解析器处理。

[Forge 的 CraftTweaker 入口](../../../../targets/forge-1.20.1/src/main/java/committee/nova/mods/avaritia/init/compat/crafttweaker/CraftingTable.java)只对脚本声明的材料调用余物转换。默认组和自定义组在匹配成功后都要填好父类配料表。专服可能从未查询过配料，这时即使自定义组已经匹配成功，空表也会让父类跳过脚本的 `.reuse()`。默认组自动追加的奇点没有脚本参数，拿它们的索引读取脚本数组会越界。测试要对比首次结算与查询配料后的结算，并把复用材料和消耗材料反序放入不相邻的槽。

## Alternatives considered

延续旧行为并在物品提示中标出返还，可以维持老存档的自动化成本，但同一套奇点会一直重复使用。清空所有余物还会吞掉自定义配方中本应留下的空桶。

## Consequences

旧生产线需要按产量补充奇点。现有库存不用迁移，配方格式和同步字段不变。[原生测试](../../../../shared/compat/src/gameTest/java-nbt/committee/nova/mods/avaritia/gametest/CatalystRemainderChecks.java)用水桶和两份已注册的奇点验证余物只有一个空桶。核对实机时还要比较手动取件与红石结算前后的原槽、背包和掉落，检查单份与连续合成。
