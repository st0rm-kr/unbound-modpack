# U29 模块交付和父包联测单

2026-12-14 · Unbound Equipment 0.1.0 · `unbound_equipment`

**模块构建及离线回归通过。** 未启动整包、真实客户端、专服或存档。下面的联测单列出父包应观察的结果，所有联测项均待执行。没有发布、修改父包或操作其他模块。

## 制品与证据

| 内容 | 记录 |
|---|---|
| 目标 | Minecraft 1.21.1，NeoForge 21.1.268，Java 21，构建入口为本模块托管 Gradle Wrapper |
| 发行包 | [unbound_equipment-0.1.0.jar](../build/libs/unbound_equipment-0.1.0.jar)，105,396 字节，入口 class 主版本 65 |
| SHA-256 | `6E18CA9F70B346F4A698A7FB0CA75174B8016D850A1667715C88931C4E447AE8` |
| 源码包 | [unbound_equipment-0.1.0-sources.jar](../build/libs/unbound_equipment-0.1.0-sources.jar)，仅作源码索引，测试和制图工具另见项目 |
| 源码包 SHA-256 | `9568FB7FE1A4D41DDA216F8EEAA63CAD0A8DC23D8738CAC7F3EAC30EF1449AA6` |
| 最终托管任务 ID | `5db4b4af-1b6c-4a95-8e14-e66767428c56`，completed，success=true，退出码 0。复用已编译类，重新执行 `processResources`、`jar`、`sourcesJar` 和 `u29Regression` |
| 创建上下文构建 ID | `0c7cc0e6-0cf9-4712-8d21-c9568012a8be` |
| 构建诊断 ID | `35342a58-6545-40e9-9753-d238f3506e65` |
| 回归 | `U29 PASS 5947 assertions`，`BUILD SUCCESSFUL`。[本次输出](U29-regression.txt) 与 [构建输出](../build/reports/U29-regression.txt) 相同，SHA-256 为 `26484061F1B0C39C4C6D24D59711F93AE2C7681FC0D4BBE71B6FC48465AC10F1` |

### U29 专服预加载返修

父包上报旧包 `C423E7F4…` 在预加载时出现 `Missing ModLoader`。回读新发行 JAR，确认 `META-INF/neoforge.mods.toml` 仅在根表开头增加 `modLoader="javafml"` 和 `loaderVersion="[4,)"`。保留 `unbound` 的 `[0.18.2]` 必需依赖（AFTER，BOTH）和 `unbound_equipment.mixins.json`，其中两个客户端 Mixin 类均在包内。

逐文件比对新旧发行 JAR，除该描述符外，其余 152 个文件的 SHA-256 全部一致。离线回归不经过完整 FML 预加载。父包工作台需用新哈希对应的发行包冷启动专服，确认预加载通过。

父包仅取发行 JAR。不要把源码包、构建测试夹具、内嵌库的临时展开文件或模块开发依赖重复放进 mods。

## 原生契约

- 按名称托管准备时平台未精确匹配。只读核对父包指定文件并在本模块内通过托管导入识别 CurseForge 项目 1750057、文件 10265851。前置关系在 [modmind.relationships.json](../modmind.relationships.json)，声明在 [neoforge.mods.toml](../src/main/resources/META-INF/neoforge.mods.toml)。依赖锁为 `unbound` 0.18.2，双方必需。托管工具同时解析了原生必需的 GeckoLib 4.9.6。本模块未加入额外玩法模组。
- 原始文件 `unbound-neoforge-1.21.1-0.18.2.jar` 的 SHA-256 为 `3275C013635A52E5797F7E71CA94F5F3715A6D0F5541DFAE7CE63D28A2B2F117`。没有精确源码匹配。依据 All-Rights-Reserved JAR 的描述符、公开接口、字节码调用关系与数据核对。公共接口位于 `META-INF/jarjar/unbound_pack.jar`，内层 SHA-256 为 `F86CF7966EF88B57A55D9CF84982D66F6092809230B17B060D0DF159DF76F1A3`。[build.gradle](../build.gradle) 在构建目录展开内层库供编译与回归使用。两份发行制品均不需重新分发依赖。没有移植第三方实现或美术。
- `me.moltea.unbound.api.life.Environment` 提供眼部空气、局部热度、重力和暴露读数。`Spacesuit` 使用原生独立槽的穿戴、供氧和 `SuitProtection` 判定。`LifeEvents.CLIMATE` 仅削减剩余冷热输入，`OXYGEN_USE` 在原生氧耗请求中节约部分消耗。没有写入氧量、取消伤害事件或屏蔽酸蚀和辐射。
- `Ships.of`、`Space.isSpace` 和载具状态用于避开驾驶及空间导航。`Travel.destinationOf` 供 IV 阶扫描。核查 `rocket.Worlds` 注册和 `refusal` 的路线、载具和小天体拒绝分支。月球为 LUNAR，火星和金星为 INTERPLANETARY，水星为 HEAVY，天王星和海王星为 DEEP_SPACE。没有假定普通火箭能到达所有登记天体。
- 五种材料都在对应 `worldgen/noise_settings`、`loot_table/blocks`、原生物品模型和采集标签中出现。甲烷冰位于天王星或海王星的 `bergs` 噪声条件。上述证据证明原模组具备这条数据路径，仍要在父包检验覆盖、任务锁、实际产地和航行。

## 实现与复查入口

| 项目 | 源码与验收重点 |
|---|---|
| 物品 | [编辑器注册](../src/main/java/dev/modmind/unbound_equipment/generated/ModMindItems.java) 的 26 个对象已按 ID 回读。编辑器 revision 30，四台仪器关联独立模型。请在物品与装备中编辑基础定义 |
| 数据和能力 | [入口](../src/main/java/dev/modmind/unbound_equipment/ModMindEntry.java)、[Gear](../src/main/java/dev/modmind/unbound_equipment/Gear.java)、[Rules](../src/main/java/dev/modmind/unbound_equipment/Rules.java)、[Refit](../src/main/java/dev/modmind/unbound_equipment/Refit.java) |
| 服务端 | [FieldConsole](../src/main/java/dev/modmind/unbound_equipment/FieldConsole.java)、[Expedition](../src/main/java/dev/modmind/unbound_equipment/Expedition.java)、[PhaseJump](../src/main/java/dev/modmind/unbound_equipment/PhaseJump.java)。沿用原版物品使用请求，服务端读取当前主副手和槽位。没有客户端上报目标坐标、能量或模块权限的自定义网络包 |
| 穿戴与照明 | [SuitModels](../src/main/java/dev/modmind/unbound_equipment/client/SuitModels.java)、[外观纹理](../src/main/java/dev/modmind/unbound_equipment/client/mixin/ShellTextureMixin.java)、[面罩](../src/main/java/dev/modmind/unbound_equipment/client/mixin/VisorMixin.java)。只在客户端应用，已静态核对当前映射下的纹理钩子与两次亮度调用。其他渲染模组改写相同方法时需实机排查 |
| 美术 | [制图源文件](../tools/DrawEquipment.java)、[图标及 UV 示意](U29-atlas.png)、[仪器几何投影](U29-instruments.png)。工作台图像连接缺少账号/API Key，Blockbench 正被另一前台工程占用。使用原创像素坐标、Java 穿戴网格和游戏 JSON 制作，没有切换前台或生成 bbmodel。图片为静态示意，面罩增亮不改变世界光照 |
| U30 | [玩家文档](U29.md) 末尾的精确 ID、槽位查询、[四阶标签](../src/main/resources/data/unbound_equipment/tags/item/tier_4.json) 和 [能量设备标签](../src/main/resources/data/unbound_equipment/tags/item/powered.json) |

在本模块重新执行托管构建即可经 `check` 运行 [Regression.java](../src/regression/java/dev/modmind/unbound_equipment/Regression.java) 和 [InstrumentSheet.java](../src/regression/java/dev/modmind/unbound_equipment/InstrumentSheet.java)。查找 `U29 PASS 5947 assertions` 与 `BUILD SUCCESSFUL`。本次 JavaExec 独立进程只引导注册表，使用空 FML 模组列表和 NeoForge 的注册、同步、能力事件。Unbound 五种材料用同 ID 占位物品参与配方测试，原生地形和掉落另读指定 JAR。没有加载完整 Unbound 生命周期，也没有创建玩家、区块或存档。

- 已跑 625 种四槽组合和 256 种阶位与模块掩码，检查缺件、混阶、超槽、低电量、冷热符号和外部属性保留。对独立栈测试并行持有时的余额隔离，不能替代双人联机。
- 对 8 个真实 FE 能力检查模拟接收、负数、速率、充满、禁止抽取、扣费失败、归零和 NBT 序列化。另测模块重复安装、非法件、拆卸顺序、双端扣款、换手降阶、缺模块、氧回收计数跨序列化和六类不安全落点。
- 26 份配方与 26 个解锁进度通过游戏编解码器，配方网络往返和实物合成格通过。15 个升级保留组件且无额外返还。校验四阶与供电标签、双语名称及图标。解析 4 个仪器模型，构建 8 个穿戴模型层。编辑器静态回读依次为 23、26、28、33 个几何元素。
- 发行 JAR 逐项比对资源并解析 JSON，得到 26 个配方、26 项进度、13 个物品标签、30 个物品模型 JSON、38 个 PNG、15 个 class。托管贴图问题列表为空。没有测试类、第三方类或内嵌依赖 JAR。
- 早期构建曾有托管 JDK 预检失败，探测 Java 21 和 javac 后托管矩阵恢复。回归进程补齐了 FML 空列表和 NeoForge 同步注册表初始化，修正了测试导入冲突。构建仍会提示部分旧 API 和 Gradle 弃用警告。没有改动宿主配置。

## 父包实机联测单 · 全部待执行

使用独立测试存档，记录种子、实际坐标、维度、游戏模式、原生宇航服槽、装备 ID、动作前后 FE 和氧量。先核发行哈希，再让客户端与服务端使用同一版本。以下坐标是搭建建议，**未验证地表高度**。按实际安全地面修正 Y，不要直接把人送入未知地形。正常航行到达行星后才建立对照点。

| 场景 | 操作 | 应观察到 |
|---|---|---|
| 单人生存和配方 | 主世界建议以 X=160、Z=160 的安全地面为中心搭 15×5 平台。用铜锭开图纸，先合 I 阶和两枚模块，再按文档逐件升级 | 初始无电，取得原生星球材料前不需要更高阶装备。检查继承名称、附魔、磨损、槽和 FE。工作台无第二份供体 |
| 充电与拆装 | 红石对空充电并测试父包已有 FE 充电器。装到满槽，再放重复、改名和越阶模块。空副手依次拆到空，再多拆一次 | 红石每次至多 4,000 FE，充满不吞粉。非法件不扣。每次仅退一枚，退回副手，不掉落复制 |
| 照明与穿戴 | 平台北侧建暗室，在同一视角装卸灯模块。切第三人称和两种玩家体型，查看四阶正背、蹲伏、游泳、原生外观开关，检查其他玩家视角 | 佩戴者视野增亮，无世界光源残留。手持模型比例、护肩、背包、天线与推进器可辨。卸甲或断电后恢复，已有夜视不被删除 |
| 疾跑和缓降 | 以平台脚底高度 H 为准，从 H+6 的安全测试台跳下，比较松开和按住 Shift，地面疾跑再换一件低阶甲 | 只在相应条件下扣电。混搭、卸甲或力竭后没有额外速度、持续缓降或残留授权 |
| 折跃正例 | 从 (160.5,H,160.5) 面向东，留空 8 格。只装空间模块，四件与主手依次用 III 和 IV，潜行对空右键 | 分别到 X=164.5 或 167.5，高度和维度不变。胸甲扣 400、仪器扣 600，3 秒内换另一阶仪器仍不能连跳 |
| 折跃反例 | 路中 X=162 立墙，或在终点挖坑、放岩浆、站另一名玩家。再试未加载边缘、世界边界、空手、副手持仪器、低阶仪器、混搭、无模块和乘骑 | 拒绝移动，失败不扣折跃费。检查没有强制加载、挤进方块、跳过领地拦截或重复结算 |
| 电量边界 | 用兼容充电器控制余额。也可把单份红石充入空仪器，做 85 次扫描余 600，再扫一次余 560。测试胸甲不足 400、仪器不足 600 和 0 FE | 任一余额不足两端都不扣。无电不扫描、不触发供电模块。普通防御和原生供氧保持 |
| 原生环境 | 在 `unbound:moon`、`mars`、`venus`、`mercury` 及 `uranus` 或 `neptune` 的落点 (X,H,Z) 建原生供氧舱。取舱内和舱外约 (X+12,H,Z) 两点，各采样 200 刻，以勘探仪实际眼部空气为准 | 逐项记录局部热度、暴露、酸蚀、氧耗与模块 FE。有氧区、原生防护已覆盖、无电和宇航服不全分别对照。冷热只减轻，酸蚀和辐射不获豁免。留有撤回路线，氧耗尽测试采用受控存档 |
| 进度与星舰 | 驾驶星舰、乘火箭、进入轨道再返回地面，检查原生控制、耗氧、燃料和航线拒绝信息 | 航线进度未绕过。驾驶无移动加成或抢控。着陆后重算授权，跨维不复制装备 |
| 飞行与其他授权 | IV 全套先试无模块，再装飞行模块。在 H+2 低空耗尽或卸甲，另测创造、旁观与父包已有飞行来源 | 低阶和无模块不授予。低于 24 FE 撤销本模块飞行。外部授权仍有效。检查无悬空踢出、自动起飞和跨维残留 |
| 两人专服 | A、B 同时穿两套相同 ID 的装备并查询、充电、折跃、交换主手和胸甲，A 死亡或退出，B 留在线上。记录保留物品规则，再重登 | 状态只回给本人，能量和模块随各自物品栈。无串号、重复掉落、错误撤销 B 权限或重登继承无依据的飞行 |

验收中请分开保留角色视角截图、服务端日志和存档前后物品记录。重点复查实际 Unbound 耗氧与热感事件、第三方渲染和移动限制、父包配方覆盖、联网同步与重登。模块级断言不能代替以上结果。
