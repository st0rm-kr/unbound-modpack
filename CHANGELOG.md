# 更新日志（Changelog）

本文件记录 **UNBOUND · 无垠星海** 整合包各版本的主要变更。

---

## [0.1.5] - 2026-12-21

### 🛠️ 修复与体验优化
- **环世界巨构全链路建造门禁与指挥台立项**：
  - 彻底移除环世界 3D 巨环模型的无条件渲染逻辑（`encodeRingworldHalo`），新增 `RingworldGate` 与 `RingworldSpaceMapMixin` / `RingworldAddonWorldsMixin` / `RingworldConcealMixin`，确保**所有巨构（含环世界）在建造前在宇宙中完全不存在、不可见、不可选、不可降落**；
  - 将环世界接入全息指挥台（选择太阳 → **宜居环轨** → 正式立项启动工程），通过质量投射器分 3 阶段运送建材施工（阶段 1~2 在太阳系逐步搭建骨架，阶段 3 竣工后开放星图标记与飞船天穹自由起降）。
- **彻底修复从太空降落行星时 Voxy 光影 `vxModelView` 编译报错**：新增 `VoxyLevelGuardMixin`，在 `Minecraft.setLevel` / `updateLevelInEngines` 头部（优先级 500，早于 Iris 维度管线重建）同步恢复 `VoxyConfig.enableRendering`，根除从太空切入金星/火星/主世界等行星时 `Solas Shader V3.9` / `Complementary` / `Bliss` 报 `undefined variable "vxModelView"` 并降级远景管线的问题。
- **补全烹饪与食材全量中文汉化**：在 `overrides/kubejs/assets/*/lang/zh_cn.json` 中补全 200+ 条未汉化菜肴、厨具与水产/肉类食材条目，覆盖 `Hybrid Delights`（全量 96 项）、`Ocean's Delight`、`My Nether's Delight`、`Cultural Delights`（补「水煮茄子」并修正「蔬菜寿司」笔误）、`Hands-On Fishing`、`Hearth & Harvest`、`L_Ender's Delight`、`Naturalist Feast`、`Hybrid Aquatic` 与 `Naturalist` 食材。

---

## [0.1.4] - 2026-12-21

### 🛠️ 修复与体验优化
- **Hands-On 3D 配方书默认展示全包工作台配方**：在 `overrides/config/handson_vanilla.properties` 中将 `book_recipes` 由 `auto`（仅显示原版解锁进度内的配方）改为 `all`，打开工作台 3D 配方书即可直接浏览与拼音搜索全包所有模组的标准工作台合成配方。

---

## [0.1.3] - 2026-12-21

### 🛠️ 修复与体验优化
- **Hands-On 3D 配方书展开时自动避让左侧 JEI 书签栏**：实机测试发现当玩家收藏超过 4 排 JEI 书签且同时展开工作台左侧 3D 配方书时，二者在左侧区域存在重叠风险。新增 `HandsOnBookState` 与 `HandsOnRecipeBookStateMixin` 实时检测 3D 书本展开状态：书本合上时完整展示左侧 JEI 书签栏，点开 3D 书本时自动暂时收起左侧书签栏彻底避免遮挡与误点，合上书本后立即恢复，右侧 JEI 物品栏全程常驻不动。

---

## [0.1.2] - 2026-12-21

### 🛠️ 修复与体验优化
- **修复 Hands-On 工作台界面隐藏左侧 JEI 书签栏**：`Hands-On Vanilla` 的 JEI 屏幕布局原本将 `guiLeft()` 硬编码为 `0` 导致左侧可用空间为 0、JEI 自动隐藏书签栏；现通过 `HandsOnJeiBookmarkLayoutMixin` 在屏幕左侧预留对称边距（至多 22% 屏宽，同时保持右侧 JEI 物品栏边界不变），在 Hands-On 工作台界面也能正常查看与点击左侧 JEI 书签。

---

## [0.1.1] - 2026-12-21

### 🛠️ 修复与体验优化
- **Hands-On 全系 3D 配方书接入拼音搜索**：在 `unbound_integration` 中新增 `PinyinSearchHelper` 与 3 个轻量 Mixin（`DiegesisBookSearchMixin`、`HandsOnVanillaBookSearchMixin`、`HandsOnDelightBookSearchMixin`），桥接 `Just Enough Characters` 拼音引擎，工作台/切石机/织布机/农夫乐事厨锅/家具台左侧 3D 书本搜索栏现已原生支持拼音首字母（如 `tzbb`）、全拼与多词空格搜索。

---

## [0.1.0] - 2026-12-21

首个基线版本（`0.1.0`）里程碑，完成全包 246 个模组整合、四大自研模组核心功能、顶级画质适配与「无垠日志 + FTB 模组百科」双轨任务指引闭环。

### ✨ 核心新增
- **四大自研原创模组**：
  - `unbound_mega` & `unbound_mega_api`：六座独一无二的多层硬科幻轨道巨构（近地双环星港、戴森聚能塔、虚空裂隙锚塔、恒星奇点熔炉、地幔穿刺钻井、行星轨道采集港）、无刷怪宜居**环世界（Ringworld）**维度（支持星舰自由冲出大气层往返太阳系）、**量子磁悬浮电梯**（极简数字楼层盘 + 平滑升降动画）、轨道物流与战术呼叫终端。
  - `unbound_equipment`：宇航服模块化改装台、恒星扫描仪与无垠终极战甲。
  - `unbound_integration`：**无垠日志 v15**（22 章节 · 227 任务节点 + 全服巨构共建进度页）、**开局赠送精妙背包**、46 格超大饰品栏、**胡萝卜的滋味无上限叠血定制**（每吃 1 种没吃过的新食物立刻永久 +1 滴血 / 半颗心，血量与美食种类完全无上限）、全包中文本地化补全。
- **双轨引导与任务百科**：
  - 安装 **FTB Quests (NeoForge 2101.1.42)** 并原创编排 **4 大分组 · 9 章节 · 76 篇零前置模组玩法百科**（`overrides/config/ftbquests/quests/`），覆盖欢迎与双书分工、三阶仓储（含 Tom's Simple Storage）、机械动力与生物科技、AE2 与能源、Unbound 航天与六大巨构、神化与寂静装备、TaCZ 现代军工、永恒之门与三界 Boss、美食与陆空载具；**零前置解锁、零奖励发放**（全部奖励收编至无垠日志）。
- **玩法生态扩充（共 246 个 Mod）**：
  - 联机实用指令：新增 **FTB Essentials (2101.1.10)** 并预调优默认参数（开放 `/back`、每人 5 个 `/sethome`/`/home`、`/tpa`/`/tpahere`、`/spawn`、`/warp`、`/rtp` 等全套生存与联机传送指令）。
  - 完整机械动力 6.0 生态（新增 **机械动力：生物科技 Create: Biotech**、附魔工业、蒸汽与铁轨、工厂物流、集成农业等）。
  - 完整三阶仓储梯队：新增 **Tom's Simple Storage（汤姆的简易存储）** 满足前期/休闲零门槛联机检索与合成，衔接机械动力库存物流与后期 AE2/ExtendedAE。
  - 装备与战斗大成：神化 + 通量神化 + 寂静装备 + 机素防护 + 百兵谱 + 灾变武器 + **永恒之门（Gateways to Eternity）** + **TaCZ 三大军械枪包**（Applied / Cyber / Create Armorer）+ 卓越战备 + 模块化傀儡。
  - 陆空载具与世界大修：Automobility、Immersive Aircraft + Man of Many Planes、Tectonic + Terralith + Incendium + Nullscape + When Dungeons Arise + Seven Seas + Lootr。

### 🎨 画质、中端机流畅默认档与 AMD 兼容升级
- 迁移至 **Voxy（Roxy 1.21.1 社区版）** 超远视距 + **MetalUpscaler**（NVIDIA DLSS / AMD 自动回退 FSR，默认 `NATIVE_AA`）。
- **默认画质调优为大众流畅档（防止中端机进服卡顿）**：默认关闭光影（`enableShaders=false`）、实渲染视距 10 区块 + 模拟距离 8 区块 + Voxy 远景 16 sections / 后台生成半径 20；`ComplementaryUnbound` 预设调整为平衡中档（高配玩家可在光影选项一键拉满 High/Ultra）。
- **AMD 显卡专项兼容**：将 `Flywheel` 后端默认切换为 `flywheel:instancing` 彻底解决 A 卡机械动力与 Roxy 的 Indirect 渲染冲突，并预静默 Windows 下无意义的 `amd-hyperz` 启动弹窗。
- 精简并深度适配 **4 款顶配光影**（`ComplementaryUnbound + EuphoriaPatches`、`Photon v1.4`、`Bliss Voxy`、`Solas V3.9`），实现太空巨构维度开启光影同时保留 Unbound 深空银河效果，零残影、零穿模。
- 优化 **Physics Mod Pro** 默认配置：关闭方块破坏碎屑以及高 GPU 负载的海浪、体积烟雾与火焰 VFX，保留轻量的物品/披风/旗帜/藤蔓/雪地脚印物理，高配玩家可在设置中随时开启。

### 🛠️ 关键缺陷修复
- 修复 **无垠日志** 5 个旧失效任务 ID，并补齐全包所有玩法 Mod 的任务指引（升级至 v15，227 节点，0 无效 ID）。
- 修复 **无垠日志 / 星辰日志** 在开启 DLSS 帧生成（`MetalUpscaler`）时背景星云 Alpha 通道被覆盖导致透出底层 3D 世界画面的渲染问题。
- 修复 **Voxy World Gen V2 × C2ME** 在切换或重进单人存档时因残留旧服务器区块票据引发的 `ConcurrentModificationException: Async update chunks` 服务端崩溃。
- 解除 Iris 光影快捷键 `K` 与 Unbound 上下飞船快捷键的冲突。
- 移除导致跨维度崩溃的 Create: Aeronautics 套件，确保主世界 ⇄ 环世界 ⇄ 太阳系往返稳定零崩溃。
