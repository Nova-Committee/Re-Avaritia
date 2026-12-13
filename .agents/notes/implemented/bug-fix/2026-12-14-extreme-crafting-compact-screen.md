# Agent Note: 低逻辑高度下完整显示终焉工作台

Status: implemented

## Problem

854×480 自动两倍和 1280×720 自动三倍都只有 240 个逻辑像素高。终焉工作台原图高 278，居中后上沿为 −19。标题移出屏幕，首行和快捷栏被裁切，快捷栏残留的几行像素仍会接收点击。只挪动背景会让鼠标操作与物品错位。

## Decision

[四级台屏幕](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/AbstractExtremeCraftScreen.java)每次初始化都按逻辑高度选择[布局](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/craft/ExtremeCraftLayout.java)。高度达到 278 时整张绘制原图，低于 278 时用同一张纹理的整像素切片组合出 306×212 面板。合成网格、箭头和结果区在左侧，背包按原槽序从左到右排成三列九行，快捷栏仍横排九格。右栏的底边兼容默认图的透明角和内置经典包的实心底框。

屏幕在父类初始化前写入真实尺寸和本地菜单的玩家槽坐标。Fabric 26.4 在父类初始化时创建槽位控件，这一步之后才改坐标会留下旧命中区。只有 82 到 117 号槽调整位置，槽对象、顺序、分区和服务端交易保持原样。六份屏幕适配各版绘制及外部点击签名。紧凑模式下，在旧面板范围内点击腾出的空白处，仍按面板内空白处理，避免把手持物扔到地上。

## Alternatives considered

整体缩小面板能保留背包九列，但非整数缩放会让像素边缘和文字模糊，还要为拖分、悬停和快捷键维持另一套命中换算。替换玩家槽能绕开坐标字段的只读限制，却会让已有的槽引用失效。调整全局界面倍率会改变所有菜单和 HUD，影响玩家的其他界面。

## Consequences

320×240 的逻辑区域可完整容纳两栏和全部 118 个槽。低高度时背包的空间顺序有变化，横向占用增加 72 像素。两个 1.20.1 目标已有可写槽坐标，其余目标按加载器开放 `Slot.x/y`，26 系另开放 `imageWidth/imageHeight`。访问修饰随加载器应用，只有四级台客户端执行这组布局写入。若修改原图的框线、间距或菜单顺序，应同时更新切片与[回归测试](../../../../shared/common/src/test/java/committee/nova/mods/avaritia/client/screen/craft/ExtremeCraftLayoutTest.java)。

[共享测试](../../../../gradle/shared-sources.gradle)逐格核对两套真实纹理的框线、重排以及高度反复越过 277 和 278 的恢复。客户端验收还需在保持开窗时调节尺寸，检查拖动、悬停、数字键、Shift、旧位置持物点击，并让另一名玩家同时观察网格与结果。采收、红石和多人预览由现有服务端逻辑负责，不在本次界面修复范围内。
