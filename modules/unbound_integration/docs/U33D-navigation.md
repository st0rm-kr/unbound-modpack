# 公共工程与专网导航

Unbound Integration · Minecraft 1.21.1 · NeoForge 21.1.268 · Java 21 · `unbound_integration`

本次在 [U33D-actions](U33D-actions.md) 已验收版本上合并入口。起始 JAR 的 SHA-256 为 `4b64176ee8621bb14444f70d9293bb9b50c3688cd23d11cab0e29a02ba07e9a1`。旧文档中关于 `/ubterminal` 根命令和专网建站的说明以本页为准。

## 玩家路径

| 入口 | 目的地 | 权限 |
| --- | --- | --- |
| `/ubterminal`、`/ubterminal engineering`、`/ubengineering`、`/ubrefinery engineering` | 公共工程目录 | 无团队也能打开。四条命令共用服务端处理函数，不先取个人工程、仓库或精炼数据。 |
| 右键星际工业终端或成型全息指挥中心 | 现场目录或星图 | 管理服务只认当前有效的实体会话。 |
| 公共工程 → 专网 → 工业专网 | 工业站、采集设施、接收端、运输航线 | 私有快照与操作按本人有效工程重新鉴权。 |
| 公共工程 → 专网 → 精炼专网、工业页的精炼站、`/ubrefinery` | 炉体、配方、队列、运行数据 | 沿用精炼专网权限。未授权或桥缺失时不展示私人数据。 |

工业首页与未建精炼站的「前往选轨」打开公共工程。点「全部状态」筛选「建设入口」，选择天体和候选轨道，依次点「选轨报价」「开工预览」「确认开工」。跳转本身不选轨、不报价、不扣料。专网仍能解析旧建站报文，服务端在交给业务桥前拒绝建站，包括尚无设施编号的精炼站。已建精炼站保留升级及原有的公共实例冲突检查。

工业首页和精炼页左上角的「公共工程」（窄屏为「工程」）返回远程目录。工业子页「返回」仍逐级返回。专网不可用时仍能回到公共工程。即便仍站在方块旁，若要再次管理现场设施，也需重新右键。原有十 tick 打开冷却保留。

## 会话边界与兼容

- 新页通过连接与打开冷却检查后，服务端先撤销旧目录、待处理请求和管理授权，并移除两类旧专网会话，再读取新页。无需等待客户端关闭包。专网回调切页后，原会话无法继续写入或下发过时回包。
- 从公共页进入专网时，服务端核验玩家实例、连接、活动记录、原票据、空闲期限及实体入口条件。旧授权不能通过切页、修复结构、回到范围内、换回原维度或同 UUID 重登恢复。空闲达到 6,000 tick 时，即使尚未轮询清理也拒绝导航。
- `EngineeringAccess.open(ServerPlayer): int` 只新建远程目录。原 `public static UUID physicalSession(ServerPlayer)` 保持只读。保留公共目录、星图详情、管理服务、工业和精炼的协议、包字段及握手版本。没有增加依赖、存档字段、设备注册或物资结算逻辑。
- 业务仍由原服务处理。保留货物与在途状态、接收端登记、投煤与实际能源读数、航线配置与退货、精炼投料与充电、自动加工、仓网及订单。保留 `/ubintegration orders` 等非冲突命令。未更改配方、奖励、现场设备或游戏规则。

## 变更文件

| 职责 | 文件 |
| --- | --- |
| 命令与公共会话 | [ModMindEntry.java](../src/main/java/dev/modmind/unbound_integration/ModMindEntry.java)、[EngineeringAccess.java](../src/main/java/dev/modmind/unbound_integration/EngineeringAccess.java)、[ServerIntegration.java](../src/main/java/dev/modmind/unbound_integration/ServerIntegration.java) |
| 专网会话、旧建站拦截、失效提示 | [TerminalServer.java](../src/main/java/dev/modmind/unbound_integration/TerminalServer.java)、[ConsoleSession.java](../src/main/java/dev/modmind/unbound_integration/ConsoleSession.java)、[TerminalSession.java](../src/main/java/dev/modmind/unbound_integration/TerminalSession.java)、[RefinerySession.java](../src/main/java/dev/modmind/unbound_integration/RefinerySession.java) |
| 公共页和两个专网页 | [EngineeringScreen.java](../src/main/java/dev/modmind/unbound_integration/client/EngineeringScreen.java)、[TerminalScreen.java](../src/main/java/dev/modmind/unbound_integration/client/TerminalScreen.java)、[RefineryScreen.java](../src/main/java/dev/modmind/unbound_integration/client/RefineryScreen.java) |
| 命令、旧精炼报文及私有业务回归 | [U33CRegression.java](../src/u05/java/dev/modmind/unbound_integration/U33CRegression.java)、[U22Regression.java](../src/u05/java/dev/modmind/unbound_integration/U22Regression.java)、[U33DRegression.java](../src/u05/java/dev/modmind/unbound_integration/U33DRegression.java)、[NavigationRegression.java](../src/u05/java/dev/modmind/unbound_integration/NavigationRegression.java) |
| 隔离服真实路由与拒绝越权 | [ConsoleGameTest.java](../src/gametest/java/dev/modmind/unbound_integration/ConsoleGameTest.java) |

## 本地验证

2026-12-15 17:08:21（北京时间），模块托管构建 `ad4f5887-75ca-41b4-8c29-7319d030ea06` 完成，`success=true`，退出码 0。[运行 JAR](../build/libs/unbound_integration-0.1.0.jar) 为 592,553 字节，SHA-256 为 `f2c95c068df95022a28e2c90c79da889089bbddf844eb5f3b8dacd10faf5c189`。

| 证据 | 结果与范围 |
| --- | --- |
| [托管构建日志](../.modmind/builds/minecraft-test-build.log) | 16 份回归报告合计 1,133 项通过，含下列 27 项。21 个 Gradle 任务中执行 18 个，3 个已是最新。 |
| [专网导航 27 项](../build/reports/u33d/navigation.txt) | 生产会话配模拟业务桥。工业 12 种、精炼 7 种请求逐一比对原文，重放不重复转交。另查库存、长整型能源、仓网、撤权、换工程及两种旧建站拦截。 |
| [工业 117](../build/reports/u20/regression.txt) · [精炼 173](../build/reports/u22/regression.txt) · [订单 48](../build/reports/u14/regression.txt) | 保留原私有业务与快照回归。精炼改为拒绝旧建造包，随后从刷新读取外部已建成的快照。 |
| [公共 133](../build/reports/u33c/regression.txt) · [目录与星图 81](../build/reports/u33d/regression.txt) · [管理 90](../build/reports/u33d/actions.txt) | 命令树、公共与私有票据隔离、选轨、管理授权、目录投影与布局逻辑。 |
| [隔离服日志](../.modmind/builds/runGameTestServer-1797325663006.log) · [现场管理回执](../build/reports/u33d/gametest.txt) | 17:08:00，NeoForge GameTest 必需用例 1/1 通过。原双人场景中两处入口各提交一次，覆盖拆件、8 与 8.01 格、换连接、重载及登出。临时世界首次启动记录缺少 server.properties，未影响用例通过。 |
| [同一 GameTest 内的导航检查 20 项](../build/reports/u33d/navigation-gametest.txt) | 真实命令分派和下行载荷。无团队且团队服务暂停时，四条命令均发出公共 OPEN 和 REMOTE，未打开专网。用真实方块交互、嵌入连接的模拟玩家及同 UUID 新连接，检查原地、拆除、超距、换维、重登和精炼直达六条往返路径。另查超时、缺桥拒绝、个人授权登记与充电、写前切页和旧票重放。专网跳转调用服务端处理方法，未模拟客户端点击。 |
| [成品检查 18 项](../build/reports/u33d/navigation-package.txt) | JAR 内容、两套方块资源、页面与缺桥提示的内部编号、两处旧建站常量、公开方法描述符、五个网络注册版本。无测试结构、回归类或 Mega 实现。 |

## 留给整合包工作台

本轮仅在模块内使用临时世界和测试提供方。未启动客户端或整合包，未改其他模组。请在整包核对中文按钮与悬停、窄屏缩放、实际桥返回的文字、真实多人换队、报价与扣料、能源与库存变化、航线收发和退货、仓网任务与订单持久化。公共管理的真实令牌与退款结算也需由整包联调确认。
