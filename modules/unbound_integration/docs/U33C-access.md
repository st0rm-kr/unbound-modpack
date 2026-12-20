# U33C 公共工程接入协议 v1

适用 Unbound Integration，Minecraft 1.21.1 / NeoForge。本文的桥协议可直接供同包 MegaStructures 实现。Integration 不登记新依赖，不保存设施、工程归属或货物。

## 服务端边界

Integration 在服务器主线程反射调用唯一方法 `dev.modmind.unbound_megastructures.EngineeringBridge.exchange`。

```java
public static String exchange(net.minecraft.server.level.ServerPlayer player, String request)
```

每次调用传入在线列表中的原始真实玩家。两端都要拒绝假玩家、旧连接及离线玩家。公共资格与 U05 是否就绪、队伍、角色、工程成员资格无关。Mega 按天体和类型生成稳定的预览入口 UUID。预览不占轨、不创建设施。真实设施使用独立持久 UUID，开工时沿用 U33B 建设票据转出的实例 UUID。相同天体、相同类型的多座设施各有自己的 ID。不得用工程 UUID、列表下标或操作者 UUID 代替。命令、控制台和页面应汇入同一服务。

## JSON 请求

桥的每个方向都是一份 UTF-8 JSON 字符串。版本为整数 `1`。只接受下列键，禁止额外字段、重复键、null 和类型转换。最大请求 1024 字节。示例按选轨、开工、管理顺序给出，每次用最近成功响应中的实际修订。

```json
{"v":1,"op":"view"}
{"v":1,"op":"select","id":"11111111-2222-4333-8444-555555555555","revision":"7","orbit":"2"}
{"v":1,"op":"build","id":"11111111-2222-4333-8444-555555555555","revision":"8"}
{"v":1,"op":"pause","id":"66666666-7777-4888-8999-000000000001","revision":"9"}
{"v":1,"op":"run","id":"66666666-7777-4888-8999-000000000001","revision":"10"}
{"v":1,"op":"upgrade","id":"66666666-7777-4888-8999-000000000001","revision":"11"}
```

- `view` 是全目录纯读，包括地面状态和当前持久化进度。严禁补算离线进度、驱动 tick、创建工程、强载区块、修改选择、发货、结算、扣费、发奖或触发任务。未加载的设备可报告最后已知状态或离线。旧档缺建设记录时不得推算或模拟进度，使用 0/0 并在 `state` 标明无建设数据。
- 仅 `select` 有额外字符串 `orbit`，须来自该设施的 `orbits`。其余四种写操作没有参数字段。所有写都必须在该设施的 `actions` 内。客户端不能提交身份、工程、类别、订单、坐标、支付方、命令、任意配置或物料。
- `select` 只为原始在线玩家生成该入口的最新报价，无占位、无扣料。报价绑定本人、预览 ID、天体、类型、轨道和修订，后一次选择使旧报价失效。只向报价本人返回所选轨道和报价修订，其他人仍能独立选同一空轨。刷新不得生成或延长报价。掉线、报价过期、轨道被占用或价格变化时由 Mega 作废旧报价。
- `build` 用本人当前预览 ID 与报价修订。Mega 在提交时核实报价、空轨、本人材料和条件，成功后消耗报价，返回新实例及更新的预览入口。预览的 `orbit` 清空，`orbits` 移除已占轨。即使已满也保留原入口，满轨时给空选项、空动作。若入口仍有空轨可继续申请。不能把预览 UUID 写成实例 UUID。后续管理用真实 UUID。
- 预览修订针对当前请求者。甲、乙同时看到同一条空轨时，甲选轨只改变甲看到的报价修订，乙仍可用原修订选轨。两人可获不同的报价。先开工的一方占轨后，另一方的旧报价必须失效。写前的 `view` 必须稳定返回本人有效报价的轨道、修订和条件，不能每次读取都生成新修订。材料变化、报价到期或真实可用性变化则重新核对。
- Integration 对照上次下发和写前新读的目录，重新构造请求。Mega 仍须在写入点原子复核真实目标、种类、修订、选项、状态和费用。每次成功修改均轮换该设施的修订，不复用旧值。常规进度无需改修订。并发旧请求直接拒绝，不重投。只可按原有授权消耗本人材料，不能因公共权限调用他人库存、仓网、订单、退货或供电。写操作不改变成员关系、U05 迁移、个人奖励和任务归属。

## 响应

每个成功请求（含写）返回最新完整公开快照，失败返回空列表和简短公开错误。不得返回异常栈、内部 ID、所有者或任何私人内容，包括嵌入展示文本。最大 1 MiB，超限整份失败。以下依次为初次查看、本人选轨、开工后的完整响应和失败响应。火卫二物流站为用例，标记、UUID、轨道与条件值示意，实际标记由 Mega 稳定提供。样例只演示轨道与报价条件。只要真实配方消耗材料，Mega 就须将对应材料和数量写进 `requirements`，不能用示意条件或“可开工”代替。Integration 不猜测配方，也不检查背包余额。

```json
{"v":1,"ok":true,"message":"","facilities":[{"id":"11111111-2222-4333-8444-555555555555","kind":"orbit","type":"logistics","body":"deimos","preview":true,"name":"火卫二物流站","state":"待选轨","revision":"7","progress":0,"total":0,"orbit":"","orbits":["1","2"],"actions":["select"],"requirements":""},{"id":"aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee","kind":"launch_platform","type":"launcher","body":"earth","preview":false,"name":"轨道工程发射平台","state":"待机","revision":"7","progress":0,"total":0,"orbit":"","orbits":[],"actions":[],"requirements":""}]}
{"v":1,"ok":true,"message":"","facilities":[{"id":"11111111-2222-4333-8444-555555555555","kind":"orbit","type":"logistics","body":"deimos","preview":true,"name":"火卫二物流站","state":"已报价","revision":"8","progress":0,"total":0,"orbit":"2","orbits":["1","2"],"actions":["select","build"],"requirements":"条件为轨道 2 仍空闲且本人报价有效"},{"id":"aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee","kind":"launch_platform","type":"launcher","body":"earth","preview":false,"name":"轨道工程发射平台","state":"待机","revision":"7","progress":0,"total":0,"orbit":"","orbits":[],"actions":[],"requirements":""}]}
{"v":1,"ok":true,"message":"","facilities":[{"id":"11111111-2222-4333-8444-555555555555","kind":"orbit","type":"logistics","body":"deimos","preview":true,"name":"火卫二物流站","state":"待选轨","revision":"9","progress":0,"total":0,"orbit":"","orbits":["1"],"actions":["select"],"requirements":""},{"id":"66666666-7777-4888-8999-000000000001","kind":"orbit","type":"logistics","body":"deimos","preview":false,"name":"火卫二物流站","state":"运行中","revision":"9","progress":0,"total":0,"orbit":"2","orbits":[],"actions":["pause","upgrade"],"requirements":""},{"id":"aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee","kind":"launch_platform","type":"launcher","body":"earth","preview":false,"name":"轨道工程发射平台","state":"待机","revision":"7","progress":0,"total":0,"orbit":"","orbits":[],"actions":[],"requirements":""}]}
{"v":1,"ok":false,"message":"设施已更新，请刷新。","facilities":[]}
```

| 字段 | 必须满足的约束 |
| --- | --- |
| 根对象 | 仅示例四键。`ok` 布尔，`message` 字符串至多 160 个 UTF-16 单元，失败时非空。`facilities` 最多 2048 行，每行恰好示例 14 键。 |
| `id`、`revision` | 非零标准 36 位 UUID 字符串，全表唯一。修订是 1 至 64 位字符串标记，按原文比较。 |
| `body`、`preview` | 稳定天体标记和严格布尔。每个天体、类型最多一个预览入口。预览进度为 0/0，允许 select 和 build。真实实例只允许 run、pause 和 upgrade。地面条目必须为 false。 |
| `requirements` | 最多 240 个 UTF-16 单元的公开纯文本，列明所需材料或条件。无要求可填空字符串，提供 build 时必须展示实际条件（免费也须说明）。不得展示他人持有量。 |
| `kind` | 仅 `stellar` 恒星工程、`computer` 计算机、`orbit` 轨道设施可写。六类轨道设施统一用 `orbit`，以 `type` 区分具体注册类型。 |
| 地面 `kind` | `sail_assembler` 太阳帆组装站、`launch_platform` 轨道工程发射平台、`space_elevator` 太空电梯、`energy_receiver` 恒星能源接收设备。四者只能查看，`actions` 和 `orbits` 必须为空数组，禁止借用轨道类别包装地面设备。 |
| `type`、`orbit`、`orbits` | 类型和轨道 ID 均为标记。当前轨道可为 `""`，可选轨道为最多 24 个互异标记的数组，每个天体所有工程的轨道 ID 并集至多 24 个。预览的非空轨道表示本人已选的候选轨道，必须在 orbits 内。轨道类开工必须已选轨。实例不带备选轨道。标记（含修订）匹配 `[A-Za-z0-9_.:/-]{1,64}`，不解析为命令。 |
| `name`、`state` | 非空公开纯文本，分别至多 80、120 个 UTF-16 单元。所有展示文本都不得含控制字符或 §。 |
| `progress`、`total` | 非负 JSON 十进制整数，范围至 Long.MAX_VALUE，进度不超过总量。无计量时均为 0。 |
| `actions` | 当前可做操作的互异字符串数组，仅 `select`、`build`、`run`、`pause`、`upgrade`。有 select 时必须有选项。只按工程状态提供，不能按成员资格过滤。 |

### 拒绝与恢复

| 情形 | Integration 行为 |
| --- | --- |
| 缺类、缺方法或签名不符 | 公共页提示未接入，允许手动刷新。保留 U20、U22 原有入口和私有校验。 |
| 旧连接、错误票据、未开会话、重放或异人的包 | 静默丢弃，不消耗当前合法票据，不进桥。 |
| 持有效票但字段或操作不合法 | 消耗该票，拒绝请求，不调用桥。可保留上次合法公开目录。 |
| 已下发的修订、种类、天体、报价条件或轨道已变化 | 写前先取一次只读目录，拒绝过期写，返回最新公开目录并要求重新确认。 |
| Mega 业务拒绝 | 桥须返回 `ok=false`、非空消息和空目录。玩家可手动刷新。 |
| 响应越界、格式无效、桥异常、成功后未换修订或缺新实例 | 清空页面数据并提示核对。结果可能已落盘，绝不自动补写。 |

桥响应的失败目录必须为空。只有 Integration 本地拒绝操作时，发往页面的失败回执才可能带有已验证的公开目录。客户端应检查 `ok`，不能以列表非空判定写入成功。

### 旧入口和私人通道

- 公共操作完全不接收 U05 工程、成员、订单、原料、供电或仓储参数。公共会话与 U20、U22 的票据和发布快照互不通用。U05 身份、迁移、任务及奖励仍由各自的原服务处理。不能根据公共选择推导任务归属、读取他人的 ME 状态或代付、退货。
- U20、U22 先按当前玩家有效工程取私有快照，写入前同时检查本人已看到的快照和最新授权快照。旧源仓或炉体 UUID 与公共目录重叠时，只能收紧权限。命中地面设备或预览则拒绝该设备的旧控制。命中宇宙实例时，启停、升级转到公共页，原供电、投料、加工和任务仍需专网授权。失败回包也重新核对成员资格。
- U20 仅用源仓 UUID 识别设施控制。航线增改、运输、退货只核对专网航线和端点，工业站建造、绑定、燃料仍由其原桥判断。U22 用炉体 UUID 比对，已建站不得在同一修订下偷换炉体。任务 UUID 只用于私有任务，不能替代设施 UUID。原桥仍要核对本人权限、订单归属和真实物料，不能把上述私有操作映射成地面遥控。
- 缺少公共桥时跳过公开目录查重。已接入但目录异常时，不放行无法确认类别的设施写入。Mega 须保证物理设备、旧源仓和炉体的标识可一致识别，并在自身命令及写入点同步封堵旁路。Integration 无法改写其他模块内的命令或方块交互。

## 通道与后续页面

- 同版 Integration 两端注册 `u33c.1`，命名空间 `unbound_integration`，独立的 `engineering_action` 和 `engineering_view`。桥内不分段。网络层按 UTF-8 字节拆成至多 43 片，每片最多 24576 字节，除末片外必须满片。同一响应使用相同种类、会话 UUID、序号和票据，片序从 0 开始，按总片数顺序收齐才解码。拒绝缺片、交叉拼接和超限。不能按片解析 JSON。
- C2S 依次写会话 UUID、long 序号、票据 UUID 和带长度的请求字节数组。S2C 依次写种类枚举（OPEN、ACK 或 EXPIRED）、同结构三元组、VarInt 片序、VarInt 总片数和带长度的字节数组。网络封装由 Integration 处理，Mega 只实现字符串桥。
- 指挥中心和同类控制台在服务端主线程直接调用 `dev.modmind.unbound_integration.EngineeringAccess.open(player)`，传入交互的真实 ServerPlayer。返回 1 表示已发起打开，0 表示玩家无效或处于冷却。入口前不能要求 U05 成员、队伍或角色。无编译依赖时可按上述签名反射静态方法，返回类型为 int。该模块没有指挥中心方块，方块绑定由其所属模块实现。
- 玩家可以直接用 `/ubengineering`、`/ubterminal engineering` 或 `/ubrefinery engineering`，均不先读取专网。原 `/ubterminal`、`/ubrefinery` 不带参数时保留原页面，在未获专网访问权时仍可点「公共工程」。F5 只读刷新。选轨后点「开工」查看条件，再点「确认开工」才提交。过期时可点「重连」。
- 客户端通过 `dev.modmind.unbound_integration.client.EngineeringClient.open()` 请求打开。U33D 页面继承 Screen 并实现 `EngineeringClient.Page`，客户端初始化时调用 `EngineeringClient.setPageFactory(MyScreen::new)`。构造函数接收完整 OPEN 帧，创建一个 `EngineeringNetwork.Link(first)`，后续 `receive(frame)` 只有在 `link.accept(frame)` 成功后才读取 `link.view()` 并重置确认状态。无需替换网络接收器。
- 页面用 `view.find(id)` 维持选择，`link.refresh()` 纯读，`link.select(previewId, orbit)` 请求本人报价，`link.act(previewId, "build")` 提交开工，`link.act(instanceId, "pause")` 等管理实例。只展示 `Facility.actions()` 允许的操作，地面行始终只读。等待回执或失效时禁写，页面移除且仍连接时调用 `link.close()`。后续材料明细、分页必须另行协商版本，v1 不接受扩展键。
- 一名在线玩家每个连接一个公共会话。打开签发随机会话与一次性票据，序号从 0 开始。打开冷却 10 tick，操作间隔 4 tick，冷却中至多暂存一项。有效提交先换票再处理，只有下一序号回执能解锁下一次请求。持当前票的空请求关闭本会话，不转交桥。6000 tick 无输入、掉线、重开、连接替换、停服均失效。换队不取消公共资格，私有权限另行实时校验。

## 实际用例与验收

1. 无队新人从工业终端打开火卫二物流站预览，选择轨道 `2`，核对本人报价与条件，用修订 `8` 开工。另一人可同时报价但不能再占用已开工的轨道。预览仍能申请轨道 `1`。同队成员、异队访客都可按真实实例 UUID 查看和管理。
2. 访客查看发射平台并刷新。对照同样时长内不打开页面的基线，核对正常 tick 以外没有补算、结算、扣料或强载区块。伪造 `run`、`select`、供电或地面配置全部拒绝。现场操作仍归设备本身。
3. 退队或换队后刷新公共设施。重新打开物流、精炼、订单时仅能读到本人现有授权，旧票、旧工程和别人的物料请求均无效。重连需重新打开。
4. 缺少 EngineeringBridge 时仍能打开 U20、U22 原有入口。实际 Mega 服务、四种实体、六类轨道、控制台绑定及整包多玩家联测由父包执行。

## Integration 模块验证

托管构建 `ca6ee8a3-1eb4-412e-9290-ef5f7bf71b00` 返回 `completed`、`success=true`。构建使用 Minecraft 1.21.1、NeoForge 21.1.268 和 Java 21。检查 [运行 JAR](../build/libs/unbound_integration-0.1.0.jar) 的 SHA-256 为 `e3db44998d35b1ee15084a7666b732246e7ba911477868a7d41afd69e3c340af`。包内有公共会话、客户端页面、专网、身份和奖励类，无回归代码、测试样本及 Mega 实现。

托管 `check` 会自动执行 `u33cRegression`，产生[逐项报告](../build/reports/u33c/regression.txt)。本次 133 项通过。原有 U05、U06、U09、U14、U16（含客户端）、U17、U18、U20、U22、U30（含冷读）共 801 项通过。

- [协议和网络回归](../src/u05/java/dev/modmind/unbound_integration/U33CRegression.java) 使用实际命令树、会话、校验器、C2S/S2C 编解码和组装器。直接读取本文六份请求和四份响应。覆盖 24 轨及跨类型上限、开工条件、重复建造、地面伪造、分片、超限、超时、重入、异常不重投、旧票和反射缺桥。
- [多人和隔离回归](../src/u05/java/dev/modmind/unbound_integration/U33CIsolation.java) 在同一线程交错提交多人请求，使用实际身份、历史、奖励、订单与 U20/U22 会话。验证同轨竞争、换队和退队、掉线取消、原项目归属、专网撤权、旧设施控制冲突、供电和退货隔离。首次回归暴露内存桥将个人选轨错误计入全局修订，分开个人报价与公共可用轨道修订后通过。
- 连接、报价、占轨、扣料和远端设施响应使用内存样例。六种轨道类型使用六个不同的类型标记检验共用边界。未加载真实 Mega、AE2 或多人世界，未启动客户端或服务器。父包需用真实类型、配方与旧档副本核对上述用例，特别是旧档缺记录时无模拟进度、真实扣返及地面实体只读。
