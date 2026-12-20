# R09 Integration 性能对照与 R10 模块回归

2026-12-16，本地 Unbound Integration。Minecraft 1.21.1、NeoForge 21.1.268、Java 21、`unbound_integration` 和原产物版本 0.1.0 保持不变。只改本模块。没有启动客户端、整包或原存档，没有上传发布。

## 结论与范围

原生新角色的地球目录符合这次实测。一个容易漏掉的情况是太阳。Space 的太阳没有目的地和发现键，Sky 却有独立的 `body/sun`。修复前，B 取得该记录后 Sky 返回 true，旧目录仍记为未发现。现已只在这类重合项上读取本人的 Sky 记录。[复现](r09/sky-before.txt) 和 [修复后的双人记录](r09/native-progress.txt) 分别保留了两次结果。

[普通与潜行入口](../src/main/java/dev/modmind/unbound_integration/IndustrialConsoles.java) 沿用旧方块、原配方、8 格、视线、已加载区块和中心 3×3 结构检查。普通右键仍调用可选 `MegaTerminalBridge.open(ServerPlayer, BlockPos)`，只有类不存在时才走旧入口。拒绝、异常和签名错误都不降级授权。潜行分支直接交给原 `openAt` 检查一次。保留原命令、物理会话 UUID、桥签名和管理令牌边界。没有增加 Core 或其他模组依赖。

### 会话、网络和权限

- [公共会话](../src/main/java/dev/modmind/unbound_integration/EngineeringAccess.java) 每 tick 检查当前玩家、连接、世界和实体锚点，避免同一空闲 tick 重复检查结构与视线。无操作时仍每 10 tick 复核原生进度。有效请求、排队执行、桥调用和发送前保留授权检查。异人或旧票据先丢弃，不触发桥读取、续期或写入。
- [专网](../src/main/java/dev/modmind/unbound_integration/TerminalServer.java) 继续读取有效工程、成员资格、当前公私行和线路两端，关闭也要匹配完整票据。迟到的 ACK 在原页面已关闭时用轮换后的票据关闭会话。服务端换维度、重生、退出、重载与停服清理会话，客户端页面同时绑定连接、玩家和世界。没有跨查看者、跨存档或跨重连的共享授权缓存。
- [逐人过滤](../src/main/java/dev/modmind/unbound_integration/ViewerProjection.java) 只记当前会话各路径的上一份成功结果。每次仍取最新桥响应。目录按原始正文完整相等判断，星图还要求对应的已过滤 v1 相等。公开原文上限为每路 262,144 个 Java 字符，较大输入仍按原协议校验处理。工业专网比较完整解析快照及新读取的公共 UUID 对照表，超过 512 条公共行不保留。权限变化使整个会话失效。修订号、名称和哈希均不能单独授权。
- [协议](../src/main/java/dev/modmind/unbound_integration/EngineeringNetwork.java) 保持原通道。两端同时支持可选的 `engineering_poll`、`engineering_unchanged` 才使用短回执。自动刷新仍每 100 tick 发起，手动 F5、管理、写入、旧端和缺失星图走全量路径。服务端比较同一会话紧邻回执的完整 v1、天体和详情。只在内容相同且 tick 未倒退时返回新票据和当前 tick。客户端须正在等本次轮询，且会话、下一序列及新票据都匹配。失败和失效不会复用旧授权。仅 tick 改变时仍解析并过滤新 v2，节约的是传输与客户端重建。
- [星图](../src/main/java/dev/modmind/unbound_integration/client/EngineeringMap.java) 复用相邻轨道线段端点，按原优先级在几何变化时排序标签。[光栅化](../src/main/java/dev/modmind/unbound_integration/client/StarProjection.java) 剔除确定在同一侧屏外的线段，保留粗线边缘及跨边界的采样相位。深度和拾取结算后，只合并相邻行同色且左右端点均相同的矩形。没有删天体、减轨道分段、减动画刷新率或缩小拾取范围。
- [旧终端](../src/main/java/dev/modmind/unbound_integration/client/TerminalPaint.java) 的能量环及行图标传入弧度，原通用函数又乘以整圈角度，导致重复覆盖和错误的部分环。终端改用本地弧度绘制，按半径控制弦长。此项修正会改变弧线外观。通用 Guide 绘制、独立《无垠日志》、FTB 任务、奖励与资源均未改动。

## 同场景实测

基线托管构建 `c12ee6e9-2ae6-40bd-b23f-2129da32200d` 在生产改动之前完成，原始正式 JAR SHA-256 为 `127c47bf2c5993de500c4208bf0e2cc8126073826e003a89c8f916583cea343d`。[初始文件清单](r09/before.sha256) 覆盖 167 个源文件、测试文件、资源和配置。[改前采样](r09/before.txt) 与 [改后采样](r09/after.txt) 记录原始整数和单次耗时。

固定 48 天体、165 设施，地球 24 轨，其余每体 3 条。合成桥提供相同且静止的输入。A 仅见地球 24 行，B 见全部 165 行。每个查看者独立运行 1,000 tick，公共工程打开一次并自动刷新 10 次，工业专网打开一次并轮询 25 次。计量生产 StreamCodec 实际编码后的 writerIndex，并执行解码检查。字节数不含通道 ID、Minecraft 包头、压缩、加密和 TCP。每列均为改前 → 改后。

| 指标 | A | B |
| --- | ---: | ---: |
| 公共目录桥读取次数 | 11 → 11 | 11 → 11 |
| v1 过滤构建 / v2 过滤构建 | 11 / 11 → 1 / 1 | 11 / 11 → 1 / 1 |
| 公共下行包数 | 22 → 12 | 44 → 14 |
| 公共下行字节 | 119,405 → 11,335 | 878,284 → 80,324 |
| 公共上行字节 | 600 → 400 | 600 → 400 |
| 工业桥读取 / 工业过滤构建 | 26 / 26 → 26 / 1 | 26 / 26 → 26 / 1 |
| 工业下行包数及字节 | 1 包 6,879 → 1 包 6,879 | 1 包 45,199 → 1 包 45,199 |
| 两路径文本安全检查调用 | 5,871 → 366 | 40,745 → 2,575 |

工业专网原先就会抑制相同 SYNC，本轮没有把该行为算作新增收益。合成会话的 `guardCalls` 仍为 1,022 次。它直接驱动 EngineeringSession，不包含服务端入口层，入口层另用 GameTest 计数。动态桥、更大数据、无星图、无公共服务或旧客户端的节省幅度可能更小。没有按这个静止场景推算整包带宽、帧率或 TPS。

### 远近绘制

同一 330 × 292 区域，原点 (12,60)，初始 yaw 0.32、pitch 0.73。从原缩放分别输入 −4、+7 档。远景为 48 天体同一星系，近景为 24 轨地球、选中首设施。每档 12 帧，首帧固定，后 11 帧各旋转 (2,−1)，时间步 50 ms。逐帧从生产几何展开所有像素，拾取按横纵 3 像素间隔走生产 hit。每档线段数均为 34,560。四边形数为轨道和球体的已合并几何，不含界面文字。

| 指标 | 远景 | 近景 |
| --- | ---: | ---: |
| 投影调用 | 70,848 → 36,000 | 69,996 → 35,436 |
| 写像素尝试 | 120,501 → 120,501 | 536,635 → 350,293 |
| 四边形 | 29,732 → 25,553 | 147,574 → 133,757 |
| 改前后像素 CRC32 | 3352148926 | 3247762604 |
| 改前后拾取 CRC32 | 2520585921 | 98125969 |

旧终端单独驱动 60 帧，主站半径 21、50% 能量，列表每帧 8 个无物品图标的行。计数点为实际通过长度判断、即将提交至 GuiGraphics 的线段。主站弧线 27,840 → 3,780，列表弧线 39,360 → 7,200。没有运行客户端、GPU 计时或截图。像素与拾取一致性仅指上述三维星图样本。


## 双查看者与原生判定

依赖准备按名称没有匹配到 Unbound。沿用项目关系中已锁定的本地 0.18.2，未下载或替换依赖。外包 SHA-256 为 `3275c013635a52e5797f7e71ca94f5f3715a6d0f5541dfae7ce63d28a2b2f117`，内层 unbound_pack.jar 为 `f86cf7966ef88b57a55d9cf84982d66f6092809230b17b060d0df159df76f1a3`。按本地公开声明、字节码和游戏运行值复核 API 1.7.0。

[ViewerProgress](../src/main/java/dev/modmind/unbound_integration/ViewerProgress.java) 保留起始地球。Travel 目的地按本人 `Journal.has` 分别读 `discovery()` 和 `landingKey()`。Space 有目的地时映射到对应 Travel 记录，独立非空键按本人记录读取。无键的 `Space.discovered` 默认可见，不能证明玩家发现。独立 Sky 发现、星际地点记录与到访、`Spectral.hasIdentified` 的光谱分析分别处理。光谱单独存在不开放目录，靠近 Space 物体也不会生成抵达。工程目录的采样标签仅表示原生光谱分析，原有亲采矿物凭据另行判定。

[隔离 GameTest](../src/gametest/java/dev/modmind/unbound_integration/ConsoleGameTest.java) 使用真实 Unbound 注册表和两名带内嵌网络连接的 ServerPlayer。测试中只给指定查看者写入原生 Journal 记录。未在生产端增加发放进度的逻辑。真实 Core 和私网提供方由测试桥代替。未执行玩家实际飞行、着陆、采矿与光谱仪操作。

- 71 条合并状态中，逐个核对 59 个 Space 对象。40 个映射到 Travel，1 个有独立键，18 个没有目的地和发现键。A 初始工程目录只有地球，B 取得 `body/moon` 后见地球与月球。B 的 `world/moon` 抵达记录会废止旧票据，后续月球光谱只改变 B。太阳只有光谱时依旧隐藏，取得 `body/sun` 后 B 可见。独立 `space/thalassia_mouth/found` 只改变 B 的发现状态。
- [原生改前](r09/native-before.txt) 和 [改后](r09/native-after.txt) 分别记录 A 的物理中心、B 的远程命令在相同 200 次空闲 tick 和每人 100 次互换票据请求下的结果。用覆写后调用父类的 `isSpectator()` 计数观察入口检查次数。它不能代表 Journal 查询总数。空闲调用 A 从 800 降到 200，B 从 400 降到 200。异人票据 A 从 400 降到 0，B 从 200 降到 0。两个版本均无额外出包、写入或票据轮换。
- [原生授权明细](r09/native-progress.txt) 覆盖新旧协议共存、错误 UUID、重放、原生记录改变后排队请求失效、专网伪造关闭及写入前撤权。[旧入口和身份](r09/physical.txt) 与 [导航](r09/navigation.txt) 覆盖两种方块、配方与掉落、8 格和 8.01 格、缺件、拆除、资源重载、退出、重连、换维度、旧令牌及物理身份。停服清理由服务端生命周期代码检查，未做跨两次真实进服的客户端验收。

## 耗时噪声

单次独立 JVM 或服务端运行中用 `System.nanoTime` 取差，单位为毫秒。A 先跑，包含类加载等首次成本。没有多轮预热、分位数或负载控制。时间只用来复核采样条件，回归判据使用上面的计数、字节和校验值。

| 采样段 | 改前 | 改后 |
| --- | ---: | ---: |
| A 两种会话合计 | 594.1281 | 555.2322 |
| B 两种会话合计 | 102.0895 | 34.8292 |
| 远景 prepare 共 12 帧 | 31.1994 | 28.1372 |
| 近景 prepare 共 12 帧 | 25.0522 | 19.8629 |
| GameTest 空闲 200 tick | 4.8034 | 3.9242 |
| GameTest 各 100 次异人请求 | 16.7317 | 0.0504 |

## 复现与交付

1. 保留本模块既有依赖、Gradle Wrapper 和 Java 21。复测旧版本时使用独立的模块副本，不带原存档、构建输出或运行目录。该副本的 `src/r09` 只取 [基线归档](r09/baseline-sources.zip) 中的文件，按相对路径覆盖副本内其余同名文件。归档包含当时的构建配置、计数器、GameTest 与生产源文件。它没有打包依赖，勿直接覆盖工作项目。用于前后对比的 19 个改动生产文件已与最初清单逐一核对 SHA-256。
2. 对旧副本和当前项目分别运行 ModMind 托管构建。[r09.gradle](../r09.gradle) 把 `r09Regression` 挂到 `check`，仅在独立 JavaExec 中给 ViewerProjection、StarProjection 和 GuidePaint 的构建副本加计数器。以 [会话探针](../src/r09/java/dev/modmind/unbound_integration/R09Regression.java) 和 [绘制探针](../src/r09/java/dev/modmind/unbound_integration/client/R09Map.java) 驱动实际处理路径。采样输出位于 `build/reports/r09/sample.txt`。工业合成输入使用空的公共 UUID 表，另有公共行冲突测试，未计入真实 Core 读库或联网成本。
3. 当前构建再由 [R10Regression](../src/r09/java/dev/modmind/unbound_integration/R10Regression.java) 读取改前原始数据，校验相同输入、可见行、读取次数、像素、拾取及目标计数变化，并回环验证刷新和拒绝路径。[58 项实测及行为断言](r09/regression.txt)、[R01–04 的 24 项回归](r09/r01-04.txt) 和 [独立书本检查](r09/journal.txt) 都通过。书本仍为 19 章、143 个节点、168 条边。封装检查确认 JAR 内日志数据与原 U37 目录文件逐字节相同。
4. 两边都只在本模块运行托管矩阵 `gametest`，核对 `build/reports/r09/native.txt`、`build/reports/r01-04/native.txt` 和 `build/reports/u33d`，再检查正式构建产物。基线 GameTest 日志为 `runGameTestServer-1797376944769.log`。改后日志为 `runGameTestServer-1797377505999.log`，必需测试 2/2 通过。专网正常关闭改为同时匹配玩家与原会话后，已用最终源码完成[双查看者复跑](r09/final-gametest.txt)。日志 `runGameTestServer-1797378243037.log` 显示 2/2 通过，托管矩阵耗时 25.302 秒。测试编译输出的 `TerminalServer.class` 与正式 JAR 内同名类逐字节一致。原生计数和对象清单的 65 行非计时数据全部一致，原生进度、物理入口和导航报告均与前次逐字节一致。上表仍保留首组对照的耗时。
5. 最终托管构建 `f3f4cf8d-c880-4748-8a49-6b94642bffbe` 成功。核验见 [构建和封装记录](r09/verification.txt)。[正式 JAR](../build/libs/unbound_integration-0.1.0.jar) 共 761,113 字节，SHA-256 为 `6cd41f40c29a845fdddea47dea42fc024f50f6a09992af337d2bf4e4c5204b51`。未打入计数器、测试桥或 GameTest。

整包工作台仍需核对实际 Core 与客户端协商、原生玩法推进、星图远近画面和点击、旧终端弧线及实际网络负载。本模块的运行证据不覆盖这些项目。
