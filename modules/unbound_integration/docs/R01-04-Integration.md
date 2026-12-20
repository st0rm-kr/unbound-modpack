# R01–R04 · Unbound Integration 联调记录

本次只改 `unbound_integration`。目标为 Minecraft 1.21.1、NeoForge 21.1.268、Java 21。保留原注册 ID、网络通道、公共方法、持久化格式和旧生产逻辑。未改整包、其他模组、原存档、任务、Guide 文件及《无垠日志》静态资源。未新增 Core 编译或加载依赖。

## 从旧基地进入

1. 对星际终端或已成型的全息指挥中心普通右键。新版 Core 接管后，在「建设」选地球采集器，查看推荐空轨、改选和报价。按缺项提示备料，到发射平台现场选单、绑定并供电。建成后回到「设施」供电和收取圆石。这条路径由 Core 实现，Integration 只做入口和提示。
2. 空手潜行右键打开原高级管理。指挥中心保留三维星图。按 Ctrl + F 搜索当前目录，按 F5 刷新。专网保留原物流和精炼操作，返回公共目录后，现场管理需再次使用实体入口。
3. [IndustrialConsoles](../src/main/java/dev/modmind/unbound_integration/IndustrialConsoles.java) 使用旧方块 `unbound_integration:interstellar_terminal` 和 `unbound_integration:holographic_command_center`。检查玩家连接、存活、非旁观、同维、已加载、8 格范围与视线。中心仍要求同层四边海晶灯、四角涂蜡铜块。没有强载区块。
4. 普通入口反射调用 `dev.modmind.unbound_megastructures.MegaTerminalBridge.open(ServerPlayer, BlockPos)`，要求公开静态方法并返回原始 boolean。只有找不到类才兼容旧入口。返回 false、签名错误或调用异常均停止本次打开。切到 Core 前撤销旧会话。旧命令与单机入口仍可用，远程目录没有实体管理凭据。

## 进度来源与可见范围

托管附属准备按名称没有匹配到 Unbound，随后通过已有依赖关系及本模块本地 JAR 复核。未另行下载。Unbound 0.18.2 外包 SHA-256 为 `3275c013635a52e5797f7e71ca94f5f3715a6d0f5541dfae7ce63d28a2b2f117`，内包 `META-INF/jarjar/unbound_pack.jar` 为 `f86cf7966ef88b57a55d9cf84982d66f6092809230b17b060d0df159df76f1a3`。以包内 `UnboundApi.VERSION = 1.7.0` 及公开方法为准。

[ViewerProgress](../src/main/java/dev/modmind/unbound_integration/ViewerProgress.java) 在服务端用当前在线玩家读取原生事实。每次读取产生不可变结果，没有独立解锁表。队伍、管理员权限、客户端自报和其他成员的采矿记录均不提供天体可见性。

| 事实 | 判据 | 展示及约束 |
| --- | --- | --- |
| 地球 | 主世界与明确的地球别名 | 起始天体可见。不会凭此授予抵达、样本、材料或机器 |
| 发现 | `Travel.destinations()` 的 `discovery()` 交给 `Journal.has(viewer,key)` | 可看已发现天体。未记录抵达时单独标明 |
| 抵达 | 同一目的地的 `landingKey()` 和 `Journal.has` | 以原生存档为准。仅靠近、进入轨道或分析光谱都不产生着陆记录 |
| 其他天体 | Space 的目的地映射、发现键，星际地点的记录及访问键，Sky 的发现接口 | 不用空间接近事件冒充目的地着陆。未知和歧义维度不作物流端点 |
| 采样分析 | `Spectral.bodies()` 与 `Spectral.hasIdentified` | 仅标明光谱识别状态，不能单独解锁天体。矿物实采凭证、复购及稀有掉落资格仍由原采集和生产逻辑判定 |

不重复监听着陆事件写自建进度。原生枚举失败时舍弃部分结果，只保留起始地球。进度变化会使已有终端票据失效，重新打开取得新的本人视图。

## 旧接口的读写边界

- [ViewerProjection](../src/main/java/dev/modmind/unbound_integration/ViewerProjection.java) 先按已安装模块和可见天体过滤 v1，再为当前回执重建 v2 天体、所属星系、详情、材料与链接。隐藏行、隐藏目标的链接、已识别的敏感名称和汇总文案不原样下发，条件不完整的报价撤掉动作。v2 在原 kind 文本附上分开的进度标签，不改协议字段。搜索、星图、指挥中心投影、数量、提示及选项都取这次回执。旧端只收到服务端缩减后的数据。
- [EngineeringAccess](../src/main/java/dev/modmind/unbound_integration/EngineeringAccess.java) 绑定玩家对象、连接、原维度及可选实体锚点。每个请求、排队执行、桥调用与发包前复核，空闲时每 10 tick 复核进度，入口拆除、失去视线、退出、重载与换页会撤销票据。管理只接受当次实体会话的索引。确认前重读行并重查选项、令牌、修订和确认文字，令牌不发给客户端。旧版迁移标签无法匹配已知天体时不签发该选项。
- [TerminalServer](../src/main/java/dev/modmind/unbound_integration/TerminalServer.java) 与 [ConsoleSession](../src/main/java/dev/modmind/unbound_integration/ConsoleSession.java) 复核本人有效工程和成员资格。旧写操作要求已发快照和现场重读均可见，检查修订、站点、线路两端、维度、位置和物品。禁止旧建造请求绕过公共报价。过滤起点与接收端后再取线路，禁止隐藏端点的启停、修改、移除和退货。精炼按炉体与公共 UUID 交叉检查，并过滤不可见的配方与关联任务。保留真实满仓、在途和断电状态，不在 Integration 预扣、补电、移动物品或自动重试。
- 个人资源、订单、可关联的事件计数、队友采矿通知和旧查询按实际接收者过滤。提升指令权限只影响能否指定查询对象。敏感查询直接回给游戏内查看者，无玩家上下文的控制台不输出个人资源和订单明细。服务器内部原始记录、有效资格、自动化及任务判定保留。个人资源快照在变化时同步，存在相关数据时每 20 tick 重新核对可见性。
- [TerminalPaint](../src/main/java/dev/modmind/unbound_integration/client/TerminalPaint.java) 复用星辰日志的 `JournalFrame`、`Ui.View`、背景与配色。旧界面和收包逻辑检查当前玩家与连接，清除旧搜索、选项、图上命中区和失效的航线草稿。未另做四栏、发射平台、百科或独立日志。

## 本地验收记录

2026-12-16，Asia/Shanghai。复跑时使用本模块的 ModMind 托管构建和测试矩阵 gametest。测试世界与游戏存档隔离。

| 证据 | 结果 | 实际覆盖 |
| --- | --- | --- |
| [正式构建日志](../.modmind/builds/minecraft-test-build.log) | 任务 `24b2e20b-b2e3-4d92-9d0e-2caf41b11e96` 成功，退出码 0 | GameTest 之后重新打包。U20 117、U22 173、U33C 133、U33D 81、管理 90、导航 27、线路标签 25、U34 137、M10 30791 项断言通过 |
| [专项回归](../build/reports/r01-04/regression.txt) | 24 项通过 | [R01Regression](../src/u05/java/dev/modmind/unbound_integration/R01Regression.java) 使用合成进度和桥响应，运行生产过滤、序列化、会话与搜索代码。核对隐藏行和计数、链接、警告、中文及 ID 搜索、A→B→A、双端与同修订换位置、伪造写、票据重放、可见性撤回、库存和零电量状态 |
| [隔离服务端日志](../.modmind/builds/runGameTestServer-1797372309905.log) | 两项必测全部通过，耗时 26.324 秒 | NeoForge GameTest 真实服务端、真实 Unbound 0.18.2、已注册方块、原生指令调度、连接及实际发包。日志含可选 Create 类缺失和测试环境首次读取 server.properties 的提示 |
| [原生进度回执](../build/reports/r01-04/native.txt) | 读取 71 个天体及地点，六条检查记录通过 | [ConsoleGameTest](../src/gametest/java/dev/modmind/unbound_integration/ConsoleGameTest.java) 注册两个带 EmbeddedChannel 的 ServerPlayer。测试按原生前置图调用 Journal.grant 准备数据，生产路径只读原生进度。Core 入口与工程数据由测试替身提供 |
| [入口与会话](../build/reports/u33d/gametest.txt) 和 [专网切换](../build/reports/u33d/navigation-gametest.txt) | 通过 | 入口结构、遮挡、8 格与 8.01 格、世界切换、断线、重载、过期、单机命令、注册缺失、旧票据和读写间切页 |

### 双查看者与伪造请求

- A、B 初始均未发现月球，只给 B 原生 `body/moon`。A 潜行使用指挥中心只收到地球。B 通过旧命令收到地球和月球。两人都以权限等级 4 查询同一个 B 的个人资源，实际聊天包中只有 B 能看到月球矿物标识。
- A 携带 B 的票据，再携带自己的票据伪造月球 UUID，实际写桥次数为 0。给 B 原生 `world/moon` 后旧请求失效，抵达没有自动产生光谱识别。单独授予原生光谱键后识别状态改变，天体可见性没有因此改变。
- 给 A 新的原生发现记录后推进 11 tick。旧票据与被动缓存失效，再查命令能看到新资源。两种方块均走过普通和潜行分支，Core 替身拒绝及抛错均未降级授权。测试使用嵌入式连接和受控授予，没有声称实飞、玩家亲自采样或真实客户端渲染。

### 正式产物

[unbound_integration-0.1.0.jar](../build/libs/unbound_integration-0.1.0.jar) 共 748556 字节，SHA-256 为 `127c47bf2c5993de500c4208bf0e2cc8126073826e003a89c8f916583cea343d`。已打开正式 JAR 核对 305 个归档条目，包含入口、投影与界面实现，元数据保持原 namespace。未打入 GameTest、Regression 或 Core 类，未声明 Core 硬依赖。构建及测试目录可由后续运行刷新，以任务 ID 和本次哈希辨别版本。

## Core 与整包还需复核

1. Core 必须自行校验 `MegaTerminalBridge.open` 的在线玩家、权限、实际方块白名单、同维、距离、区块、视线、结构及会话。白名单含 Core 的 `industrial_terminal`、`holographic_command_center` 和上列两种 Integration 旧方块。默认入口不得回调 Integration 形成循环。
2. `EngineeringBridge.exchange`、`EngineeringAtlas.snapshot`、`EngineeringActions.exchange`、`IndustrialBridge.exchange`、`RefineryBridge.exchange` 均须使用传入的在线玩家，在源头筛选并在提交瞬间复核。特别是 v1 管理选项只有显示文本和不透明令牌，旧专网有不带天体字段的站点或炉体。Integration 能核对已知身份、维度与公共行交集，无法从缺失的归属或任意自由文本推断真实目标。Core 需在签发令牌和执行时解析真实目的地，对缺失关联拒绝授权，且不在文案、全局计数或修订中编码隐藏数据。Core 自有命令、百科和独立投影也要执行相同判定。
3. 整包验收需使用实际分拆附属和两个真实客户端，以新旧存档分别验证普通入口与潜行入口、断线和权限撤销、未安装附属、原生实飞及采样、首座地球采集器从报价到收取圆石的无命令流程。验证满仓、断电、重复确认时的实物、能量与订单守恒。此次没有启动整包、操控用户客户端或验证真实 Core 画面，没有实机截图。
