# Agent Note: 让小窗超立方体数量保留完整笔画

Status: implemented

## Problem

[整面板等比缩放](2026-12-15-fabric-tesseract-panel.md)后，854×480、GUI 二倍下的面板倍率为 240/281。原来半大的数量字每笔只剩约 0.854 个物理像素。三版 Fabric 的同一份 1,207 mB 水移到第七或第八列时，小数点消失，`1.20` 看起来像 `120`。第一个格子还能看到点。1.20.1 的悬浮又只给出了水桶名。

## Decision

[数量布局](../../../../shared/fabric/src/main/java/committee/nova/mods/avaritia/client/screen/TesseractCount.java)结合帧缓冲宽高、界面逻辑宽高和面板实际倍率，给每一笔至少一个物理像素。正常大窗仍用原字体、原倍率和原位置。字宽超过图标时，使用三列五行的紧凑字形，每字留一列间隙，必要时在本格内折成两行。图标之间的分隔线留空。只有数量字使用此规则，槽位置、输入映射和全局界面倍率都不变。

[1.20.1 的悬浮](../../../../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/client/screen/TesseractScreen.java)按当前可见条目的类别和标识读回频道长整型，显示精确数目和适用单位。物品保留原有提示，流体不再从占位桶推断名称或数量。沿用原有过滤、排序、缩写和交易逻辑。

## Alternatives considered

只移动个别列的小数点随窗口取整仍会复发，给数量字统一放大则可能让 `999mB` 压住前一格。缩短或裁掉尾部可能丢失单位。改变全局缩放会影响其他界面。

## Consequences

窄格长数占用本格更多图标面积。[测试](../../../../shared/fabric/src/test/java/committee/nova/mods/avaritia/client/screen/TesseractCountTest.java)检查奇数分辨率、分隔线、紧凑字形区分度、负号、小数点及缩写的全部笔画。真实原帧还要与正常窗口的同一数量比对，逐列确认小数点和邻格点击。负号只作为绘制输入测试，合法频道库存保持非负。
