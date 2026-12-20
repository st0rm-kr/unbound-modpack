# U16 开拓任务配置与接口

整包提供 UTF-8 JSON 文件 `config/unbound_integration/guide.json`。只读，服务端启动和 `/reload` 时加载。缺失时仅使用内置无奖样例，不生成配置。非法文件整份拒绝，热重载失败保留上次有效版本，首次加载失败暂停任务。升级时沿用原节点 ID，禁止挪用已发布的 ID。标题、顺序、版本号、队伍、删除再恢复均不重置个人领奖。

```json
{
  "version": 1,
  "chapters": [
    {"id":"prologue","title":"欢迎来到无垠","icon":"unbound:star_journal","color":"#F6C969","x":0,"y":0}
  ],
  "nodes": [
    {"id":"prologue.welcome","chapter":"prologue","title":"打开星辰日志","description":"用星图找到下一步。","icon":"unbound:star_journal","x":0,"y":0,"scope":"personal","category":"main","milestone":true,"hidden":false,"requires":[],"mode":"all","goals":[{"type":"item","id":"unbound:star_journal","count":1}],"rewards":[{"type":"coin","amount":3}],"links":[{"type":"jei","id":"unbound:star_journal"}]},
    {"id":"prologue.ship","chapter":"prologue","title":"首次出货","x":160,"y":-40,"requires":["prologue.welcome"],"goals":[{"type":"fact","id":"vshop:shipped"}],"links":[{"type":"shop"}]},
    {"id":"prologue.moon","chapter":"prologue","title":"登月","x":160,"y":80,"goals":[{"type":"dimension","id":"unbound:moon"}],"links":[{"type":"planet","id":"unbound:moon"}]},
    {"id":"prologue.sample","chapter":"prologue","title":"月球采样","x":320,"y":20,"mode":"any","requires":["prologue.ship","prologue.moon"],"goals":[{"type":"discovery","id":"unbound:selenite_shard"}],"rewards":[{"type":"permission","id":"guide:lunar"},{"type":"item","id":"minecraft:paper","amount":2}]},
    {"id":"prologue.delivery","chapter":"prologue","title":"工程交付","x":480,"y":20,"scope":"project","requires":["prologue.sample"],"goals":[{"type":"event","id":"unbound_megastructures:ae2_first_delivery"}]}
  ]
}
```

## 字段

未列出的字段、重复键、类型错误、越界、循环、缺少前置及未知章节拒绝。数组中不能有 null。稳定 ID 用 `[A-Za-z0-9_.-]{1,96}`，区分大小写。资源名必须含命名空间，最长 256 字符。物品、维度、进度按当前服注册内容检查，物品不能为 air。坐标为有符号整数像素，范围 ±1000000。章节坐标用于总图，节点坐标相对于章节。

| 层级 | 必填 | 可选字段及默认值 |
| --- | --- | --- |
| 根 | version 正 int，chapters 1–64 项，nodes 1–2048 项 | facts 为额外桥事实 ID 数组，默认 []，最多 128 项 |
| 章节 | id、title | icon 物品，默认 minecraft:book，color 为 #RRGGBB 默认 #F6C969，x/y 默认 0 |
| 节点 | id、chapter、title、goals 1–16 项 | description 默认空，icon 默认章节图标，x/y 默认 0，scope 默认 personal 或选 project，category 默认 main 或选 side/hidden，milestone 默认 false，hidden 默认随 category=hidden，reveal 默认 []，requires 默认 []，mode 默认 all 或选 any，rewards 和 links 默认 [] |
| 目标及显示触发 | type、id | count 正 long 默认 1，只有 event 可加 subject，按原文精确匹配，最长 256 |
| 链接 | type | jei 和 ponder 要求物品 id，planet 要求资源名 id，shop 可省 id 或给资源名。仅传输，跳转由下一阶段处理 |

标题最长 128，描述 4096。requires 最多 64 个不重复的节点 ID，自动连线，允许跨章。空前置直接开放，all 要全部达成，any 要任意达成。达成看目标，不要求先领奖。goals 全部满足才达成。hidden 为 true 时，reveal 中任意一项目标满足才显示，未填或为空则使用任意一项自身目标。reveal 最多 16 项，与节点同 scope。隐藏时仅同步星点位置和 ID。奖励、链接各最多 16 项。文件 ≤ 2 MiB，同步模型另有体积限制。

## 目标与来源

| type | id 与 count 语义 | scope |
| --- | --- | --- |
| item | 物品 ID，背包同时持有量的历史峰值，不消耗 | personal |
| craft | 物品 ID，本模块启用后服务端真实合成产出累计 | personal |
| dimension | 维度 ID，到达或本人真实采矿来源，count=1 | personal |
| sample | U06/U09 实际掉落物品 ID，count=1，工程首采或个人首采的 actor 必须是本人，且有匹配事件的真实采矿来源。例 `{"type":"sample","id":"unbound:selenite_shard","count":1}` | personal |
| discovery | U06/U09 产物 ID，按有采矿凭据的历史名单确认个人资格，count=1 | personal |
| advancement | 进度 ID，本人已完成，count=1 | personal |
| permission | 个人开拓授权 ID，count=1 | personal |
| event | Integration 真实事件类型，按可选 subject 筛选后计次数 | personal 仅 actor，project 按事件原工程 |
| fact | VShop 累计、戴森太阳帆或巨构工程事实，按下表阈值 | 按来源限定 |

- personal 可用 `vshop:shipped`、`vshop:coins_earned`、`vshop:purchased`、`vshop:sold`、`vshop:repurchase_unbound`、`dysoncubeproject:solar_sail`。只取本人 UUID，金币不含任务发放、转账或管理操作。
- project 可用 `unbound_megastructures:facility_built`、`unbound_megastructures:produced`、`unbound_megastructures:freight_delivered`、`unbound_megastructures:ae2_first_delivery`、`unbound_megastructures:lunar_level`。生产、货运、AE2 入库是 0/1。新增桥键在根 facts 声明完整 vshop 或 unbound_megastructures 资源名，桥必须实际返回该键。正值按高水位保留，轮询不累加。
- event 可用 `unbound_integration:resource_discovered`、`unbound_integration:personal_resource_discovered`、`vshop:order_delivered`、`unbound_megastructures:orbit_deployed`、`unbound_megastructures:ae2_first_delivery` 等。事件类型和 subject 是开放协议，无注册表，合法但从未发生的事件进度为零。部署不算生产，订单不算出货，AE2 旧事件与桥事实分别查询。队友有首采资格不代表本人到过该维度。
- 项目条件只取当前有效工程。个人条件可通过 personal 前置接入 project 节点，反向同理。离队、换队、改目标后重新计算可达性，已领记录与个人授权独立保留。物品持有不能证明合成、到达、首采、生产或交易。

## 奖励与操作

无奖励自动完成。coin 需要 amount 正 long，每个节点最多一项。item、blueprint 要求注册物品 id 和 amount 1–2304。blueprint 直接交付图纸物品，路径需包含独立的 blueprint 或 schematic 单词，或在物品标签 `unbound_integration:blueprints` 中。不能填虚拟舰型。permission 只需 id，可用稳定 ID 或资源名，写入个人存档，不授予 OP 或原版命令权限。背包预检整单，空间不足不扣不发。金币使用本人和节点派生的固定收据。

| 命令 | 用途 |
| --- | --- |
| /ubintegration guide | 本人总览，含版本、工程、可领取数 |
| /ubintegration guide status <节点ID> | 本人状态和目标计数 |
| /ubintegration guide claim <节点ID> | 本人按当前版本领取 |
| /ubintegration guide permission <权限ID> | 查本人持久化授权 |
| /ubintegration guide inspect <UUID> <节点ID> | 权限 2 只读检查，不代领、不创建玩家 |
| /reload | 使用原版权限重新加载任务，错误见服务端日志 [U16] |

本阶段仅提供同步数据和操作，不替换星辰日志或实现界面。整包联测请用真实联动和旧世界核对。

## 下一工单的接口

所有类型在 `dev.modmind.unbound_integration` 下。客户端主线程使用 [ClientGuide](../src/main/java/dev/modmind/unbound_integration/ClientGuide.java) 和 [GuideModel](../src/main/java/dev/modmind/unbound_integration/GuideModel.java)。

- `ClientGuide.current()` 返回 `Optional<GuideModel.Snapshot>`。登录后等完整快照，空值表示尚未同步，断开清空。用 `!snapshot.opened()` 决定首次默认页，实际进入后调用 `ClientGuide.opened()`。不复用原生日志状态。
- `snapshot.chapters()` 是配置顺序，`nodes()` 为拓扑顺序的 Progress，`find(id)` 查不到返回 null。按 `progress.node().chapter()` 分章，用 `requires()` 反查后续和绘制跨章边。可按 title、description、category、links 和坐标做搜索、筛选、定位与跳转。shop 无目标时 id 为空串。
- `progress.counts()` 和 `node.goals()` 同序，当前值可超过阈值。状态 HIDDEN 为星点，LOCKED 为未满足前置，ACTIVE 为进行中，READY 为待领取，COMPLETE 为当前达成且已领取或无奖励。章节完成度按 `achieved()` 统计，含 READY。个人 `claimed()` 不替代当前工程条件。
- `ClientGuide.track(id)`、`untrack()`、`claim(id)`、`refresh()`、`opened()` 返回 boolean，表示能否发送。刷新请求重新计算，有变化才推送。以新快照的 `tracked()`（空串为无）、状态和服务端消息为准。不要在渲染循环发请求。
- 协议 `u16.1` 要求两端安装本版。C2S 仅操作、version、随机会话令牌、最长 96 字符节点 ID。接收者从连接取本人，成功重载、切工程、重连会换令牌。每人突发 4 次，每 5 tick 恢复 1 次。S2C 只发本人视图，最多 64 片，每片 64 KiB，总计 4 MiB。正常每 60 tick 轮询在线玩家，同轮工程去重。使用命令或操作时即时复算。
- 服务线程用 [GuideApi.hasPermission(MinecraftServer, UUID, String)](../src/main/java/dev/modmind/unbound_integration/GuideApi.java) 读个人授权。另查当前工程时用 `IntegrationApi.get(server).identity(actor)` 的有效成员与 projectId。管理员 inspect 读已有记录，不向离线玩家拉取新事实。

## 存档、回填与联测边界

主世界独立 SavedData 名 `unbound_integration_guide`，旧 `unbound_integration` 仍为 schema 2。登录从玩家 PlayerPersisted 子键 `unbound_integration:guide_wallet_v1` 核对本人收据、权限和未确认清单。已领取记录冲突会暂停该玩家开拓服务。金币收据为 `IntegrationApi.eventId("u16:reward", actor + "/" + nodeId)`。桥未确认时不提交物品或授权，恢复原奖励清单后按同一收据重试。跨模组与玩家档没有统一磁盘事务，异常断电或单独回滚某一存档仍需核对两侧收据。

sample、discovery 要求已登记的采集产物。已被共享授权者再次真实亲采时，U16 独立保存拾取凭据，不追加原工程首采。旧档无本人凭据的到访或亲采不能追认。item 为服务端观察到的峰值，两个采样点之间短暂持有可能不计。craft 依赖 ItemCraftedEvent，机器生产须走工程事实。图纸仅支持默认物品栈，不写舰型组件。戴森按主世界本人 UUID 字符串对应的 getSolarPanels() 记录已证明峰值。

离线 [U16Regression](../src/u05/java/dev/modmind/unbound_integration/U16Regression.java) 使用实际解析、历史索引、队伍服务、NBT、槽位分配和网络编解码，外部桥、玩家操作及结算失败由测试输入模拟。整包需验证真实配置注册名、旧世界、桥接和到账、多人切队重连、实际合成拾取、命令与热重载、客户端网络收发。界面、原生日志接入、HUD 和跳转留给下一工单。

