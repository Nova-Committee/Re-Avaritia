# Agent Note: 终焉工作台紧凑布局的边框取样

Status: implemented

## Problem

[低高度布局](2026-12-14-extreme-crafting-compact-screen.md)把原图九列裁成右侧三列背包。默认图的第 172 列同时画了上方标题右端和中间合成箭头的左缘。在 854×480、界面倍率 2 时，右栏 x=724、725 会在 y=206–209 和 234–241 出现六个逻辑像素的黑白灰残点。两个 1.20.1 目标和 NeoForge 1.21.1 的模型、动画和界面原图相同。现场证据能确认共用切片的错误，无法据此推断某一版方块画错。

## Decision

[共享绘制](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/ExtremeCraftLayout.java)仅在标题的前 17 行保留第 172 列。槽位旁改取对侧相同的内边距。快捷栏上缘前三行只盖住原背包标题，让两侧竖框从原接缝开始。右栏底边取快捷栏底部两端，叠加原图最外两端保留经典包的倒角，避免把侧面装饰和竖向亮边带进底框。

## Alternatives considered

整列缩短会截掉标题末端。单改 NeoForge 资源会保留两个 1.20.1 目标的同一缺陷。直接覆盖灰色矩形还会让启用其他配色的玩家看到固定颜色的边线。

## Consequences

全高路径及真实合成箭头保持原样，118 个槽的坐标、命中与服务器菜单没有改动。[布局测试](../../../../shared/common/src/test/java/committee/nova/mods/avaritia/client/screen/craft/ExtremeCraftLayoutTest.java)在两套真实图集上检查完整标题右端、整列内边、快捷栏两处接缝和连续底框。原实现首次失败位于内边第 72 个偏移，即原图第 89 行。外部资源包若改变槽位间距或图集分区仍需单独适配。
