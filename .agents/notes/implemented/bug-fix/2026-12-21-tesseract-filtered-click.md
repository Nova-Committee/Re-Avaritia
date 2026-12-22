# Agent Note: 超立方体按筛选后选中的资源操作

Status: implemented

## Problem

NeoForge 26.4 的超立方体中，首格放着 23 个金锭，下一格放着 13 个铁锭。输入 `iron` 后，方块实体已加载的客户端用空的服务端频道刷新列表。服务器直到关窗才收到筛选词。此时对空白首格按住 Shift 左击，两次都取出了金锭。等候六秒没有改变结果。

## Decision

[菜单](../../../../shared/neoforge/src/main/java-pipeline/committee/nova/mods/avaritia/common/menu/TesseractMenu.java)按玩家所在侧选择频道数据。客户端始终读取本连接收到的库存。每次实际编辑时，[界面](../../../../targets/neoforge-26.4/src/main/java/committee/nova/mods/avaritia/client/screen/TesseractScreen.java)立即刷新本地列表并发送已有的筛选包。已开窗口各自保留查询。设备只在服务端收到有效编辑时保存查询，其他查看者排序或关闭窗口不会写回旧词。

频道格通过[点击包](../../../../shared/neoforge/src/main/java-pipeline/committee/nova/mods/avaritia/common/net/channel/C2SChannelClickPack.java)携带窗口编号、可见格、按键、操作、资源类别以及所选物品或流体的完整组件。服务端核对当前窗口、设备、距离、权限、频道绑定、可操作行、视图和现存资源。数量由真实库存和原有操作决定。即使其他人已经取完目标，点击也不会作用于补到原位置的另一种物品。空格只允许存入服务端光标已有物品。背包、合成格和结果格继续走原版点击。

## Alternatives considered

只把筛选包提前到输入时可以复用格号协议，但专服与客户端的本地化名称可能不同，两人取物也会改变排序。只发送注册名能减少数据量，却无法区分同类物品的组件。保留完整资源身份后，筛选和排序只决定玩家看见的内容，无须专服模拟玩家的语言环境。

## Consequences

[26.4 迁移](../architecture/2026-12-21-neoforge-26-4.md)新增一个必需的客户端到服务端包，试验版与修复版需要成套替换。已有显式按槽取指定数量的兼容包保留原义，原生屏幕不发送它。编辑查询会增加短消息，点击带组件的物品会增加报文大小。存档、频道增量、设备锁、无尽箱以及其他目标保持原契约。

[回归用例](../../../../shared/neoforge/src/gameTest/java-pipeline/committee/nova/mods/avaritia/gametest/InfinityChestGameTests.java)由[并列维护的两个目标](../architecture/2026-12-22-neoforge-26-3.md)共用。用 `:neoforge-26.3:runGameTestServer` 和 `:neoforge-26.4:runGameTestServer` 检查已加载方块、查询不一致、空格、过期选择、组件、错窗和失权。客户端另用两名玩家，在输入后立即点击与延迟点击两种时序下核对图标、库存及旁观者剩余物品。清空查询后再核对未筛选顺序和无尽箱对照。
