# Agent Note: 无尽桶列表悬浮说明随窗口宽度折行

Status: implemented

## 问题

在 Fabric 26.4 的 1280×720 窗口、界面缩放 2 下，英文操作说明比整个视口还宽。悬浮框即使挪到左边缘，流体页取放容器的末句仍会被裁掉。Fabric 1.20.1 和 26.3 也把每个组件直接作为一行提交。

## 决定

三个 Fabric 目标只在[悬浮行绘制](../../../../targets/fabric-26.4/src/main/java/committee/nova/mods/avaritia/client/screen/InfinityBucketScreen.java)时，用当前字体拆分已选或未选组件列表，再交给原版定位。视口半宽减去指针偏移 12 和边框 4，至少留 1 个逻辑像素。光标左右总有一边能容纳这份内容，沿同一行移动不会反复改变行数。缓存继续保存原始组件，窗口缩放和语言切换后按当前字体重新排版。

## 备选方案

缩短翻译容易丢掉操作条件。只给英文断句无法兼顾窄窗和自定义字体。修改全局提示会影响其他物品，也可能重复 Forge 1.20.1 和 NeoForge 1.21.1 已有的换行。

## 影响与验证

仅悬浮到有效条目时拆行。[回归测试](../../../../shared/fabric/src/test/java-components/committee/nova/mods/avaritia/client/screen/InfinityBucketTooltipTest.java)用可重复的字符宽度验证多尺寸、文字顺序与颜色。26.4 双客户端实测英文正文能在两档视口内显示，宽窗三行、窄窗五行，选中标识和存量保持。空列表另走列表裁剪内的绘制，既有英文底行裁切需单独处理。
