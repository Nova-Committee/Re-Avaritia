# Agent Note: 分级工作台在原菜单中编辑自动进料规则

Status: implemented

## Problem

[#493](https://github.com/Nova-Committee/Re-Avaritia/issues/493) 需要让玩家按材料格设置进料。玩家可能正拿着物品，另一名玩家也可能同时使用这张工作台。若配置页还能操作原槽，点击规则、按快捷键或返回时松手都可能改变实物。320×240 下的[紧凑终焉台](../bug-fix/2026-12-14-extreme-crafting-compact-screen.md)宽 306，两侧各剩 7 像素，放不下 20 像素宽的标签。

首版左签和压缩机的图标相同，容易让人以为进料也要分面配置。常用的限一件需要先记摆法，再从十二个按钮中找到批量限量。右栏说明和空格标记还会遮住摆法的轮廓。

## Decision

[四档工作台](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/AbstractTierCraftScreen.java)在初始化和容器更新时读取升级状态。无尽升级组件解锁后，[左签](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedTab.java)才出现。[独立图标](../../../../shared/common/src/main/resources/assets/avaritia/textures/gui/machine/tier_feed_tab.png)画出向槽口落下的箭头。两列对应关和开，两行对应普通和悬停，每块 20×24，开启时下缘亮起。JEI 及接入 EMI 的目标通过 `GuiElementAccess` 读取范围。紧凑台左侧不足 20 像素时，标签移至快捷栏首格左侧。

[设置页](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedScreen.java)用普通 `Screen` 替换当前画面，保留工作台屏幕对象和玩家的同一个菜单。设置页没有容器槽控件。玩家死亡或失去工作台时退出失效菜单，若玩家已有新菜单则不关闭新菜单。版本签名差异放在 [Stonecutter 公共源码](../architecture/2026-12-15-stonecutter-java.md)。

[网格](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedLayout.java)按 3、5、7、9 格居中，每格 18 像素。常态只显示返回、开关、套用摆法 ×1 和更多。初次进入不选格。未配置时，菜单第 1 格起的实物以浅色预览，跳过第 0 格结果，不画堆叠数。已有规则时从菜单读取过滤物品、正上限和禁入角标。无材料时两种套用均不可点，按下时再读一次菜单。

首次套用只发[动作 94](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedAction.java)，由服务端一次记住实物种类、禁入空位、限一件并启用规则。更多容纳原来的不限量套用、可用格各限一件和清除，沿用 83、84 和 85。清除关闭规则，保留升级和材料。选格会收起更多并就地显示减、数量、加、限一、自由和禁入，按住 Shift 时步长为八。每次单格操作先发送本窗口的选择号，再发 86 到 92 的动作号。选择只使用一次。升级、分料、存档和权限见[外部进料布局](2026-12-19-tier-table-feed.md)。

已有规则时两种套用均需确认，清除也需确认。底栏扩至与终焉台等宽，网格位置不变。确认勾占底栏偏移 158 到 175，三个入口最右只到 155。同点再按只会取消或点中空白。确认时焦点先落在取消。若已同步的过滤物品、上限或开关发生变化，确认勾失效。套用还检查材料种类。仅堆叠数量变化不影响记忆的摆法。Esc 逐层取消确认、收起工具、返回工作台。返回箭头在确认中取消，其他时候直接回工作台并保留选格。

[按压状态](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedInput.java)随工作台窗口保留。原槽的拖动或键盘选取结束前不能打开设置。设置页按下后返回，合成页吞掉这次拖动、重复按键和松开。26.4 的容器在子控件处理输入后仍可能执行物品操作，左签在分派给容器之前截获按下。切换底栏时等本次输入分派结束再重建可见控件，避免焦点指回已移除的按钮。回车、小键盘回车和空格须松开后才能再次触发。

## Alternatives considered

宽屏并排显示材料与规则方便对照，但窄屏仍需单独一页，还要维护两套焦点边界。在合成页覆盖面板要逐条阻断容器快捷键、原生槽和配方查看器的旧热区。另开服务端菜单会引入关闭原菜单、结算持物和重建槽位的过程。

连发 83 和 84 会让外部物流有机会在限量前看到不限量的规则。用大半行宽的按钮确认替换会与终焉台原套用区重叠 58 像素，双击能直接覆盖自定义上限。固定右端的小勾能同时避开四档的三个入口。

## Consequences

玩家配置规则时可以保留原台和持物。调整实物布局需返回合成页。确认保护只覆盖本窗口已收到的状态，两名玩家同时提交时仍由服务端处理。旧服务端不支持 94，整合时须同步带入服务端改动并保留对 93 的拒绝。

按[构建说明](../../../../docs/building_CN.md)对八个目标运行界面用例，单目标示例为 `./gradlew -Ptarget=neoforge-1.21.1 :neoforge-1.21.1:test --tests '*TierFeed*Test'`。[布局用例](../../../../shared/common/src/test/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedLayoutTest.java)覆盖四档逐格边界、不同底栏的命中、确认错位、图标和窄窗避让。[输入用例](../../../../shared/common/src/test/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedInputTest.java)覆盖首次单发、空台、单次选格、长按及跨页松手。语言用例检查中英文资源、升级组件提示和三个现代 NeoForge 目标的生成结果。

双客户端需分别选首格和末格，核对选框独立、规则共享、原窗解锁、持物往返和拆台退场。把终焉台中心格上限改为 8，在 320×240 的 (200,216) 同点双击应仍为 8，另点 (239,216) 才可改为 1。还要在一端等待确认时由另一端修改规则，检查旧确认失效。默认包和经典包均需检查 320×240、427×240、277 与 278 高度切换。安装配方查看器时应单独确认左签避让、设置页内的原配方热区和快捷键无效，以及返回后恢复操作。
