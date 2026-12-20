# M10 · Mega 拆分兼容

范围为本模块 `unbound_integration` 0.1.0，Minecraft 1.21.1、NeoForge 21.1.268、Java 21。本次只调整 Integration 识别和使用已注册内容的方式。没有改整合包、其他模组、原存档、任务树、文案、物品、奖励定义、配方、本体《星辰日志》、既有 mixin、网络协议或 R 阶段样式。

## 注册与身份

[MegaModules](../src/main/java/dev/modmind/unbound_integration/MegaModules.java) 在首用时读取各端的 NeoForge `ModList`。服务端以自己的注册表为准，客户端不能指定模块、工程、支付人或角色。增减附属后重启游戏和服务端即可重建视图，数据重载不会重新装卸模组。

| 服务端注册 | 入口与数据 |
| --- | --- |
| 没有 `unbound_megastructures`，含孤立 Lib 或附属 | 公共工程与专网均拒绝打开，不读取 Mega 任务桥。其他任务仍由原规则求值。 |
| Core 与 `unbound_mega_lib`，零附属 | 保留公共目录和 Core 发射平台。关闭附属设施、专网和对应任务。 |
| Core 与任意已知附属 | 仅列出实际注册的附属。即使缺 Lib 标记也按拆分版处理。 |
| Core 与全部 11 个附属 | 全部已知设施类型可用，仍由桥和玩家实际权限决定可执行项。原任务目录在资源齐备时逐项相等。 |
| 只有旧 ID，没有 Lib 和任何附属标记 | 按旧单体兼容，沿用旧桥返回的目录与权限。 |

**识别前提**　新版只装 Core 指 Core 携带其基础库。两代共用 ID 和桥名，若新版实际能脱离 Lib 及全部附属独自加载，仅靠这组 ID 无法与旧单体区分，该组合会进入旧单体分支。

以下后缀均接在 `unbound_mega_` 后。工程筛选使用协议中的种类与类型，不从显示名称、旧计数或玩家输入推断安装状态。拆分版未知轨道类型默认隐藏。

| 后缀 | 设施识别及专网范围 |
| --- | --- |
| `collector` | 轨道 `collector / orbital_collector / miner / mining`，U20 的采集源端 |
| `freight` | 轨道 `freight / logistics / station`，U20 的工业站和接收端 |
| `refinery` | 轨道 `refinery` 和 U22 的精炼队列 |
| `vault` | 轨道 `vault / storage / warehouse` |
| `farm` | 轨道 `farm` |
| `lift` | 地面 `space_elevator` |
| `dock` | 轨道 `dock / shipyard` |
| `sail` | 地面 `sail_assembler` |
| `dyson` | `stellar` 及地面 `energy_receiver` |
| `computer`、`furnace` | 分别对应同名专用位 |

## 服务端和界面

- [工程入口](../src/main/java/dev/modmind/unbound_integration/EngineeringAccess.java) 和 [工程会话](../src/main/java/dev/modmind/unbound_integration/EngineeringSession.java) 在打开、读目录、写前复读和写后回执时筛选 `EngineeringBridge` 的 v1 行。保留原 UUID、轨道、修订和顺序。客户端伪造隐藏预览的选轨、开工或实例的运行、暂停、升级请求都无法取得相应服务器行。公共入口沿用原来对个人玩家开放的规则。
- [AtlasProtocol](../src/main/java/dev/modmind/unbound_integration/AtlasProtocol.java) 已要求 `EngineeringAtlas` v2 的详情和关联 UUID 属于同一份 v1。传入筛选后的目录，越界 v2 按原逻辑整份舍弃，仍可查 v1。没有改协议。[设施管理](../src/main/java/dev/modmind/unbound_integration/ActionSession.java) 只对可见的现场实例调用 `EngineeringActions`。复用原有物理会话、一次性票据、选项重查及令牌和文字比对，提交前再核设施。客户端只有序号，不能提交任意桥令牌。
- [专网入口](../src/main/java/dev/modmind/unbound_integration/TerminalServer.java) 在替换当前会话前拒绝缺席页面，复核真实连接、本人、成员列表和工程访问权。[专网会话](../src/main/java/dev/modmind/unbound_integration/ConsoleSession.java) 在跨模组读取之前检查安装情况，写入必须同时通过已下发和新读取的视图。若旧控制目标与隐藏公共设施 UUID 重合，拒绝该次操作。
- [工业专网](../src/main/java/dev/modmind/unbound_integration/TerminalSession.java) 按现有 [U20](U20.md) 契约拆出源端和站点。两者齐备才开放航线和退货。单装采集仍可操作源端，单装物流仍可登记接收端。无 ID 的登记与站点投煤单独检查物流模块。[精炼专网](../src/main/java/dev/modmind/unbound_integration/RefinerySession.java) 仅需精炼附属及原授权。缺席时不请求 `IndustrialBridge` 或 `RefineryBridge` 对应的不可用专网。原有禁止借旧专网直接建设的校验保留。
- [工程面板](../src/main/java/dev/modmind/unbound_integration/client/EngineeringScreen.java)、[目录分类](../src/main/java/dev/modmind/unbound_integration/client/EngineeringDirectory.java) 和 [工业终端](../src/main/java/dev/modmind/unbound_integration/client/TerminalScreen.java) 按注册情况收起不可用分类、专网和操作。界面可见性不授予操作权限。

## 独立《无垠日志》

原配置加载会校验图标等注册项，缺少可选的 Mega 资源可能使整本配置失效。原有票据能挡住重放，但有效票据本身不能判断某个历史节点是否仍适用。因此只在 [GuideServer](../src/main/java/dev/modmind/unbound_integration/GuideServer.java) 和 [PackJournal](../src/main/java/dev/modmind/unbound_integration/PackJournal.java) 的目录入口接入独立的 [MegaGuide](../src/main/java/dev/modmind/unbound_integration/MegaGuide.java)。

1. 先按原规则解析完整图，仅把 Mega 引用延后到按用途校验。目标、揭示条件、事件、事实、附属奖励缺失时不发布该节点。保留整份奖励定义。单独缺图标时显示书本，缺失的附属跳转不下发。非 Mega 注册错误仍按原规则报错。
2. `orbit.build` 的通用建设事件对应月球采集器引导，`dyson.return` 对应戴森分支，分别按所属附属判断。按拓扑顺序处理前置，必需前置缺失则隐藏后继，可选前置保留仍在的路径，删除不可见的替代边。保留原 ID，空章不展示。未涉及 Mega 的压制、航行、试炼和独立太阳帆等分支继续可用。
3. [GuideBridges](../src/main/java/dev/modmind/unbound_integration/GuideBridges.java) 与 [EndgameFacts](../src/main/java/dev/modmind/unbound_integration/EndgameFacts.java) 只采纳已启用的 `JournalBridge` 读数。缺席模块的零和正数均不写入历史。U36 的在线凭据仍要求同一批有效实值，读取前后复核真实身份。旧历史不能代替当次授权。
4. 用筛选后的同一目录处理同步、检索、追踪、检查和领取。隐藏期间不清理 NBT、旧读数、追踪 ID、已领记录或待结算收据。附属回归后按原节点和个人收据继续结算。未向原生 `Guide.NODES` 注册项目节点。原首领相关内容、首次发放与奖励逻辑保持原样，未另设发放路径。

完整 [U37 目录](U37-guide.json) 为 19 章、143 节点、168 边。无 Mega 的测试目录为 15 章、103 节点，包含尚未揭示的节点，实际玩家可见数仍受原进度限制。成品内 `unbound_integration/journal.json` 与原目录逐字节同哈希，SHA-256 为 `7a9885ec3b78e813b6618d4674238a0307da35365cc62c3c0bfb7958441226c5`。

## 复跑与实测记录

在当前模组工作台执行托管构建，等到 `completed` 且 `success=true`。再用托管测试矩阵单独选择 `gametest`，使用本模块的隔离测试世界。无需安装 Mega、修改整包配置或打开玩家存档。重复构建时检查最新任务输出和报告，避免仅凭历史文件判定通过。

| 验证 | 本次结果 |
| --- | --- |
| [托管构建](../.modmind/builds/minecraft-test-build.log) | 2026-12-16 05:12:39（北京时间），任务 `4ce207be-a820-4b72-bcdf-d31436288558`，退出码 0，`BUILD SUCCESSFUL`。 |
| [M10 断言报告](../build/reports/m10/regression.txt) | [build.gradle](../build.gradle) 的 `check` 已接入 [M10Regression](../src/u05/java/dev/modmind/unbound_integration/M10Regression.java)。30,791 个计数断言通过，覆盖 2,048 种附属注册子集、旧单体、无 Core、孤立附属、隐藏 UUID、失效授权、专网和合法操作。另有 [客户端逻辑检查](../src/u05/java/dev/modmind/unbound_integration/client/M10ClientChecks.java) 验证分类、搜索恢复、HUD 与 JEI 跳转。 |
| 存档与领取 | 模拟仓储读数 9、追踪和未结算回执，卸下附属后验证 NBT 负载不变，重读并恢复后使用同一收据结算，重复领取被拒。非成员被拒。 |
| [独立日志](../build/reports/journal/regression.txt) 与 [U37](../build/reports/u36/u37.txt) | 双日志入口、首项单次领取、隐藏、翻页、语言和布局通过，原图交叉与重叠均为 0。143/143 节点可达，v7 的 117 个旧节点与 81 个已领 ID 保留。 |
| [U20](../build/reports/u20/regression.txt)、[U22](../build/reports/u22/regression.txt)、[U33C](../build/reports/u33c/regression.txt)、[管理](../build/reports/u33d/actions.txt)、[U34](../build/reports/u34/regression.txt)、[U36](../build/reports/u36/regression.txt) | 原断言分别通过 117、173、133、90、137、80 项。 |
| [隔离服日志](../.modmind/builds/runGameTestServer-1797369099895.log)、[现场报告](../build/reports/u33d/gametest.txt)、[导航报告](../build/reports/u33d/navigation-gametest.txt) | 真实 NeoForge GameTest 服务端，2/2 必测通过。无 Mega 时拒绝打开，模拟缺精炼时命令与导航都不能替换公共会话。给原本可领的 `orbit.build` 注入旧读数 8，实际调用状态、检查、有效票据追踪和领取、命令领取，均未暴露或发放，红石、钱包、旧读数和原追踪不变。原现场管理成功提交 2 次，导航检查通过 20 项。 |

[GameTest 源码](../src/gametest/java/dev/modmind/unbound_integration/ConsoleGameTest.java) 同步了旧测试对已移除的 `PackJournal.nativeNodes()` 的引用。测试直接检查独立目录及原生列表隔离，临时目录和注册样例仅在隔离服内存中使用，结束时恢复。测试类没有打入成品。

## 依赖、产物与联调边界

- 沿用已托管的 Unbound 0.18.2、Create 6.0.10 与 GeckoLib 4.9.6。未新增下载或依赖。空目标的托管准备请求不接受空列表，本次按当前模块已有受管关系和实际 JAR 核验。成品声明保留 NeoForge、Minecraft、Unbound 必需及 Create 可选，无 Mega 依赖或内嵌 Mega 类。
- 用 ASM 读取本地 Unbound 内包的公开声明。内包 SHA-256 为 `f86cf7966ef88b57a55d9cf84982d66f6092809230b17b060d0df159df76f1a3`。实际 `UnboundApi.VERSION` 为 1.7.0，已核对 `Journal.has(ServerPlayer,String)`、`Travel.destinations()`、`Destination.discovery()`、`landingKey()` 和 `TravelEvents.LANDING`，详见 M10 报告。
- [unbound_integration-0.1.0.jar](../build/libs/unbound_integration-0.1.0.jar) 为 719,913 字节，SHA-256 为 `5270796db50ce14f401fcac4dbf13d63aa630feab5d4cf18179083720f5ea3e6`。
- 当前模块没有真实 Mega 或旧单体 JAR。2,048 种组合使用模拟注册与桥回包，运行生产会话、求值器、编解码和存档代码。隔离服使用两个模拟玩家及测试桥。未实测完整整合包、真人多人、真实 JEI 窗口或其他模组的实际扣发货。
- 整合包联调需核对真实 `kind/type`、发射平台和接收设备归属、U20 源端语义及 Core 的选项清单。U20 航线不携带附属类型，管理令牌也不公开业务目标。Integration 校验可见设施、有效选项和授权，具体选项内容、自由文本和仓储副作用由提供桥的模组负责。建议用旧档副本观察缺附属与重新装回时的真实读数、首发及待领恢复。未操作原存档。
