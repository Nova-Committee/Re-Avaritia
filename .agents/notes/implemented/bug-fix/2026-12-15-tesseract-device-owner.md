# Agent Note: 超立方体锁键显示设备主人

Status: implemented

## Problem

甲的超立方体可以绑定丙的频道。乙打开它时，八个目标的锁键都把乙的名字放进主人提示。物主和频道拥有者可以不同。设备处于公共状态时也没有理由把查看者当成物主。

## Decision

[锁键提示](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/client/screen/TesseractOwnerTooltip.java)只用开窗同步的设备 UUID。优先识别公共设备，个人设备在本机玩家或本连接玩家名单上核实 UUID 后才显示名称。缺少有效身份显示未知，查无可用名字则显示本地化的离线或未知和 UUID 前八位。各版本屏幕负责适配玩家档案的访问方法。

每次重建控件都建立新的绑定。容器刻重查本地玩家名单，显示内容变化时才替换提示。窗口关闭后没有后台查询和跨服缓存。设备主人仍以本次开窗数据为准，换设备时使用新窗口收到的主人。

## Alternatives considered

频道名和频道主人不能确认设备产权。按名单缺项断言离线会误判隐藏玩家。联网查询会引入额外请求和异步结果串窗的风险。给开窗包加名字会改变兼容要求。

## Consequences

[回归测试](../../../../shared/common/src/test/java/committee/nova/mods/avaritia/client/screen/TesseractOwnerTooltipTest.java)检查设备、查看者和频道主人分离，以及未知、公共、改名、换窗与重新上线。短标识只帮助辨认，无权参与权限判断。三个现代 NeoForge 目标同步维护语言生成器及对应资源。本次不改锁状态、菜单通信、交易和写回。
