# Agent Note: 按目标选择共享实现并统一预处理 Java 主源

Status: implemented

## Problem

八个目标原来分开维护根模板、普通公共类、加载器实现和多个版本组合。[原预处理入口](2026-12-15-stonecutter-java.md)只处理根模板。即使两份实现只差一个包名，也常常需要复制整个类。目标本地的同名文件还会让默认生成任务静默跳过模板。

## Decision

[目标清单](../../../../gradle/targets.tsv)给出加载器和接口组合。[主源规则](../../../../gradle/shared-java.gradle)先按根和少数例外文件决定实现归属，再由[共享源脚本](../../../../gradle/shared-sources.gradle)同步到各自构建目录。所有共享 Java 主源使用同一套 Stonecutter 处理流程。[普通接口](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/api/iface/IFilterItem.java)只有一份。[黑洞插值](../../../../shared/common/src/main/java/committee/nova/mods/avaritia/init/mixins/BlackHoleDisplayAccess.java)只在两处注解选择游戏版本。

Stonecutter 0.9.5 仅将实际发生转换的文件写入缓存。生成任务先取缓存结果，再从当前目标的输入补上其余文件。编译、源码包和 IDE 都读取生成目录与目标本地根。校验拒绝来源重复、本地遮蔽、例外规则歧义、陈旧结果和直接编译根内的条件指令。测试与资源继续单独选取。NeoForge 的源码断言读取目标声明的整棵 Java 树，包括未编译的可选联动。测试副本过滤注释，避免未启用的分支满足断言。

可选 Mixin 在加载前按模组列表与运行侧选择。[加载插件](../../../../shared/compat/src/main/java-forge/committee/nova/mods/avaritia/init/AvaritiaMixinPlugin.java)在 Mixin 包外，只读取已安装依赖的字节码。AE2 的能力注册、访问器、写入报价与枚举共用同一个判定，防止只开启部分存储操作。[JEI 和 Jade 的提示去重](../../../../shared/neoforge/src/main/java-transfer/committee/nova/mods/avaritia/init/JeiMixinTargets.java)只在客户端两者同装时检查签名。缺少依赖直接跳过，已装但签名不匹配时记录对应成员，保留其他功能。升级时要复核方法描述符、注入点数量及侧别。单靠目标类存在无法保证注入方法还在，每次展示提示再反射也晚于 Mixin 校验。

Forge 1.20.1 的无尽箱只存物品与普通标签。[存取入口](../../../../shared/compat/src/main/java-forge/committee/nova/mods/avaritia/init/compat/ae2/AvaritiaMEStorage.java)先排除携带 ForgeCaps 的键，再用新旧 AE2 共有的 `toStack()` 转换一次，按箱子实际保存的标签核对身份。转换可能把无标签的工具变为带 `Damage:0` 的栈。只比较输入键本身会允许不同键访问同一库存，模拟和实际操作都必须在接触库存前拒绝这种转换。频道仍按注册名处理，其他两个 AE2 目标使用各自的组件或资源键。

Fabric 1.20.1 允许只装 Loader。[轮盘键](../../../../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/init/mixins/ClientOptionsMixin.java)随原有三个按键一起加入原版选项，读取配置时四键均可改绑。另走可选按键模块会在缺装时阻止客户端启动，双路径还会重复登记。[有主黑洞](../../../../targets/fabric-1.20.1/src/main/java/committee/nova/mods/avaritia/common/entity/GapingVoidEntity.java)先要求归属玩家在线并通过原版交互检查，仅在交互事件模块存在时加载事件桥。已装模块的否决继续生效，事件异常不得视为授权。Fabric 26.x 仍依赖完整 API。

[统一清单](../../../../gradle/mixins.gradle)按目标生成生产资源。一个配置只能指定一个 Mixin 包根，因此把原两套入口的注入类集中到 `init.mixins`，保持加载插件、事件和业务类在外。运行和归档都使用生成资源。黑洞和 GiveDisplay 按原顺序并入，NeoForge 26.1.2 先前动态追加的 AE2 项排在静态项之后。Fabric 的[测试配置](../../../../shared/fabric/src/gameTest/resources/avaritia.gametest.mixins.json)只加入 `gameTest`，26.x 的原生场景仍归 `armorTest`。维护者应同时校对目标选源和侧别，`verifyMixins` 比较编译类、配置内容及实际装包声明。

插件筛选和名称转换分别决定。Forge 与 Fabric 1.20.1 各自生成并打包实际映射，构建检查声明、文件及命名空间。其余目标开发和发行使用相同名称。NeoForge 保留插件用于选择可选注入，移除指向不存在文件的声明，避免加载器在每次启动时警告。空文件不能证明名称转换正确。

## Alternatives considered

把包根扩大到整个业务包会让普通类进入 Mixin 的保留范围。只排除未声明的 JSON 可以减少归档条目，仍需同步多个加载入口和插件动态列表。按磁盘文件自动发现类还会把空壳和错误侧别带回产品。

保留根目录与公共目录两份原件会让维护者修改错误的副本。直接把所有共享目录传给编译器会绕过条件处理，也会同时载入多个存档或渲染实现。把所有平台差异塞进整类分支会让每次升级都要通读大量无关代码。为每种接口组合添加目录又会让只涉及一两个类的组合不断增加。现有根只划分主要接口代际，范围特殊的文件在对应根旁显式登记。

## Consequences

迁入一个类时需要同时核对新旧源集和保留的可选联动。增加目标时须复查清单、主源规则和分支覆盖。模板注释会改变调试行号，Java 17 模式匹配产生的局部临时变量名也可能随源码偏移改变。排查栈帧应使用[构建说明](../../../../docs/building_CN.md)所列的生成文件。

验证时逐目标比较编译路径、有效代码、归档条目、公开签名、Mixin 映射和资源，再运行根构建及各目标的游戏测试。增量修改、移除模板和复原后都要检查输出。把同路径文件放回目标本地或在直接编译文件中写入预处理条件，直接执行编译和打包任务应明确失败。

后续[并列维护 NeoForge 26.3 和 26.4](2026-12-22-neoforge-26-3.md)，按渲染与槽位接口分别选择源文件。
