# Agent Note: 无尽桶选中行和悬浮提示共用无参短标签

Status: implemented

## Problem

八个目标的 `InfinityBucketScreen` 都用无参 `Component.translatable` 构造 `gui.avaritia.infinity_bucket.selected`。生物或流体的名称已单独绘制。选中行在注册名或水量后追加这个标签，悬浮提示用黄色单列它。带占位符的译文在两处都会直接显示 `%s`。

NeoForge 1.21.11、26.1.2、26.3 的 `addInfinityBucketTranslations` 先写入带参数的五种译文，`addPortableUiTranslations` 又将同一键覆盖成两种带参文本。Fabric 26.3 和 26.4 的简中静态资源也含占位符。

## Decision

由 `addInfinityBucketTranslations` 单独写入五语种短标签，移除后续同键写入。英文用 `Selected`，简中用「已选中」，繁中用「已選中」，日文用「選択中」，乌克兰语用 `Вибрано`。运行三版 `runClientData` 后按已跟踪文件的键序写回目标值。Fabric 两版只改简中。保留独立的物品提示键、所有其他参数化译文和原有菜单逻辑。

## Alternatives considered

向标签传入当前名称能填满模板，但会在已有名称旁再次显示名称。只改生成文件的差异最小，下次生成就会恢复旧值。只去掉后一次写入仍会留下前一组带参数译文。

## Consequences

NeoForge 测试检查构造完成后的五种译文，Fabric 测试读取运行类路径上的简中资源。发布前对照生成物和包内资源，要求每个受影响文件仅此键改变。两轮生成结果逐字节相同，生成器与仓库的历史键序差异独立核对。真实客户端分别查看水量和热带鱼，悬浮到熔岩和鳕鱼时短标签不出现。

既有说明中没有同一选中键或生成流程的决定。此项不处理其他提示语的长度、布局及分页输入。
