<div align="center">

<!-- HERO BANNER -->
<p align="center">
  <img src="docs/readme/banner.jpg" alt="UNBOUND · 无垠星海 Banner" width="960" />
</p>

# 🌌 UNBOUND · 无垠星海

**一款以「星际航行 · 太空巨构 · 深度科技工业 · 极致光影」为核心的 Minecraft 1.21.1 NeoForge 大型联机整合包**

<!-- PROJECT SHIELDS -->
<p align="center">
  <img src="https://img.shields.io/badge/Version-0.4.45-blueviolet?style=for-the-badge" alt="Version 0.4.45" />
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-5cb85c?style=for-the-badge&logo=minecraft&logoColor=white" alt="Minecraft 1.21.1" />
  <img src="https://img.shields.io/badge/Loader-NeoForge%2021.1.268-f0ad4e?style=for-the-badge" alt="NeoForge 21.1.268" />
  <img src="https://img.shields.io/badge/Java-21-007396?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Mods-316-ff69b4?style=for-the-badge" alt="316 Mods" />
  <img src="https://img.shields.io/badge/Foods-3077%2B%20Dishes-ff8c00?style=for-the-badge" alt="3077+ Dishes" />
  <img src="https://img.shields.io/badge/Quests-227%20Nodes%20%2B%20FTB%20Wiki-00bfff?style=for-the-badge" alt="227 Quest Nodes + FTB Wiki" />
  <img src="https://img.shields.io/badge/Self--Authored%20Mods-5-ff7f50?style=for-the-badge" alt="5 Self-Authored Mods" />
</p>

<p align="center">
  <a href="#-核心特色">核心特色</a>
  ·
  <a href="#-自研太空巨构与实机展示">实机展示</a>
  ·
  <a href="#-核心模组生态">模组生态</a>
  ·
  <a href="#-双轨引导无垠日志--ftb-模组百科">双轨引导</a>
  ·
  <a href="#-上手指南">安装与配置</a>
  ·
  <a href="CHANGELOG.md">更新日志</a>
</p>

</div>

> [!IMPORTANT]
> 当前版本为 **`0.4.45`**（**星海百味版 · 316 Mods：认知 ⇄ 液态经验原生管道双向互通 + CEI 灌注机崩服修复 + 闲手诅咒可附魔**）：全包 **316 个 Mod · 3,077+ 种可食用食物 · 550+ 道炒锅菜肴 · 1,335 件商行商品**，现已全链路打通 **Cognition 认知（`20 mB = 1 XP`）⇄ 机械动力液态经验（`1 mB = 1 XP`）** 原生管道双向 20:1 无损互通（支持经验方尖碑、CEI 烈焰人附魔室/锻造室/打印机/经验舱口/灌注机/经验灯笼与 Create: Biotech 经验泵/经验母岩/唤魔者附魔室，并附工作盆搅拌换算配方与 CEI 灌注机 `ApothicEnchanting 1.6.4` 崩服修复），已将植物盆无损采集专属附魔 **「闲手诅咒（`botanypots:idle_hands`）」** 补入 `#minecraft:in_enchanting_table`（神化附魔台直接可附），新增 `CeiApotheosisPonderFixMixin` 修复 **Create: Enchantment Industry 2.4.2 × Apotheosis 8.9.0** 导致的鼓风机思索动画崩溃，为 ExtendedAE **ME装罐机** 内置 **空玻璃瓶 + 250 mB 水 ⇄ 水瓶** 双向自动灌装与 **181 条 JEI 流体灌装/排空配方页**，修复 `炉火与丰收` 与 `Easy Brewing 1.3.1` 的药水堆叠冲突，并搭载 **`DungeonsDelightRottenHeartSyncMixin` 线程安全补丁** 根治单人服务端死循环卡死；FTB 百科扩展至 **11 章 97 节点**（含 **Unbound 机械与工业设备全览** 独立章），近期功能模组全量 **100% 简体中文汉化**；同时内置 **附魔台免费「↻ 刷新」按钮**、**亚麻纤维加工打通**、**ME Requester 1.5.1**、**34 种 HNN 方块数据模型**、**AE2 终极生态全家桶**、全部 **6 类太空巨构 Create 6.0 电梯**、`63×64×55` **江南环水园林府邸 V7 蓝图** 与 **20 种 ME 无限元件**！如在单人或联机游玩过程中遇到 Bug、性能问题或配方建议，欢迎提交 Issue 反馈！

---

欢迎来到 **UNBOUND · 无垠星海**。

从主世界的第一把水车与炊烟起步，一路走过**机械动力与蒸汽铁路**、**AE2 数字物流与无线电网**、**神化锻造与 TaCZ 现代军工**，最终造出星舰冲破大气层，在近地与太阳轨道上全服共建**六座独一无二的多层硬科幻巨构建筑**、踏足**环绕恒星的宜居环世界**，把一颗恒星的能量与星海的奇珍带回第一盏灯下。

---

## 📑 目录

- [✨ 核心特色](#-核心特色)
- [🏗️ 自研太空巨构与实机展示](#️-自研太空巨构与实机展示)
  - [六大硬科幻垂直轨道巨构](#六大硬科幻垂直轨道巨构)
  - [环世界 · 量子磁悬浮电梯 · Voxy 顶级光影](#环世界--量子磁悬浮电梯--voxy-顶级光影)
  - [🐉 自研独立模组：Pocket Bosses（口袋首领）](#-自研独立模组pocket-bosses口袋首领)
- [🧭 双轨引导：无垠日志 × FTB 模组百科](#-双轨引导无垠日志--ftb-模组百科)
- [🧩 核心模组生态](#-核心模组生态)
  - [🚀 星际航天与自研模组](#-星际航天与自研模组)
  - [⚙️ 机械动力与工业科技](#️-机械动力与工业科技)
  - [⚔️ 装备锻造、现代枪械与 Boss 悬赏](#️-装备锻造现代枪械与-boss-悬赏)
  - [🌾 田园美食、生态与载具](#-田园美食生态与载具)
  - [🎨 顶级画质、超远视距与体验优化](#-顶级画质超远视距与体验优化)
- [📦 上手指南](#-上手指南)
  - [硬件与内存建议](#硬件与内存建议)
  - [安装步骤（`.mrpack`）](#安装步骤mrpack)
  - [内置四大顶级光影切换指南](#内置四大顶级光影切换指南)
- [🗂️ 仓库结构与自研源码](#️-仓库结构与自研源码)
- [🗺️ 后续路线图](#️-后续路线图)
- [🙏 特别鸣谢](#-特别鸣谢)

---

## ✨ 核心特色

1. **五大自研原创模组深度驱动** — 自主研发 `unbound_mega`、`unbound_equipment`、`unbound_integration`、`unbound_mega_api` 与全新独立社区级模组 **`pocketbosses`（口袋首领）**，将原版 **Unbound** 星际航天体验与全包工业、巨构、萌宠、装备与任务无缝融合。
2. **全新自研「Pocket Bosses · 口袋首领」萌宠与 3D 终极技体系** — 首次击败全包 24 种 Boss（支持拓展至 32 种 + 数据包自定义，按已安装 Mod 严格增量激活、零硬依赖）必掉专属宠物蛋，孵化 Q 版 3D 发光眼瞳小 Boss 随行助战：支持蹲下/跟随、冰系踏水成冰/火系攻击燃烧等特色被动、`V` 键释放 32 种独立 3D 几何发光大招、阵亡化为可丢弃昏迷物品，右键放地后用金苹果触发金色光柱浮空复活！
2. **六座独一无二的硬科幻多层巨构** — 告别千篇一律的方块盒子！每座巨构（近地双环星港、戴森聚能塔、虫洞裂隙锚塔、恒星奇点熔炉、地幔穿刺钻井、轨道采集港）均拥有专属垂直分区（指挥区、生活区、观景区、能源/钻探核心、开放式星舰停机坪），支持全服联机协同共建。
3. **宜居环世界维度 & 星舰自由起降** — 原创无刷怪干扰的超级宜居环世界维度，完整接入 Unbound 航天体系：驾驶星舰冲出天穹即可直入太阳系，在深空中回望环绕恒星的宏伟巨环，随时自由泊回。
4. **自研量子磁悬浮电梯** — 专为多层空间站与垂直基地打造：垂直对齐自动组网（±128 格），站立按空格/潜行丝滑升降，右键弹出极简数字楼层盘一键直达，附带平滑升降动画与专属光效 HUD。
5. **双体系任务与百科引导（「无垠日志」22 章节 227 节点 + 「FTB 模组百科」9 章节 76 词条）** — **FTB 任务书**提供完全零前置、零门槛的大模组分类玩法指南（随时可查神化/寂静/汤姆存储/机械动力生物科技/永恒之门/TaCZ/太空巨构怎么玩，不发奖励）；**无垠日志**则收编全包主线成长树、全部任务奖励与全服巨构进度追踪，内置 JEI 配方直达与拼音首字母搜索。
6. **极致画质管线（Voxy 超远视距 + 四大深空适配光影 + DLSS）** — 独家打通 **Iris 光影 + Voxy 超远 LOD 视距 + Unbound 深空宇宙天空 + NVIDIA DLSS / 帧生成** 协同渲染，在太空站也能开光影欣赏璀璨银河与戴森球，无残影无穿模。
7. **完整科技 × 战斗 × 生活闭环** — 机械动力 6.0 全家桶（含生物科技、蒸汽铁轨、工厂物流、附魔工业、Applied Create 应力并网）、AE2 + ExtendedAE + AdvancedAE + MEGA Cells + AE2 MEGA Things + AEInfinityBooster + Polymorphic Energistics + Powah + Flux Networks、神化 + 寂静装备 + 46 格超大饰品墙、TaCZ + 三大科幻/蒸汽/赛博枪包、永恒之门波次挑战、末世劫/莫兹/毁灭巨兽全套 Boss 与十余款美食乐事拓展。

---

## 🏗️ 自研太空巨构与实机展示

### 六大硬科幻垂直轨道巨构

每座巨构均有独立功能定位、专属建筑美学、开放式星舰停机坪与多层量子电梯联通：

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/readme/megastructure_starport.png" alt="近地双环星港" />
      <br /><b>🛰️ 近地双环星港（Orbital Hub）</b><br />
      <sub>轨道指挥中枢 · 开放式星舰停机坪 · 环形观景与生活区</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/readme/megastructure_dyson.png" alt="戴森高能聚束塔" />
      <br /><b>☀️ 戴森高能聚束塔（Dyson Ring Spire）</b><br />
      <sub>汇集合服戴森帆与节点 · 跨维度无线供应海量 FE 电力</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/readme/megastructure_forge.png" alt="恒星奇点熔炉" />
      <br /><b>🔥 恒星奇点熔炉（Stellar Forge Citadel）</b><br />
      <sub>虹吸恒星烈焰 · 锻造恒星合金、奇点结晶与无垠终极战甲</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/readme/megastructure_wormhole.png" alt="虚空裂隙锚塔" />
      <br /><b>🌀 虚空裂隙锚塔（Wormhole Rift-Tap）</b><br />
      <sub>空间环锁锚定虚空裂隙 · 掠夺末地与深空奇珍矿物</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/readme/megastructure_mantle.png" alt="地幔穿刺钻井" />
      <br /><b>🌋 地幔穿刺钻井（Mantle Drill Station）</b><br />
      <sub>垂直熔岩红钻塔 · 3D 旋转钻头直穿地幔抽取下界全矿</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/readme/megastructure_harvester.png" alt="行星轨道采集港" />
      <br /><b>⛏️ 行星轨道采集港（Orbital Harvester）</b><br />
      <sub>行星级矿石精炼与轨道空投发件枢纽</sub>
    </td>
  </tr>
</table>

### 环世界 · 量子磁悬浮电梯 · Voxy 顶级光影

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/readme/shader_photon.png" alt="轨道空间站 Photon 光影" />
      <br /><b>✨ 轨道空间 × Photon v1.4 光影实机</b><br />
      <sub>太空维度开启光影同时保留 Unbound 深空银河与行星立体视效</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/readme/shader_bliss.png" alt="轨道空间站 Bliss Voxy 光影" />
      <br /><b>🌌 轨道空间 × Bliss Voxy 光影实机</b><br />
      <sub>独家修复天穹残影与穿模，四大顶级光影即切即用</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/readme/quantum_elevator.png" alt="量子磁悬浮电梯" />
      <br /><b>🛗 自研量子磁悬浮电梯</b><br />
      <sub>极简数字楼层盘一键直达 · 平滑悬浮升降动画与自定义楼层简称</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/readme/journal_overview.png" alt="无垠日志星盘界面" />
      <br /><b>📖 无垠日志 v15（22 章节 · 227 节点）</b><br />
      <sub>星盘路线 + 全服巨构进度双标签 · 支持 JEI 联动与左上角实时追踪</sub>
    </td>
  </tr>
</table>

### 🐉 自研独立模组：Pocket Bosses（口袋首领）

支持按已安装模组动态激活（UNBOUND 精确激活 24 只 Boss，零第三方硬依赖，亦已独立成库），内置 32 款 Q 版 3D 模型与 32 种专属 3D 技能特效：

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/readme/pocket_bosses_lineup.png" alt="Q版首领萌宠阵容" />
      <br /><b>🐾 Q 版 3D 首领萌宠与夜间自发光眼瞳</b><br />
      <sub>首杀必掉宠物蛋孵化驯服 · 右键切换坐下/跟随 · 冰系踏水成冰、火系攻击点燃</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/readme/pocket_bosses_codex.png" alt="首领图鉴" />
      <br /><b>📘 首领图鉴（O 键 · 24 / 24 动态解锁）</b><br />
      <sub>支持未解锁剪影模式、按来源 Mod 筛选、3D 旋转预览、主宠切换与仅外观开关</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/readme/pocket_bosses_vfx_lotus.png" alt="3D 终极技能特效" />
      <br /><b>✨ 32 种专属 3D 终极技能特效（V 键施放）</b><br />
      <sub>独立 3D 发光几何体（龙息法阵、焰魔炽盾斩、虚空碑阵、虚空之花莲花等）不破坏地形</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/readme/pocket_bosses_revival.png" alt="昏迷放地与金光浮空复活" />
      <br /><b>🌟 昏迷放地 × 金苹果金光浮空复活</b><br />
      <sub>零血掉落可自由丢弃的昏迷物品 · 右键放平躺地 · 金苹果召唤金光柱缓缓浮空苏醒</sub>
    </td>
  </tr>
</table>

---

## 🧭 双轨引导：无垠日志 × FTB 模组百科

整合包提供清晰分工的双轨引导体验，新手老手各取所需：
- **📖 FTB 任务书（零前置模组百科 · 4 大分组 · 9 章节 · 76 篇玩法指南）**：打开背包点击左上角 FTB 书本图标即可随时查阅，**完全零前置解锁**，逐章介绍机械动力与生物科技、汤姆简易存储、AE2、神化、寂静装备、TaCZ 军工、永恒之门与自研太空巨构的上手与进阶玩法（**不发放奖励**，纯粹作为百科手册使用）；
- **🌌 无垠日志（22 大章节 · 227 任务节点 + 全部任务奖励）**：进服即赠 **「无垠日志」** 与 **「星辰日志」**，收编整合包完整主线成长路线与**全部里程碑奖励**，并内置全服「巨构」进度页实时查看六大巨构期数、缺料清单、进入方式与贡献榜；
- **🔍 全包中文体验**：内置 **JECharacters 拼音首字母搜索**、完整中文本地化及自研汉化补丁，按需点击任意节点即可一键跳转 JEI 配方或固定在屏幕左上角追踪。

---

## 🧩 核心模组生态

> 全包共精选 **248 个 Mod**（含 5 个自研模组），完整版本锁定清单见 [`modmind.modpack.lock.json`](modmind.modpack.lock.json)。

### 🚀 星际航天与自研模组
- **Unbound** — 观星测绘、火箭登月、星舰船坞、太阳系与跨星系深空航行
- **Dyson Cube Project（戴森方块计划）** — 发射太阳帆与戴森节点，捕获恒星能量
- **Pocket Bosses（口袋首领 · 自研独立模组）** — 首杀 Boss 必掉 Q 版 3D 萌宠蛋、按已装 Mod 严格增量激活（内置 32 只精选 Boss + 数据包拓展）、冰/火等全套元素被动、`V` 键 32 种专属 3D 终极技能特效、可丢弃昏迷物品右键放地与金苹果金光浮空复活、预留完整养成/装备/食物 API
- **Unbound Mega / API（自研）** — 六大垂直轨道巨构、宜居环世界维度、全息星图指挥沙盘、太空电梯、质量投射器、轨道空投物流、行星物流穿梭坪、量子磁悬浮电梯、轨道战术呼叫终端
- **Unbound Equipment（自研）** — 恒星扫描仪、装备改装台、护目镜/热盾/相移/矢量飞行模块与无垠终极战甲
- **Unbound Integration（自研）** — 无垠日志星盘任务引擎、46 格扩展饰品栏、光影/DLSS/Voxy/C2ME 深度兼容补丁与统一汉化

### ⚙️ 机械动力与工业科技
- **机械动力生态**：`Create 6.0`、`Create: Steam 'n' Rails`（蒸汽与铁轨）、`Create: Biotech`（生物科技）、`Create: Enchantment Industry`（附魔工业）、`Create: Dragons Plus`、`Create: Connected`、`Create Factory Logistics`、`Create: Integrated Farming`、`Create Encased`、`Create: Interiors`、`Create Crafts & Additions`、`Create: Cyber Goggles`、`Create Big Cannons`、`Apokinetics`（神化动力学）
- **数字物流与能源**：`Applied Energistics 2`、`ExtendedAE`、`AdvancedAE`（量子电脑、高级样板供应器与量子护甲）、`Applied Create`（AE2 × Create 6.0 应力存储、ME 变速箱与动力合成器样板供应器）、`MEGA Cells`（1M~256M 超大容量元件、散装元件与巨型合成 CPU）、`AE2 Things` + `AE2 MEGA Things`（1k~256M 无类型上限 DISK 驱动盘）、`AEInfinityBooster`（全图与跨维度无线增幅卡）、`Polymorphic Energistics`（ME 终端多态配方切换）、`AE2WTLib`（无线通用终端）、`Tom's Simple Storage`（汤姆的简易存储 · 休闲零门槛过渡仓储）、`Powah`、`Flux Networks`、`Functional Storage`、`Sophisticated Backpacks / Storage`、`Pipez`、`Cobblegen Galore`、`Hostile Neural Networks`、`SecurityCraft`

### ⚔️ 装备锻造、现代枪械与 Boss 悬赏
- **装备与养成**：`Apotheosis`（神化）、`Apothic Enchanting / Spawners / Flux`（通量神化）、`Silent Gear`（寂静装备）、`Simply Swords` + `Simply Cataclysm`、`Protection Pixel`（机素防护动力甲）、`Relics` + `Artifacts` + `RAR-Compat` + `More Curios Slots`（46 格超大饰品墙）、`Modular Golems`、`Better Combat`、`ParCool!`
- **现代军工与载具**：`TaCZ (Timeless & Classics Guns: Zero)` + **三大精选枪包**（`Applied Armorer` AE2 科幻军械 / `Cyber Armorer` 赛博朋克军械 / `Create Armorer` 蒸汽军械）+ `Curios for Ammo Box`、`LesRaisins Tactical`、`Bullet Armor Enchant`、`Superb Warfare`（卓越战备）
- **Boss 悬赏与波次试炼**：`L_Ender's Cataclysm`（末世劫）、`Mowzie's Mobs`（莫兹生物）、`Bosses of Mass Destruction`（毁灭巨兽）、`Block Factory's Bosses`、`Gateways to Eternity`（永恒之门 · ATM 同款波次传送门挑战）

### 🌾 田园美食、生态与载具
- **美食与农业**：`Cooking for Blockheads`（懒人厨房 · 多方块联动厨房与一键烹饪书）、`Farmer's Delight`（农夫乐事）、`Brewin' And Chewin'`、`Farmer's Respite`、`Barbeque's Delight`、`Cultural Delights`、`Hearth & Harvest`、`Crabber's Delight`、`Ocean's Delight`、`My Nether's Delight`、`End's Delight`、`Hybrid Delights`、`L_Ender's Delight`、`Naturalist Feast`、`Ribbits Delight`、`Spice of Life: Carrot Edition`、`Shipping Box`（售货箱商路）
- **生态与探索**：`Tectonic`、`Terralith`、`Incendium`（下界大修）、`Nullscape`（末地大修）、`Towns and Towers`、`When Dungeons Arise + Seven Seas`、`YUNG's Better Dungeons / Mineshafts / Strongholds`、`Lootr`（联机独立战利品）、`Naturalist`、`Hybrid Aquatic`、`Friends&Foes`、`Ribbits`、`Critters & Companions`
- **陆空载具与居家**：`Automobility`（自由拼装汽车）、`Immersive Aircraft` + `Man of Many Planes`、`Prefab`（一键盖房）、`Building Gadgets 2`、`FramedBlocks`、`Refurbished Furniture`、`Supplementaries`、`Exposure`（胶片相机）、`Hands-On` 沉浸交互全家桶、`Waystones`

### 🎨 顶级画质、超远视距与体验优化
- **渲染与优化**：`Sodium` + `Iris` + `Voxy`（Roxy 1.21.1 社区版超远视距）+ `Voxy World Gen V2`、`MetalUpscaler`（NVIDIA DLSS / AMD 自动回退 FSR）、`Lithium`、`C2ME`、`ModernFix`、`FerriteCore`、`EntityCulling`、`ImmediatelyFast`、`Noisium`
- **沉浸视听**：`Physics Mod Pro`（默认轻量配置：关闭方块碎屑与高负载海浪/体积烟/火焰 VFX，保留物品/披风/旗帜/藤蔓/雪地脚印物理，高配玩家可在物理选项按需开启）、`Sound Physics Remastered`、`AmbientSounds`、`Presence Footsteps`、`Subtle Effects`、`Particle Rain`、`Falling Leaves`、`Wakes`、`Visuality`、`3D Skin Layers`、`NotEnoughAnimations`、`Modern UI`

---

## 📦 上手指南

### 硬件与内存建议

| 档位 | 推荐内存分配 | 建议显卡 | 体验说明 |
|---|---|---|---|
| **入门流畅（默认配置）** | **8 GB**（`-Xmx8G`） | GTX 1660 / RTX 2060 / RX 6600 及以上 | 默认关闭光影、10 区块实渲染 + Voxy 轻量远景，进服即享流畅体验 |
| **高配极致画质** | **10 GB ~ 12 GB** | RTX 3070 / 4070 / 5070 Ti / RX 7800 XT 及以上 | 在设置中开启 **四大顶配 Voxy 光影 + DLSS/FSR + Pro 物理特效** |

> [!TIP]
> 必须使用 **Java 21**（64 位）运行。整合包已针对大内存与多线程区块加载做过深度调优，请勿分配低于 6 GB 内存。
> **AMD 显卡兼容说明**：已默认将机械动力 `Flywheel` 后端设为 `flywheel:instancing`（彻底避免 A 卡与 Roxy 远景渲染冲突），`MetalUpscaler` 在 A 卡上自动回退为 **AMD FSR**；若 Linux 玩家或老款 A 卡出现远景 LOD 闪烁，可在系统/启动器环境变量添加 `AMD_DEBUG=nohyperz`。

### 安装步骤（`.mrpack`）

1. 前往本仓库的 **Releases** 页面下载最新 **`0.4.4`** 的 `unbound.mrpack` 整合包文件；
2. 打开支持 Modrinth `.mrpack` 格式的启动器（推荐 **PCL2**、**HMCL**、**Modrinth App** 或 **Prism Launcher**）；
3. 直接将 `unbound.mrpack` 拖入启动器窗口，等待自动安装依赖并补全资源；
4. 在启动器设置中将游戏内存调整为 **8 GB ~ 12 GB**，选择 **Java 21**，点击启动即可！

### 内置四大顶级光影切换指南

整合包已预装并独家适配了 **4 款支持 Voxy 超远视距与太空维度深空渲染的顶级光影**（为照顾中端机默认关闭光影，高配玩家可在视频设置中一键开启；已解除 `K` 键冲突避免误触星舰上下船）：

1. **`ComplementaryUnbound_r5.10.1 + EuphoriaPatches_1.11.7`**（已预置平衡画质档 · 综合画质与兼容性之王，高配可在光影选项调至 High/Ultra）
2. **`photon_v1.4.zip`**（电影级真实体积云与通透大气散射）
3. **`Bliss-Shader-Unstable-Voxy.zip`**（极致写实光影与 Voxy 远景融合）
4. **`Solas Shader V3.9.zip`**（绚丽星河夜空与梦幻极光，极度契合星际主题）

在游戏内按 `ESC → 视频设置 → 光影包` 即可一键切换。

---

## 🗂️ 仓库结构与自研源码

本仓库采用 **轻量声明式管理**（不提交数百 MB 的第三方 Mod JAR 与本地测试运行缓存，所有第三方 Mod 均由锁文件精确锁定）：

```text
unbound/
├── README.md                      # 项目主文档
├── CHANGELOG.md                   # 版本更新日志
├── modmind.project.json           # 项目元信息
├── modmind.pack.json              # 整合包清单与自研模块注册
├── modmind.modpack.lock.json      # 295 个 Mod 的精确哈希锁文件
├── modules/                       # 5 个自研 NeoForge 1.21.1 模组完整源码
│   ├── pocketbosses/              #   Pocket Bosses（口袋首领）独立社区级萌宠与 3D 技能模组
│   ├── unbound_mega_api/          #   巨构公共 API 与跨模块协议
│   ├── unbound_mega/              #   六大垂直巨构、环世界、量子电梯、轨道物流与天空渲染
│   ├── unbound_equipment/         #   宇航服模块改装台与终极战甲体系
│   └── unbound_integration/       #   无垠日志引擎(v15)、46格饰品、Voxy/DLSS/C2ME 兼容补丁与汉化
├── overrides/                     # 整合包覆写文件
│   ├── config/                    #   全包调优配置（Physics / Voxy / Iris / 无垠日志等）
│   ├── kubejs/                    #   联动魔改脚本
│   ├── shaderpacks/               #   4 款深空 + Voxy 独家适配光影包
│   ├── resourcepacks/             #   精选材质与自制轨道资源包
│   └── tacz/                      #   三大精选 TaCZ 军械枪包
└── docs/readme/                   # README 封面与实机展示截图
```

---

## 🗺️ 后续路线图

- [ ] 持续收集 `0.1-beta` 联机实测反馈，修复边缘兼容与数值平衡问题
- [ ] 扩充环世界专属建筑群、环线交通设施与自定义事件
- [ ] 为无垠日志补充更多跨模组终局联动挑战与联机合作里程碑
- [ ] 推出开箱即用的专用服务端一键开服包（Server Pack）

---

## 🙏 特别鸣谢

- 感谢 **Unbound**、**Create**、**Applied Energistics 2**、**Apotheosis**、**TaCZ**、**Voxy / Roxy**、**Iris**、**Sodium** 以及全包 240+ 个优秀开源/社区模组与光影的作者们！
- README 排版风格致敬 [Create-Delight-Remake](https://github.com/Jasons-impart/Create-Delight-Remake)。
