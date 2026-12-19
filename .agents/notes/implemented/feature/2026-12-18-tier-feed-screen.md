# Agent Note: 分级工作台在原菜单中编辑自动进料规则

Status: implemented

## Problem

[#493](https://github.com/Nova-Committee/Re-Avaritia/issues/493) 需要让玩家按材料格设置进料。玩家可能正拿着物品，另一名玩家也可能同时使用这张工作台。若配置页还能操作原槽，点击规则、按快捷键或返回时松手都可能改变实物。320×240 下的[紧凑终焉台](../bug-fix/2026-12-14-extreme-crafting-compact-screen.md)宽 306，两侧各剩 7 像素，放不下压缩机的 20 像素宽标签。

## Decision

[四档工作台](../../../../src/main/java/committee/nova/mods/avaritia/client/screen/craft/AbstractTierCraftScreen.java)在初始化和容器更新时读取升级状态。无尽升级组件解锁后，[左签](../../../../src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedTab.java)才出现。它复用压缩机的普通和悬停图块，开启规则时显示青色短线，悬停和键盘焦点提供文字状态。JEI 及接入 EMI 的目标通过已有的 `GuiElementAccess` 读取标签范围。紧凑台左侧边距不足 20 时，标签放在屏幕左缘、快捷栏首格左侧。此处和网格、配方箭头、玩家物品栏都不相交。

[设置页](../../../../src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedScreen.java)用普通 `Screen` 替换当前画面，保留工作台屏幕对象和玩家的同一个菜单。设置页没有容器槽控件，原合成页的配方箭头也只注册在四个合成屏幕类上。有效菜单的 Esc 和返回按钮恢复原画面。失去工作台或玩家死亡时退出失效菜单，若玩家已有新菜单则不调用原菜单的关闭操作。

每个窗口各自保存选择号。点击格子和方向键只移动选框。每次[单格操作](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedAction.java)先发送从零起算的选择号，再发送动作号。服务端一次请求就会用掉前一次选择。显示的过滤物品、数量和规则开关均取自菜单。关闭规则恢复该平台原有进料方式，清除规则保留升级和材料。升级、分料、存档和权限见[外部进料布局](2026-12-19-tier-table-feed.md)。

[按压状态](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedInput.java)随工作台窗口保留。原槽的拖动或键盘选取结束前不能打开设置。设置页按下后返回，合成页吞掉这次拖动、重复按键和松开。26.4 的容器在子控件处理输入后仍可能执行物品操作，左签在分派给容器之前截获按下。版本签名差异放在 [Stonecutter 根源码](../architecture/2026-12-15-stonecutter-java.md)，[坐标和命中](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedLayout.java)共用一份实现。

## Alternatives considered

宽屏并排显示材料与规则方便对照，但窄屏仍需单独一页，还要维护两套焦点边界。结果格上方的文字按钮能常显开关状态，但会占用合成页内部空间。左签沿用已有的机器设置入口习惯，也让未升级的工作台保持原貌。

直接在合成页覆盖一层面板可以少做一次控件重建，却要逐条阻断容器快捷键、原生槽控件和配方查看器的旧热区。另开服务端菜单可以隔离这些输入，但会引入关闭原菜单、结算持物和重建槽位的过程。

## Consequences

玩家配置规则时可以保留原台和持物。要调整实物布局，需返回合成页。新版本更改屏幕切换或容器移除逻辑时，需重新确认切页不结算持物，返回后监听器和真实槽位正确恢复。

按[构建说明](../../../../docs/building_CN.md)对八个目标运行界面用例，单目标示例为 `./gradlew -Ptarget=neoforge-1.21.11 :neoforge-1.21.11:test --tests '*TierFeed*Test'`。[布局用例](../../../../shared/common/src/test/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedLayoutTest.java)覆盖四种网格和窄窗避让，[输入用例](../../../../shared/common/src/test/java/committee/nova/mods/avaritia/client/screen/craft/TierFeedInputTest.java)覆盖单次选格及跨页松手。语言用例检查中英文资源、升级组件提示和三个现代 NeoForge 目标的生成结果。

上述用例无法确认游戏中的菜单生命周期和第三方焦点。双客户端需分别选首格和末格，核对选框独立、规则共享、原窗解锁、持物往返、拆台退场。默认包和经典包均需检查 320×240、427×240、277 与 278 高度切换。安装配方查看器时应单独确认左签避让、设置页内的原配方热区和快捷键无效，以及返回后恢复操作。
