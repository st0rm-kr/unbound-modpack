# U33D 设施管理

适用 Unbound Integration，Minecraft 1.21.1，NeoForge 21.1.268，Java 21。沿用 [U33D 物理入口](U33D.md) 和 [U33C 工程目录](U33C-access.md)。当前模块没有可查询的 Git 提交或匹配的本地快照，无法独立比对委派标识 `5a3a886b`。起点为工作区现有 U33D 源码，原模块构建记录和改动前 JAR 的 SHA-256 均为 `f4db33e69540185b0ba81bccbac96044955a70ad06dfc35a64ca75c46d8e3f84`。

## 玩家操作

1. 右键星际工业终端，在「工程」中选择一条现有设施。也可以右键完整的全息指挥中心，点天体，再点已占用的轨道或专用位。中心的「目录」和「星图」共用详情、选择和回执。保持同维度，距入口中心不超过 8 格。
2. 在详情下方点「管理」。即使该设施当前没有启动、暂停或升级动作，也可以查询。预览、太阳帆组装站、轨道工程发射平台、太空电梯、恒星能源接收设备以及命令打开的兼容目录均无管理按钮。
3. 按服务端实际返回的分组查看撤单退款、迁移、拆除或其他操作。仅一个分组时直达目标列表。滚轮逐页浏览，也可点「前十页」「后十页」。悬停可读完整名称和后果。管理中暂停周期刷新。
4. 选择目标，核对原设施名称、天体、位置、完整 UUID、操作、目的地和后果。长文本须下翻至末尾才可点「确认执行」。未提供后果的选项只能查看。「取消」或 Esc 退回上一级，退出选项页会刷新并撤销旧票。F5 放弃选择并只读刷新。关闭界面会关闭会话。
5. 提交后读取回执。迁移后如同一 UUID 仍存在，转到新位置。撤单或拆除后若该 UUID 已消失，取消选择。条件过期时重新打开管理核对。回执异常或等待超过 200 客户端 tick 时，先关闭重开并核对真实结果，避免重复操作。

满轨天体只收起普通轨道中候选和动作均为空的建设预览，组标题提示「无可选轨」。原始行、实际设施、地面设备和专用位置保留。仅有有效且未过期的在建普通轨道采样时才提示按需现场绑定发射平台。戴森球、计算机、已建项目不显示该提示。

## 接口与权限

- 独立可选类 `dev.modmind.unbound_megastructures.EngineeringActions`，方法为 `public static String exchange(net.minecraft.server.level.ServerPlayer player, String request)`。只在原公共工程物理会话中按需解析。类缺失、无选项、异常或格式错误均不移除原目录、专网或兼容命令。未增加运行依赖。
- [协议校验](../src/main/java/dev/modmind/unbound_integration/ActionProtocol.java)仅从服务端有效 v1 行构造 `v=1, op=list, id, revision`。提交仅改为 `op=commit` 并添加所选 `token`。请求最多 1 KiB。响应仅接受 `v,ok,message,id,revision,choices`，逐字比对小写 UUID 和原修订。提交回执和失败响应必须为空选项。重复键、额外字段、类型错误、控制码、命令及可识别的私有标识会使整份响应失效。异常内容不转发。自由文本的语义脱敏仍由提供方负责。
- 响应按 UTF-8 限 512 KiB，最多 2,048 项。令牌唯一，匹配 `[A-Za-z0-9_-]{1,96}`。分组、标签、后果和回执分别限 24、72、160、160 个 Unicode 码点。提供方须保证同一玩家、设施、修订和条件下令牌稳定，查询无副作用。
- [网络](../src/main/java/dev/modmind/unbound_integration/ActionNetwork.java)使用独立通道 `u33d.actions.1`。客户端上行只有当前会话 UUID、序号、随机票据、查询或确认标志和序号索引。没有命令、业务动作名、设施标识、令牌、坐标、玩家、工程、付款人或库存输入。下行只投影公开回执和有序展示文字，令牌留在服务端。每片最多 24 KiB，最多 22 片，合计仍限 512 KiB。按当前连接和更新后的目录票据拼装，拒绝断片、越界、交错和重放。
- [入口](../src/main/java/dev/modmind/unbound_integration/EngineeringAccess.java)复核主线程、在线玩家实例、连接、活跃会话和方块结构。沿用会话的 4 tick 冷却与单条待处理请求、6,000 tick 空闲过期、登出、资源重载、拆除、超距和替换清理。专网继续单独鉴权。旧 v1 和详情 v2 的字段、包及入口不变。
- [管理会话](../src/main/java/dev/modmind/unbound_integration/ActionSession.java)按当前目录索引定位真实行。先复读 v1，再查询选项。确认时先消费本帧授权，重新核验 v1、重新查询，逐项比对令牌、分组、标签和后果，再复读 v1 并复核物理入口。选项换序不影响目标。任何其他目录请求也会撤销旧授权。只调用一次提交，之后只读刷新 v1，随同一票据更新 v2 和回执。服务端未返回有效 v1 时，清空详情。最终权限、占轨、实际退款与拆除结算归 Mega。模块不模拟结算，不转发玩家命令，不触碰奖励和接收授权。

## 托管验证回执

2026-12-15 北京时间 15:11，托管构建 `3fea16d7-403f-45ed-88ae-dea59884250f` 成功，退出码 0。[交付 JAR](../build/libs/unbound_integration-0.1.0.jar) 的 SHA-256 为 `c7b3908d1eb1bb1660f71bd36dbc5f3f0ed2e5d23b64fc0807c2b986ffd8753c`。

| 回执 | 实际执行范围 |
| --- | --- |
| [管理专项 85 项](../build/reports/u33d/actions.txt) | 合成响应进入生产解析器、原会话和网络编解码。覆盖 512 KiB、2,048 项 17 片、非法第 23 片、跨帧、选项改变、撤销、重复、异常、无反射类、无选项、关页和两类物理入口。 |
| [U33D 81 项](../build/reports/u33d/regression.txt) | 目录、投影、拾取与布局逻辑。768×432、384×216、320×180 三档检查分组原序、末项、取消、分页和按钮宽度。六条无效预览收起，所有真实行保留。 |
| [隔离 GameTest](../build/reports/u33d/gametest.txt) | 15:11:27，NeoForge 真服务端 1/1 通过。新建独立世界，用两个嵌入连接的模拟 ServerPlayer 实际右键方块。用测试源中的模拟 v1 和管理方法替代远端提供方。终端与成型中心各成功提交一次，核对操作者。跨人、重放、8.01 格、拆边件、重载、登出均未增加提交次数。 |
| [包内容和校验值](../build/reports/u33d/actions-package.txt) | 核对管理、星图、专网、奖励类及两个入口资源。无 GameTest、回归类、测试结构或 Mega 类。 |

同次构建通过 [U33C 133 项](../build/reports/u33c/regression.txt)、[U20 117 项](../build/reports/u20/regression.txt)、[U22 172 项](../build/reports/u22/regression.txt) 以及原有其他检查。GameTest 原始[托管日志](../.modmind/builds/runGameTestServer-1797318673194.log)记录了新目录初次启动缺少 server.properties 和模拟连接的引导同步警告，最终必需用例全部通过。

### 实测路径与剩余缺口

模块回归实际走过「方块交互 → 取得票据 → 列出 → 重新列出 → 确认 → 更新目录」和「两名玩家交叉提交 → 越界或拆件 → 重建 → 资源重载 → 重开 → 旧票重放 → 登出」。管理页的分组、末页与回退由代码检查。上述测试没有真人点击画面，也没有加载真实 Mega。未启动整包，未改既有测试存档。

整合包工作台请在自己的新测试世界复核以下三组场景。

1. 以 768×432 和实际 GUI 缩放进入两个方块，分别从目录及星图走上述操作，核对长中文换行、悬停、翻页、二次确认、取消、迁移后定位和拆除后选择清空。
2. 真实撤单退款、满轨迁移竞争、拆除、服务端其他分组各执行一遍。两人确认同一位置，核对资金、物资、占轨、状态、回执、v1/v2 刷新及重登后的持久化。确认旧票与失败操作不会二次结算。
3. 复核地面四类、满轨、戴森球、已建计算机、专网、不同队伍可见性、奖励与接收授权。断线、拆件、切维度或重载后重开物理入口再试。

## 2026-12-15 增量回执 · 物理会话查询

本次在上版 `c7b3908d…` 基础上补齐 Mega 的反射入口。[EngineeringAccess](../src/main/java/dev/modmind/unbound_integration/EngineeringAccess.java) 对外提供以下方法。

```java
public static java.util.UUID physicalSession(net.minecraft.server.level.ServerPlayer player)
```

- [ServerIntegration](../src/main/java/dev/modmind/unbound_integration/ServerIntegration.java) 只查当前服务器主线程上已登记的工程服务。按玩家 UUID 找到记录后，还要核对本人在线实例、原连接及其接收状态、活动记录和物理锚点。沿用原有同世界、存活、非旁观、8 格内、区块已加载和完整结构检查。命令目录、未打开、已关闭、空闲满 6,000 tick 或其他检查失败均返回 `null`。查询不创建、续期或清理会话，不发包。
- 每次物理开启生成独立的服务端 UUID v4，与玩家及目录会话 UUID 分离。换票、刷新、列出、确认复查和提交均沿用它。重开更换。[EngineeringSession](../src/main/java/dev/modmind/unbound_integration/EngineeringSession.java) 将活动期判断与可接收新请求的票据校验分开，允许在同步回调中查询。原请求鉴权、选项授权、冷却与重放防护不变。
- [告示回归](../src/u05/java/dev/modmind/unbound_integration/ActionRegression.java) 区分提交前后。复查选项非法或缺少后果时不会执行提交。模拟写入后返回非法告示或抛异常时，只读刷新并提示核对。两种入口的下行告示损坏时，客户端保留新目录、结束等待，旧票不能再次提交。测试中的写入计数均保持一次。

### 构建与证据

北京时间 15:27:40，最终托管构建 `04f6ad5f-d002-4447-a41f-29b897a5190c` 成功，退出码 0。[本次 JAR](../build/libs/unbound_integration-0.1.0.jar) 为 591,810 字节，SHA-256 为 `4b64176ee8621bb14444f70d9293bb9b50c3688cd23d11cab0e29a02ba07e9a1`。上文同名 JAR 和回归报告链接指向工作区最新产物。

| 证据 | 本次结果 |
| --- | --- |
| [JAR 签名和内容](../build/reports/u33d/physical-package.txt) | 用 `javap -public -s` 核对公开静态方法及描述符 `(Lnet/minecraft/server/level/ServerPlayer;)Ljava/util/UUID;`。未打入测试类、测试结构或 Mega 类，未增加依赖。 |
| [隔离 GameTest](../build/reports/u33d/gametest.txt) · [托管日志](../.modmind/builds/runGameTestServer-1797319603964.log) | 15:26:58，NeoForge 必需用例 1/1 通过。[测试提供方](../src/gametest/java/dev/modmind/unbound_integration/ConsoleGameTest.java) 在 9 次 list、2 次 commit 内按完整类名和精确形参反射查询。两个嵌入式模拟玩家实际使用终端及成型中心，8 次物理开启获得 8 个不同 UUID，两个入口各提交一次。 |
| 查询边界 | 覆盖空值、未开启、`/ubengineering`、同 UUID 的另一个实例、替换连接、异线程、切换世界、刷新、关窗重开、空闲 5,999/6,000 tick、8/8.01 格、拆边件、拆核心、重载、登出及旧票重放。到期、超距和缺件在原流程清理前已返回空值。 |
| [管理 90 项](../build/reports/u33d/actions.txt) · [U33D 81 项](../build/reports/u33d/regression.txt) | 保留原有回归，增加非法告示及两种入口的损坏下行检查。[U33C 133 项](../build/reports/u33c/regression.txt)、[U20 117 项](../build/reports/u20/regression.txt)、[U22 172 项](../build/reports/u22/regression.txt) 同次通过。 |

[首轮 GameTest](../.modmind/builds/runGameTestServer-1797319528137.log) 的回调计数断言失败。第二人提交后，第一人的旧修订在进入管理回调前即被拒绝。测试现已单独断言这次拒绝，刷新后确认获得有效选项，再验证超距拦截。复跑使用新隔离世界，首次读取缺少 `server.properties` 的日志不影响通过。

**联调缺口**　当前模组用测试提供方模拟目录与管理服务，未加载真实 Mega，未启动整合包，未重做菜单验收。整合包工作台仍需验证真实提供方的令牌绑定、提交结算和持久化。
