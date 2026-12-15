# Agent Note: 时序僭越之钟跟随世界当前刻的步进决定

Status: implemented

## Problem

管理命令冻结世界后，[Fabric 的世界末尾回调](../../../../shared/fabric/src/main/java-26.3-26.4/committee/nova/mods/avaritia/init/mixins/DimensionServerLevelMixin.java)和 NeoForge 的世界后置事件仍然触发。原版方块实体已暂停，时钟却继续执行额外刻和催熟。若冻结时世界时间恰好是五的倍数，原有反馈也会在同一刻反复发送。

## Decision

[Fabric 加速入口](../../../../shared/fabric/src/main/java-26.3-26.4/committee/nova/mods/avaritia/common/item/misc/InfinityClockItem.java)和 [NeoForge 加速入口](../../../../targets/neoforge-1.21.1/src/main/java/committee/nova/mods/avaritia/init/handler/InfinityClockHandler.java)在读绑定表之前，检查当前世界的 `tickRateManager().runsNormally()`。Fabric 26.3、26.4 和四个 NeoForge 目标使用各自已有的服务端入口。Fabric 和 Forge 1.20.1 不含原版世界冻结机制，保持原样。

## Alternatives considered

只查 `isFrozen()` 会吞掉管理员指定的单步。世界开始步进时先决定当前刻能否执行，再减少剩余步数，所以最后一步的剩余值已经是零。比较时间戳会在维度之间引入额外状态，也无法直接反映服务器对本刻的决定。

## Consequences

冻结期间保留绑定，不访问目标，不额外催熟或发粒子。单步及恢复后照常处理已载入的目标，沿用先前的倍率、粒子节奏和未载入区块处理。玩家仍可主动解除绑定。复核时分别冻结在世界时间除五余零和余一的刻，比较普通收集器和四倍绑定收集器，再单步、恢复、解绑。每个实际运行的世界刻应分别推进一次和五次，解绑后均推进一次。冻结后重新种下的小麦应保持初始年龄，直至世界获准步进。
