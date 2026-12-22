# Agent Note: 超立方体按设备当前锁状态决定能否切换频道

Status: implemented

## Problem

两名玩家打开同一台设备，主人改变锁状态后，[仓页的频道按钮](../../../../targets/fabric-26.4/src/main/java/committee/nova/mods/avaritia/common/menu/TesseractMenu.java)仍按打开时的锁值判断。旧窗可以进入新窗打不开的选择页，也可能在解锁后仍然无法进入。若访客先进入选择页，主人随后上锁，访客还能确认改绑。

## Decision

Fabric 26.4、26.3、1.20.1 和 Forge 1.20.1 在进入选择页时读本机方块实体的锁值，便携终端继续使用菜单值。四版在实际修改绑定前再次读取锁值。已绑定的设备上锁时保留原绑定和当前选择页，解锁后须再次确认。[方块交互](../../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/common/block/chest/TesseractBlock.java)允许未绑定设备直接初配，[确认路径](../../../../shared/fabric/src/main/java-components/committee/nova/mods/avaritia/common/menu/TesseractChannelMenu.java)保留这个例外。

## Alternatives considered

只更新锁图标不能覆盖进入选择页后再次上锁的情况。把锁检查放入所有菜单的有效性判断会额外改变仓页存取和关闭行为。NeoForge 1.21.1 已在设备访问和确认前核对操作人，其余三个 NeoForge 目标已按当前设备权限判断，保留各自规则。

## Consequences

拒绝改绑时不自动关闭、重开或排队重试，不改变频道内容、便携设置、返回和关窗写回。原生[回归用例](../../../../targets/fabric-26.4/src/armorTest/java/committee/nova/mods/avaritia/gametest/ChannelGenerationGameTests.java)在同一个方块上覆盖初配、锁中开窗后解锁、选择页中途上锁、解锁重试和未锁开窗后上锁。多人还需以同时新开窗为对照，核本人、公共与同频道异设备，停服冷读设备绑定和两个频道的库存。
