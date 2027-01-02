# 更新日志（Changelog）

本文件记录 **UNBOUND · 无垠星海** 整合包各版本的主要变更。

---

## [0.5.14] - 2027-01-02

### 🪵 汤姆的简易存储（Tom's Simple Storage）全系配方纯木简化
- **零门槛前期仓储体验**（[unbound_industry.js](overrides/kubejs/server_scripts/unbound_industry.js)）：
  - 将汤姆的简易存储全部 14 条原本需要末影珍珠、钻石、红石比较器（下界石英）、荧石粉、下界合金、铁漏斗或命名牌的配方，统一简化为 **100% 纯木制材料**（木板、原木、木箱、木棍、木活板门、木按钮、木质压力板、工作台、木碗、木告示牌），并保留原配方 ID 以维持进度与 JEI 引用：
    - **核心块**：`存储连接器`（原木+木板+木箱+工作台）、`存储终端`（木板+木按钮+木箱+木活板门）、`合成终端`（存储终端+工作台）、`存储线缆连接器`（线缆+木箱+木棍+木板+原木）、`存储接口`（木板+木活板门+木箱+木按钮）；
    - **无线终端**：`无线终端`（存储终端+木棍+木按钮+木板）、`高级无线终端`（移除下界合金锻造模板，改为无线终端+原木+木箱+木棍）；
    - **物流与筛选**：`基础存储漏斗`（木板+线缆+木碗）、`存储状态发信器`（木按钮+木板+线缆+木质压力板）、`物品资料柜`（原木+木板+3× 木箱）、`物品筛选器`（木棍+木活板门+木板）、`多态物品筛选器`（筛选器+木按钮+木箱）、`标签物品筛选器`（筛选器+木告示牌）、`喷漆套件`（桥连器+木棍+木碗+木板）。
- **8GB 实机验证**：
  - ModMind 构建通过（**319 Mods**），KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`，精准替换 14 条配方（`Added 885 recipes (+14), removed 55 recipes (+14), with 0 failed recipes`），`[UnboundUnify]` 与 HNN `70 data_models` 全部正常。

---

## [0.5.13] - 2027-01-02

### ☀️ 修复戴森立方计划（Dyson Cube Project）天空渲染 Iris 光影兼容与天体倾角对准
- **新增 Iris / Sodium / 原版全兼容戴森天空渲染器**（[DysonSkyRenderMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/DysonSkyRenderMixin.java) + [DysonSkyRenderHelper.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/client/DysonSkyRenderHelper.java)）：
  - 根治原版 `SkyRender` 的三处渲染兼容缺陷：
    1. 替换掉会被 Iris 光影管线覆写/忽略的自定义核心着色器 `HOLO_HEX`，并修正原版写入 `holoHex()` 却错误刷出 `dysonSun()` 缓冲区的上游 Bug；
    2. 切换至无雾裁切、真 Alpha 混合且保留地形深度遮挡的 `RenderType.debugStructureQuads()`（于 `Stage.AFTER_WEATHER` 绘制，Iris 下路由至 `gbuffers_basic`），避免 `gbuffers_beaconbeam` 在天空远距触发 `DoFog` 丢弃，同时真正能遮蔽纯白/HDR 太阳；
    3. 动态反射读取当前活跃 Iris 光影的 `sunPathRotation`（如 ComplementaryUnbound 的 `-40°`、原版 `0°`），使戴森立方六边形蜂巢护盾与光影太阳中心像素级精准重合，并支持光影体积云与地形自然遮挡。
  - **严格保留原版星际数值与线性进度**：`MAX_SOLAR_PANELS = 50,000,000` 及线性视觉进度曲线不做任何人为压低，施工中在前沿显示金色等离子施工线，达成 100% 时以完整青蓝六边形戴森护盾包裹太阳。
- **8GB 实机双环境截图验证**：
  - ModMind 构建通过（**319 Mods**），KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、`Added 871 recipes ... with 0 failed recipes`、`[UnboundUnify]` 与 HNN `70 data_models` 全部正常。
  - 8GB 实机分别在 **原版/Sodium（`sunPathRotation=0.0°`）** 与 **Iris + ComplementaryUnbound 光影（`sunPathRotation=-40.0°`）** 下测试 `50%` 与 `100%` 进度并仰望太阳截图确认：六边形蜂巢护盾、金色施工前沿、光影太阳对准与云层遮挡均完美呈现。

---

## [0.5.12] - 2027-01-02

### 🔗 赛博义体（Cybernetics）× 无垠（Unbound）钛系材料四层全量统一互通
- **四层去重与全量互通**（[ItemUnification.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/unify/ItemUnification.java)、[unify_items.js](overrides/kubejs/server_scripts/unify_items.js)、[unify_jei_hide.js](overrides/kubejs/client_scripts/unify_jei_hide.js)）：
  - **4 组等价钛系材料全四层统一**（沿用核心模组 `unbound` 作为唯一标准产物，所有输入重写为 `#c:...` 共享标签、输出与掉落全部重定向至标准项、JEI 隐藏重复旧项）：
    - **钛锭（`#c:ingots/titanium`）**：`unbound:titanium_ingot` ← 统一 `createcybernetics:titaniumingot`
    - **钛块（`#c:storage_blocks/titanium`）**：`unbound:titanium_block` ← 统一 `createcybernetics:titanium_block`
    - **粗钛矿 / 粗钛铁矿（`#c:raw_materials/titanium`）**：`unbound:raw_ilmenite` ← 统一 `createcybernetics:rawtitanium`
    - **粗钛块 / 粗钛铁矿块（`#c:storage_blocks/raw_titanium`）**：`unbound:raw_ilmenite_block` ← 统一 `createcybernetics:raw_titanium_block`
  - **矿石本体与专属形态标签互通（`tagOnly`）**：
    - 主世界赛博钛矿（`createcybernetics:titaniumore_block`、`deepslate_titaniumore_block`）与月球钛铁矿（`unbound:ilmenite_ore`）保留各自世界生成与精准采集形态，同步加入物品与方块级 `#c:ores/titanium` / `#forge:ores/titanium` 标签；不精准开采统一掉落可堆叠的 `unbound:raw_ilmenite`，可直接送入无垠电解槽、破碎机、矿石分离机或机械动力粉碎轮/石磨/高炉，亦可 100% 互通用于赛博义体冲压钛板（`createcybernetics:titaniumsheet`）、拆解/合成钛粒（`createcybernetics:titaniumnugget`，补齐 `#c:nuggets/titanium`）、工程台、手术舱与装饰方块切割。
  - **兼容修复**：在 `ItemUnification.java` 输入预重写器中新增旧版单物品 `neoforge:compound`（`{"type":"neoforge:compound","ingredients":[{"item":...}]}`）自动解包逻辑，避免 NeoForge 1.21.1 将赛博义体粉碎轮配方误判为流体输入导致解析报错。
- **敌对神经网络 & 指引手册同步**：
  - 更新 [titanium_ore.json](overrides/kubejs/data/hostilenetworks/data_models/blocks/titanium_ore.json)，使主世界医用钛矿 HNN 战利品制造机直接产出标准项 **`12× unbound:raw_ilmenite`**，与月球钛铁矿模型产出无缝堆叠。
  - 同步更新 [journal.json](modules/unbound_integration/src/main/resources/unbound_integration/journal.json)、[guide.json](overrides/config/unbound_integration/guide.json) 与 [U37-guide.json](modules/unbound_integration/docs/U37-guide.json) 赛博义体节点中的钛锭目标、奖励与 JEI 链接为 `unbound:titanium_ingot`（三份文件保持 SHA256 逐字节一致）。
- **8GB 实机验证**：
  - ModMind 构建通过（**319 Mods**），`[UnboundUnify]` 统一 **`2,493` 条配方输入 / `472` 条配方输出（覆盖 `1,862` 条配方）**，纯标签绑定 **`223` 组 / `2,688` 条**；全部钛系与粉碎轮配方 **`0` 解析报错**；KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、`Added 871 recipes ... with 0 failed recipes`；HNN 正常注册 **`70 data_models`**。
  - 实机 `/loot give` 验证开采 `createcybernetics:titaniumore_block`、`deepslate_titaniumore_block`、`titanium_block`、`raw_titanium_block` 均自动掉落并堆叠为标准项 `unbound:raw_ilmenite` / `unbound:titanium_block` / `unbound:raw_ilmenite_block`，全部 8 项标签断言均通过。

---

## [0.5.11] - 2027-01-02

### 🦾 赛博义体资源量产补全：医用钛矿接入 HNN 方块模型 + 曼陀罗种子荚上架商行①号种子页
- **新增「医用钛矿」敌对神经网络（HNN）方块数据模型**（[titanium_ore.json](overrides/kubejs/data/hostilenetworks/data_models/blocks/titanium_ore.json) + [zh_cn.json](overrides/kubejs/assets/hostilenetworks/lang/zh_cn.json)）：
  - 主方块：`createcybernetics:titaniumore_block`（兼容变体 `createcybernetics:deepslate_titaniumore_block`），模拟耗电 `256 FE/t`，战利品制造机每次预测产出 **`12× 粗钛矿（createcybernetics:rawtitanium）`**，开采医用钛矿即可训练并无限量产。
- **商行①号「种子、树苗与厨具」分页上架曼陀罗种子荚**（[unbound_shop_seed.js](overrides/kubejs/server_scripts/unbound_shop_seed.js)）：
  - 新增 **`4× 曼陀罗种子荚（createcybernetics:datura_seed_pod） / 40 币`**，无需再满世界翻古迹废墟碰运气；同步将商行版本号递增至 `v10_cybernetics_datura_seed_20270102`（商行总商品数 **1,332 → 1,333**），进旧档自动无损刷新商店货架并保留玩家余额。
- **8GB 实机验证**：
  - ModMind 构建通过（**319 Mods**），HNN 正常注册 **`70 data_models`**（+1，实机 `/give` 医用钛矿数据模型解析为合法 `[Titanium Ore Data Model]`）；`[UnboundMarket]` 正常生成 `v10_cybernetics_datura_seed_20270102 (6 categories, 1333 items)`；KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、`Added 871 recipes ... with 0 failed recipes`、`[UnboundUnify]` 与 `[UnboundJEI]` 全部正常。

---

## [0.5.10] - 2027-01-02

### 👻 新增「Tweakerge（Tweakeroo 1.21.1 NeoForge 移植版）」支持灵魂出窍与百项客户端便利微调
- **新增模组**（**317 → 319 Mods**）：
  - 安装 **`Tweakerge 0.4.3+mc1.21.1`**（`tweakerge-0.4.3+mc1.21.1.jar`，Tweakeroo 移植版）及前置库 **`MaFgLib 0.4.3+mc1.21.1`**（`mafglib-0.4.3+mc1.21.1.jar`，MaLiLib 移植版），两者均原厂内置 **100% 简体中文**（`992/992` + `347/347` 词条）。
  - **核心功能**：游戏中按 **`X + C`** 打开设置菜单，在「Tweaks（微调开关）」中搜索 **`freeCamera`（灵魂出窍 / 自由视角）** 绑定快捷键即可随时灵魂出窍穿墙勘探建筑与红石线路；同时附带灵活放置、快速放置、连点、夜视（Gamma Override）、自动换工具等 100+ 项经典客户端微调功能。
- **同类物品去重审计**：
  - 两者均为纯客户端 QoL 模组（`0` 新增物品、`0` 新增方块、`0` 新增配方），**零重复原料冲突**。
- **8GB 实机验证**：
  - ModMind 构建通过（**319 Mods**），`modmind.modpack.lock.json` 校验通过（`312/312` 零冲突）。
  - 8GB 实机测试会话加载零崩溃：KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、`Added 871 recipes ... with 0 failed recipes`、`[UnboundUnify]` 正常；实机按 **`X + C`** 成功唤出 `Tweakeroo Configs - 0.4.3+mc1.21.1` 设置界面并截图验证渲染正常。

---

## [0.5.9] - 2027-01-02

### 🛠️ 修复「模块化傀儡升级界面」客户端闪退 & 「赛博义体臂炮空轮盘」误弹窗
- **根治 Modular Golems 3.2.2 傀儡升级台客户端崩溃**（[ModularGolemsUpgradeScreenCrashMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/ModularGolemsUpgradeScreenCrashMixin.java)）：
  - 原版 `GolemUpgradeScreen#renderUpgradeInfo`（第 168 行）在渲染傀儡升级预览信息时仅判断了 `golem` 槽位非空，缺少 `instanceof GolemHolder` 类型检查，导致当普通物品因背包整理/快捷键/分页切换短暂进入该槽位时直接抛出 `ClassCastException: Item cannot be cast to GolemHolder` 闪退。
  - 在 `renderUpgradeInfo` 头部注入防护检查（缓存反射，零帧率开销）：凡槽位为空或物品非 `GolemHolder` 一律安全跳过渲染，彻底杜绝闪退。
- **修复 Cybernetics 0.5.4 未装臂炮时按 `V` 键误弹蓝色空轮盘**（[CyberneticsArmCannonWheelGuardMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/CyberneticsArmCannonWheelGuardMixin.java)）：
  - 原版 `KeybindClientHandler` 未校验玩家是否安装了「臂炮（Arm Cannon）」义体便直接调用 `ArmCannonWheelScreen.open(4)` 与 `setScreen(...)`，导致按 `V` 键（与其他模组热键共享时）频繁弹出无用空圆盘。
  - 在 `ArmCannonWheelScreen#open` 与 `#init` 头部补齐 `findInstalledArmCannonStack` 安装校验：未装臂炮时按 `V` 完全静默无弹窗；实际安装臂炮后恢复完整弹药轮盘功能。
- **8GB 实机验证**：
  - ModMind 构建通过（**317 Mods**），两个新客户端 Mixin 零告警、零报错加载；KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、`Added 871 recipes ... with 0 failed recipes`、FTB `12 chapters, 107 quests`、`[UnboundUnify]` 与 `[UnboundJEI]` 全部正常。
  - 实机在未装臂炮状态下按 `V` 键并截图验证，画面彻底无空蓝圆盘弹出。

---

## [0.5.8] - 2027-01-02

### 🧹 移除寂静装备三件套（保证既有存档安全兼容） + FTB 百科新增「武器、装备与赛博义体」深度指南章节
- **安全移除寂静装备生态**（**320 → 317 Mods**）：
  - 移除 `silent-gear-1.21.1-neoforge-4.2.6.jar`、`silent-lib-1.21.1-neoforge-10.6.0.jar` 与 `silentgearcatalog-1.2.4.jar`（经全包 320 个 JAR 依赖核查，无其他任何模组依赖 `silentgear` 或 `silentlib`，且该模组不新增维度/生物群系，既有生存存档可直接安全加载）。
  - 彻底清理全包残余引用：删除 2 个已无对应方块的 HNN 矿石数据模型（`crimson_iron_ore.json`、`azure_silver_ore.json`）及对应词条；清理 [ItemUnification.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/unify/ItemUnification.java)、[unify_items.js](overrides/kubejs/server_scripts/unify_items.js)、[unify_jei_hide.js](overrides/kubejs/client_scripts/unify_jei_hide.js)、[unbound_create_crushing_compat.js](overrides/kubejs/server_scripts/unbound_create_crushing_compat.js)、[unbound_industry.js](overrides/kubejs/server_scripts/unbound_industry.js)、[unbound_shop_seed.js](overrides/kubejs/server_scripts/unbound_shop_seed.js) 与 `unbound_zh_patch` 中 237 条闲置汉化键。
  - 同步更新无垠日志（[journal.json](modules/unbound_integration/src/main/resources/unbound_integration/journal.json) / [guide.json](overrides/config/unbound_integration/guide.json) / [U37-guide.json](modules/unbound_integration/docs/U37-guide.json)）：将原 2 个寂静装备侧支节点平滑替换为 **赛博义体（工程台/医用钛锭 → 自动手术机/手术舱）**。
- **FTB 模组百科新增深度章节「武器、装备与赛博义体」**（**11 章 97 节点 → 12 章 107 节点**）：
  - 新增 [12_weapons_armor_cyber.snbt](overrides/config/ftbquests/quests/chapters/12_weapons_armor_cyber.snbt)（并同步更新 [06_apotheosis_gear.snbt](overrides/config/ftbquests/quests/chapters/06_apotheosis_gear.snbt) 与双语 `zh_cn.snbt` / `en_us.snbt`），10 大节点手把手详解全包主力武装合成与玩法：
    1. **武器与装备养成总路线图**（前期 → 中期 → 后期 → 毕业搭配）；
    2. **Simply Swords（百兵谱）**：常规武器合成、符文石板 + 锻造台合符文武器、唯一传说神兵获取；
    3. **Simply Cataclysm & 末世劫神兵**：黑钢/远古金属/凋灵合金直合与炎魔/咒翼升级模板锻造；
    4. **神化附魔实操**：四维属性配比、免费一键刷新按钮与亚历山大图书馆；
    5. **神化重铸、打孔与宝石镶嵌**：世界阶层（`Ctrl+T`）→ 拆解台 → 重铸台 → 宝石切割台与打孔/抽离印记；
    6. **赛博义体（上）**：医用钛矿、工程台拆装与义体诊所（刷信任度防被黑义体）；
    7. **赛博义体（下）**：下界合金量子处理器 → 自动手术机 + 手术舱、斯安威斯坦/螳螂刀/快速破解/FBC 流派与人性值防赛博精神病；
    8. **TaCZ 枪械神化（AMR）与全类型创造弹药盒**：枪械重铸神话词条、马格南宝石、8 种枪械附魔与无限弹药盒合成；
    9. **机素防护动力甲与高护甲彩色护甲条体系**：装甲装载平台插装防弹衬板、末世劫/星海毕业甲与 7 阶分层护甲条；
    10. **46 格超大饰品墙（Relics & Artifacts）与模块化傀儡护卫**。
- **8GB 实机既有存档兼容验证**：
  - ModMind 构建通过（**317 Mods**），`modmind.modpack.lock.json` 校验通过（`310/310` 零冲突）。
  - 8GB 实机加载既有测试世界 `ModMindTestWorld` 零报错进入游戏：FTB Quests 正常载入 **`12 chapters, 107 quests`**、HNN 正常载入 `69 data_models`、无垠日志正常载入 `227 节点`、KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、`Added 871 recipes ... with 0 failed recipes`、`[UnboundUnify]`（`2395` 输入 / `409` 输出）与 `[UnboundJEI]` 全部正常。

---

## [0.5.7] - 2027-01-02

### 🦾 新增「Cybernetics（赛博义体）」100+ 机械义体改造系统 + 100% 简体中文补译
- **新增模组**（**319 → 320 Mods**）：
  - 安装 **`Cybernetics 0.5.4-HOTFIX`**（`createcybernetics-0.5.4-neoforge-1.21.1-HOTFIX.jar`，零新增前置），原生兼容本包 **Create 6.0 / Create: Enchantment Industry / Corpse / JEI / Better Combat**。
  - **核心玩法**：新增 **100+ 种全身器官与肢体义体**（斯安威斯坦子弹时间、螳螂刀、网络接入仓 & 快速破解、气动小腿、光学义眼、各类生物/机械内脏与表皮强化）、**全身义体转化（FBC）模型覆盖**、**工程台（Engineering Table）**、野外**义体诊所与义体医生（Ripper）**、后期**自动机械手术舱（Robosurgeon + Surgery Chamber）**、**人性值（Humanity）与赛博精神病系统**、**网络空间（Cyberspace）** 与赛博敌人/重锤 Boss（Smasher），全部 **13 种义体专属附魔**已原生纳入附魔台池。
- **全量简体中文补译**（[zh_cn.json](modules/unbound_integration/src/main/resources/assets/createcybernetics/lang/zh_cn.json)）：
  - 针对原 Mod 0.5.4 版本缺失的 **653 条**新版本文本（含新增物品、工具提示、微程序/宏程序、GUI、HUD、13 种附魔、属性、进度及 6 篇游戏内数据芯片教程文档）完成全量简体中文翻译与占位符一致性校验，覆盖率达 **1,769 / 1,769（100%）**。
- **全包重复物品审计**：
  - 全量扫描 319 个已有模组与自研模块，确认全包无其他钛矿/钛锭/钛板冲突，且义体铜线（`component_wiring`）与骨锯（`bone_saw`）均具独立配方与机制，**无重复原料需额外四层合并**；现有四层统一规则同时自动兼容改写其 3 处通用配方输入。
- **8GB 实机验证**：
  - ModMind 构建通过（**320 Mods**），`modmind.modpack.lock.json` 校验通过（`313/313` 零冲突）。
  - 8GB 实机测试会话加载零报错：KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、`Added 887 recipes ... with 0 failed recipes`、`[UnboundUnify]`（`2416` 输入 / `409` 输出）与 `[UnboundJEI]`（`184` ME 装罐机配方）正常。
  - 实机获取并放置 `engineering_table`、`surgery_chamber`、`robosurgeon`、`titaniumingot`、`netherite_qpu`，验证玩家人性值属性 `createcybernetics:humanity = 100.0` 生效正常。

---

## [0.5.6] - 2027-01-01

### 🔫 新增「神化：现代诸神黄昏（Apotheosis Modern Ragnarok: Zero）」打通 TaCZ 枪械神化养成
- **新增模组**（**318 → 319 Mods**）：
  - 安装 **`Apotheosis Modern Ragnarok: Zero 8.2.1`**（`apotheosis_modern_ragnarok-neoforge-1.21.1-tacz1.2.0_hotfix-8.2.1.jar`，内置 JarJar `GunsmithLib 7.5.1`），专为本包 `TaCZ 1.2.0-hotfix2` + `Apotheosis 8.9.0` 打造，**自带 100% 原生简体中文汉化**（AMR 165/165 词条 + GunsmithLib 53/53 词条）。
  - **神化重铸、稀有度与枪械专属词条**：TaCZ 枪械可直接放入重铸台获取常见至神话品级与宝石镶嵌槽，并按枪械类型（全枪械 / 栓动 / 非栓动 / 连发 / 霰弹）抽取专属词条（如**大容量弹匣、轻量化、肾上腺素、后台自动换弹、节俭不耗弹、冰/火元素子弹、破甲/流血/重伤、爆头爆炸、魔法子弹**等）。
  - **神化宝石与新宝石**：新增 **马格南宝石（Gem of the Magnum）**，并扩展 17 项核心宝石对枪械类别的额外加成（`extra_gem_bonuses`）。
  - **枪械专属魔咒与原版/神化附魔兼容**：新增 8 种可直接通过神化附魔台获取的枪械魔咒（**称手、稳重、投影魔术、求生本能、激流勇进、应急护具、临死一搏、完美招架**），并开放枪械打上 **抢夺（Looting）、时之知识（Knowledge of the Ages）、清道夫（Scavenger）、捕捉（Capturing）**。
- **全包重复物品审计**：
  - 逐项核查 AMR 与内置 GunsmithLib 新增内容（仅含独特道具 `izanagi_object`、马格南宝石与两种装饰性粒子方块 `gun_steel_block` / `giga_ammo_block`），**无任何重复原料/作物/金属冲突**，无需额外四层去重改动。
- **8GB 实机验证**：
  - ModMind 构建通过（**319 Mods**），`modmind.modpack.lock.json` 校验通过（`312/312` 零冲突）。
  - 8GB 实机测试会话加载零报错：Apotheosis 成功注册 `129 affixes / 17 extra_gem_bonuses / 34 gems`，KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、`Added 887 recipes ... with 0 failed recipes`，`[UnboundUnify]`（`2413` 输入 / `409` 输出）与 `[UnboundJEI]`（`184` ME 装罐机配方）正常。
  - 实机对 TaCZ `AKM` 执行 `/apoth reforge apotheosis:mythic` 与附魔实测，确认成功写入 `apotheosis:mythic` 神话品级、`3` 个宝石槽与 `7` 条枪械词条（`sundering / studious / adrenalinic / large_capacity / cold_damage / background_reload / lightweight`），且 `ergonomic III / stability III / projection_magic III / looting III` 全部正常生效。

---

## [0.5.5] - 2027-01-01

### 🔫 新增 TaCZ「全类型创造弹药盒」后期合成配方
- **新增工作台 3×3 合成配方**（[unbound_industry.js](overrides/kubejs/server_scripts/unbound_industry.js)）：
  - 配方 ID：`unbound:industry/tacz_all_type_creative_ammo_box`
  - 材料：四角 **`4× 下界合金锭（#c:ingots/netherite）`** + 上下 **`2× 下界之星（minecraft:nether_star）`** + 左右 **`2× 钻石块（minecraft:diamond_block）`** + 中心 **`1× 任意弹药盒（tacz:ammo_box）`**
  - 产物：**`1× 全类型创造弹药盒`**（`tacz:ammo_box` + `minecraft:custom_data: "{AllTypeCreative:1b}"`），可直接无限供应所有枪械弹药并装配至饰品弹药盒槽位。
- **8GB 实机验证**：
  - ModMind 构建通过（**318 Mods**），KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、`Added 887 recipes ... with 0 failed recipes`，实机 `/recipe give @s unbound:industry/tacz_all_type_creative_ammo_box` 正常解锁。

---

## [0.5.4] - 2027-01-01

### 🧊 根治「GeckoLib × Physics Mod」发光生物死亡触发渲染线程永久自死锁
- **现场与根因定位**（`jstack` 实机堆栈确诊）：
  - 当附近存在带有 `AutoGlowingGeoLayer` 自发光贴图的 GeckoLib 生物（典型如 Hybrid Aquatic 发光深海鱼类/乌贼、各类 Boss）首次在玩家未曾渲染其发光贴图前死亡时，客户端在 `Render thread` 的 `ReentrantBlockableEventLoop.doRunTask`（`ClientboundEntityEventPacket.handle`）内触发 `PhysicsMod.blockifyEntity` 渲染死亡碎块。
  - 此时 `reentrantCount > 0` 使 `Minecraft.scheduleExecutables()` 返回 `true`，而 GeckoLib 4.9.6 的 `AutoGlowingTexture.loadTexture(AutoGlowingTexture.java:92)` 执行了 `minecraft.submit(...).get()`——将贴图查询排入 `Render thread` 自身队列末尾后又把 `Render thread` 永久阻塞在 `.get()` 上，导致客户端画面彻底定格死锁。
- **精准修复**（[GeckoLibAutoGlowingDeadlockMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/GeckoLibAutoGlowingDeadlockMixin.java)）：
  - 重定向 `AutoGlowingTexture.loadTexture` 中的 `Minecraft.submit(Supplier)`：当检测到已在渲染主线程（`minecraft.isSameThread()`）时直接内联执行 `supplier.get()` 并返回已完成 `CompletableFuture`，非主线程调用保持原样，彻底消除自死锁。
- **8GB 实机复现验证**：
  - ModMind 构建通过（**318 Mods**），KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、0 失败配方。
  - 在玩家视野外（未缓存发光贴图前）批量生成并立即击杀 `hybrid_aquatic:anglerfish / flashlight_fish / firefly_squid / barreleye` 实测触发该路径，客户端零卡死、帧率与指令响应完全正常。

---

## [0.5.3] - 2027-01-01

### 🛡️ 修复高护甲值（>20）HUD 护甲条显示异常（升级为彩色多层护甲条 + 总护甲数值）
- **根因定位**：`Detail Armor Bar Reconstructed` 在总护甲超过 20 时采用简单翻页渲染（`(totalArmor - 1) / 20`），会清空护甲条重画余数导致高护甲看起来像“半空护甲”，并在最左侧偏移位置额外堆叠无数字的浮动灰色图标。
- **客户端 HUD 补丁**（[DetailArmorBarHighArmorMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/DetailArmorBarHighArmorMixin.java)）：
  - **护甲 ≤ 20**：完全保留原模组的盔甲材质图标、纹饰、附魔光效与耐久预警；
  - **护甲 > 20**：自动切换为与下方 **Colorful Hearts** 风格统一的 **7 阶彩色多层叠加护甲条**（每 20 点升一阶：银白 → 金 → 钻石青 → 翡翠绿 → 紫水晶 → 绯红 → 烈阳橙），底层常驻满格上一阶颜色、顶层从左往右平滑覆盖（奇数点精准半格裁剪露出底阶颜色），并在左侧紧贴绘制对应颜色的**精确总护甲数值**（如 `30`、`53`、`128`）。
- **8GB 实机验证**：
  - ModMind 构建通过（**318 Mods**），KubeJS `7/6/16` 脚本 `0 errors and 0 warnings`、0 失败配方。
  - 生存模式实机截图验证护甲 `30`（`30` + 5 金 5 银）与 `53`（`53` + 6 青 + 左青右金精准半格 + 3 金）均完美对齐 Colorful Hearts，彻底消除空黑槽与左侧浮动溢出图标。

---

## [0.5.2] - 2027-01-01

### 🍶 修复「赣味乐事」米酒等 6 项遗留失效配方并打通双米酒标签互通
- **根因定位**：`gan_delight_reborn` 2.3.04 将米酒（`gan_delight_reborn:sweet_wine`）与米粉、米面团、豆浆、碱水粑、油条等配方遗留在了 1.20.1 旧路径 `data/gan_delight_reborn/recipes/`（复数）下（且部分文件含 `farmersdelight:rice米` 拼写错误或 `minecraft:air` 占位符），导致 1.21.1 仅加载单数 `recipe/` 时全部失效、无法合成。
- **恢复 6 条核心配方**（[unbound_villager_trade_recipes.js](overrides/kubejs/server_scripts/unbound_villager_trade_recipes.js)）：
  - **米酒（`4× gan_delight_reborn:sweet_wine`）**：工作台四周 `8× #c:crops/rice` + 中心 `1× minecraft:water_bucket`（还原原作者配方）。
  - **米粉（`4× gan_delight_reborn:rice_noodles`）**：`2× #c:crops/rice + 1× minecraft:water_bucket`。
  - **米面团（`3× gan_delight_reborn:rice_dough`）**：`3× #c:crops/rice + 1× minecraft:water_bucket`。
  - **豆浆（`2× gan_delight_reborn:soya_milk`）**：`2× #c:crops/soybean + 1× minecraft:bowl + 1× minecraft:water_bucket`。
  - **碱水粑（`2× gan_delight_reborn:alkali_rice_cake`）**：`gan_delight_reborn:edible_alkali + #c:crops/rice + minecraft:water_bucket`。
  - **油条（`2× gan_delight_reborn:you_tiao`）**：`#c:doughs/wheat + gan_delight_reborn:edible_alkali + #c:foods/cooking_oil + #c:salts`。
- **双米酒 `tagOnly` 互通**：
  - 在 [ItemUnification.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/unify/ItemUnification.java)、[unify_items.js](overrides/kubejs/server_scripts/unify_items.js) 与 [unbound_wok_bridge.js](overrides/kubejs/server_scripts/unbound_wok_bridge.js) 中为 **`brewinandchewin:rice_wine`** 与 **`gan_delight_reborn:sweet_wine`** 绑定共享标签 `#c:drinks/rice_wine` / `#c:foods/rice_wine`——既保留两种饮品（保护 Spice of Life 吃新食物加血量上限），又让任意一种米酒都能直接用于全部赣菜与 11 道炒锅配方（自动改写 27 处配方输入）。
- **8GB 实机验证**：
  - ModMind 构建通过（**318 Mods**），KubeJS `7/6/16` 脚本全部 `0 errors and 0 warnings`、`Added 886 recipes ... with 0 failed recipes`，实机验证 `gan_delight_reborn:sweet_wine` 与 `brewinandchewin:rice_wine` 双标签生效且 `unbound:villager_trade/gan_sweet_wine` 正常解锁。

---

## [0.5.1] - 2027-01-01

### ⚡ 自研无应力上限高阶动力方块「奇点电动马达（Singularity Electric Motor）」
- **新增方块与方块实体**（`unbound_integration:singularity_electric_motor`，归档于「Unbound: 无垠开拓」创造栏）：
  - **真正无应力上限（永不过载）**：内置 `100,000,000 SU`（1 亿 SU）初始应力容量地板，且当连接网络负载超过当前容量 50% 时自动倍增扩容，彻底告别机械动力工厂过载瓶颈，同时避免 `Infinity/NaN` 浮点溢出、100% 兼容应力计与 Jade。
  - **按实际负载动态耗电**：空载仅消耗 **`16 FE/t`** 维持电力；带载时按连接网络的真实应力负载动态扣电（**`1 FE/t = 16 SU`**，例如驱动 `32,768 SU` 仅耗 `2,048 FE/t`）；内置 **`10,000,000 FE`** 缓存，除输出轴面外的任意 5 面均可直连 FE 供电（最高 `1,000,000 FE/t` 输入），完美对接通量网络（Flux Networks）与 Powah 电缆。
  - **完整机械动力交互与外观**：支持 **`-256 ~ +256 RPM`** 滚轮自由调速（含反向旋转）、红石信号一键暂停（暂停时 `0 FE/t`）、扳手无损拆卸/旋转、工程师护目镜专属实时监控面板（运行状态 / `∞ SU` 容量 / 设定转速 / 实时负载 / 实时耗电 / 内部储能），并配备自绘黑曜石黄铜装甲外壳 + 充能紫青等离子发光线圈 + Flywheel 硬件实例化旋转半轴。
  - **中后期升级合成配方**（[singularity_electric_motor.json](modules/unbound_integration/src/main/resources/data/unbound_integration/recipe/singularity_electric_motor.json)）：工作台 3×3 升级合成（`4× 黄铜机壳 + 1× 精密构件 + 2× 金线轴 + 1× 电动马达 + 1× 下界之星`），零新增世界生成矿物、支持 AE2 自动合成。
- **8GB 实机验证**：
  - ModMind 构建通过（**318 Mods**），KubeJS `7/6/16` 脚本全部 `0 errors and 0 warnings`、0 失败配方，`[UnboundUnify]` 全绿，方块模型/贴图零报错。
  - 实机测试台验证：空载精确 `16 FE/t`；串联应力计 + 16 台动力压板机在 `64 RPM` 下 `8,192 SU → 512 FE/t`、在 `256 RPM` 下 `32,768 SU → 2,048 FE/t`（为原电动马达上限的 2 倍，应力计读数 `0.03%` 深绿零过载）；红石暂停 `0 FE/t` 与撤除恢复精准生效；实机截图确认黑曜石金框发光线圈与 Flywheel 旋转输出半轴无缝贴合。

---

## [0.5.0] - 2027-01-01

### 🐝 新增蜜蜂主题维度模组「黄蜂领域（The Bumblezone）」
- **新增模组（316 → 318 Mods）**：
  - **The Bumblezone（黄蜂领域）** `7.20.5+1.21.1-neoforge`：完整的巨型蜂巢维度，内含十余种蜂巢群系、远古神殿与试炼圣所、蜂后交易体系、蜜蜂坐骑（Beehemoth）、蜂刺长矛与晶体盾、蜂王浆/糖水/蜂蜜流体、原生自带完整简体中文汉化，以及内置 JEI / Curios / Create / Lootr / Friends & Foes 联动兼容。
  - **Resourceful Lib** `3.0.12`：The Bumblezone 必需前置库。
  - **进入方式**：在主世界找到任意蜂巢或蜂箱（Bee Nest / Beehive），向其投掷一颗**末影珍珠（Ender Pearl）**即可传送进入黄蜂领域；向下挖穿底部或向上挖穿顶部即可返回主世界。
- **四层物品/流体统一（遵循 UNBOUND 铁律）**：
  - 全量扫描 The Bumblezone 159 项物品与流体并比对全包既有 316 个模组，定位唯一跨模组重复项 **`the_bumblezone:honey_bucket` ⇄ `create:honey_bucket`**（均译作“蜂蜜桶”）。
  - 鉴于两者放置/盛取的是**物理机制完全不同的独立世界流体**（机械动力液态蜂蜜 vs 黄蜂领域可攀爬蜂蜜流体），采用 `tagOnly` 标签互通模式同步至 [ItemUnification.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/unify/ItemUnification.java) 与 [unify_items.js](overrides/kubejs/server_scripts/unify_items.js)：共享 `#c:buckets/honey` 与 `#the_bumblezone:buckets/honey`（流体侧同步共享 `#c:honey`），并自动将 `the_bumblezone:honey_bucket/to_honey_block`、`to_honey_bottle` 等硬编码配方输入重写为 `#c:buckets/honey`，保留两者独立盛放/放置机制且配方 100% 互通。
- **8GB 实机验证**：
  - ModMind 构建通过（**318 Mods**），8GB 实机测试会话启动零崩溃，KubeJS `7/6/16` 脚本全部 `0 errors and 0 warnings`、`Added 880 recipes, removed 41 recipes ... with 0 failed recipes`，`[UnboundUnify]` 统一 221 组 / 1722 条配方，The Bumblezone 零配方解析报错，`the_bumblezone:jei_plugin` 加载正常。
  - 实机验证 `the_bumblezone:honey_bucket` 标签与 `/execute in the_bumblezone:the_bumblezone run tp @s 0 100 0` 维度传送：黄蜂领域区块生成正常，Iris 光影、Voxy 超远视距与 Xaero 地图均平稳切换零异常。

---

## [0.4.49] - 2027-01-01

### 🧭 简化「探险家指南针（Explorer's Compass）」合成配方
- **调整配方**（[unbound_industry.js](overrides/kubejs/server_scripts/unbound_industry.js)）：
  - 移除原模组自带的「探险家指南针 + 指南针 → 探险家指南针」套娃重置配方（避免在 JEI 中造成误导，重置坐标可直接在指南针 GUI 内点击完成）。
  - 将原配方四角 `4× 蜘蛛网 + 4× 裂纹石砖` 调整为常规前期友好配方：**`4× 线（#c:strings） + 4× 铁锭（#c:ingots/iron） + 1× 指南针（minecraft:compass）`**。
- **8GB 实机验证**：
  - ModMind 构建通过（**316 Mods**），KubeJS `7/6/16` 脚本 0 报错 0 警告，`Added 880 recipes, removed 41 recipes ... with 0 failed recipes`，`[UnboundUnify]` 全绿。

---

## [0.4.48] - 2027-01-01

### 🚀 补齐「船体肋骨」等 4 个 Unbound 轨道/巨构前置结构方块合成配方（全量可量产）
- **根因定位**：`unbound_mega` 的全部 **18 种轨道设施与基站**（含 **反重力施工场基站 `antigrav_pylon`**、护盾穹顶基站、跃迁信标、太空电梯、轨道补给口等）配方均依赖 **`unbound:hull_rib`（船体肋骨）**，而 `unbound:hull_rib` 与 **恒星熔炉核心（`stellar_forge_core`）** 所需的 `unbound:dark_plating`、`unbound:gilded_furnace_bricks`、`unbound:gilded_furnace_lamp` 在 `unbound_pack` 中均无合成配方，导致只能拆解废船残骸/结构、完全无法自动化量产。
- **新增工业合成配方**（[unbound_industry.js](overrides/kubejs/server_scripts/unbound_industry.js)）：
  - **船体肋骨（`4× unbound:hull_rib`）**：`4× 蒙皮板（unbound:hull_plate） + 4× 铁锭（#c:ingots/iron）`
  - **深色舰板（`4× unbound:dark_plating`）**：`4× 蒙皮板（unbound:hull_plate） + 4× 深板岩砖（minecraft:deepslate_bricks）`
  - **镀金熔炉砖（`4× unbound:gilded_furnace_bricks`）**：`4× 深板岩砖（minecraft:deepslate_bricks） + 4× 金锭（#c:ingots/gold）`
  - **镀金熔炉灯（`2× unbound:gilded_furnace_lamp`）**：`4× 镀金熔炉砖（unbound:gilded_furnace_bricks） + 1× 荧石（minecraft:glowstone）`
- **8GB 实机验证**：
  - ModMind 构建通过（**316 Mods**），KubeJS `7/6/16` 脚本 0 报错 0 警告，`Added 879 recipes ... with 0 failed recipes`，`[UnboundUnify]`、`[UnboundCrushing]`、`[UnboundRecipes]` 与 `[UnboundJEI]` 全绿。

---

## [0.4.47] - 2027-01-01

### ⚙️ 补齐机械动力「粉碎轮 / 石磨」遗漏粉末与矿石配方（共 22 条）
- **新增机械动力粉碎兼容脚本**（[unbound_create_crushing_compat.js](overrides/kubejs/server_scripts/unbound_create_crushing_compat.js)）：全量排查全包 316 个 Mod 后，为以下遗漏的晶体/金属/矿石/食材粉末补齐机械动力配方（严格零冲突，保留 Create 煤炭→染料与 Create: Biotech 煤炭→碳粉等既有配方）：
  - **AE2 附属晶体 / 奇点磨粉（`create:milling`，石磨 + 粉碎轮双支持，与 Create 原生 AE2 4 种晶体粉一致）**：
    - **恩特罗水晶（`#c:gems/entro`）→ `1× 恩特罗粉`（`extendedae:entro_dust`）**
    - **破碎奇点（`advanced_ae:shattered_singularity`）→ `1× 破碎奇点粉`（`advanced_ae:quantum_infused_dust`）**
  - **寂静装备（Silent Gear）全系金属锭 / 粗矿 / 原矿粉碎（`create:crushing`，彻底告别手工锤子逐个敲粉）**：
    - 6 种金属锭（`深红铁 / 深红钢 / 烈焰金 / 蔚蓝银 / 蔚蓝琥珀金 / 泰伦钢`）→ `1× 对应金属粉`
    - 2 种粗矿（`深红粗铁 / 蔚蓝粗银`）→ `1× 金属粉 + 50% 金属粉 + 75% 经验颗粒`
    - 3 种原矿（`深红铁矿石 / 蔚蓝银矿石 / 圆粒金刚石矿石`）→ `2× 产物 + 概率额外产物 + 经验颗粒`
  - **Powah 晶质铀矿粉碎（`create:crushing`）**：
    - 贫矿 / 普通 / 富矿（含深板岩共 6 种）→ `1 / 2 / 4× 粗晶质铀 + 50% 粗晶质铀 + 75% 经验颗粒`
  - **烹饪 / 作物磨粉（`create:milling`，石磨 + 粉碎轮双支持）**：
    - **子弹椒**（`mynethersdelight:bullet_pepper`）→ `1× 胡椒粉 + 25% 胡椒粉`（匹配原砧板产出）
    - **菅米**（`immortalers_delight:travarice`）→ `4× 菅米粉`
    - **红薯**（`#c:crops/sweet_potato`）→ `1× 红薯粉`（`gan_delight_reborn:sweet_potato_flour`）
- **8GB 实机验证**：
  - ModMind 构建通过（**316 Mods**），KubeJS `7/6/16` 脚本 0 报错 0 警告，`[UnboundCrushing] Registered 22 Create milling/crushing compat recipes`，`Added 875 recipes ... with 0 failed recipes`，`[UnboundUnify]` 与 `[UnboundJEI]` 全绿。

---

## [0.4.46] - 2027-01-01

### 🧂 为村民交易专属调料/食材与经典原版道具补齐可合成配方（共 17 条）
- **新增配方脚本**（[unbound_villager_trade_recipes.js](overrides/kubejs/server_scripts/unbound_villager_trade_recipes.js)）：全量复用整合包 `#c:...` 统一标签与 `Item.exists` 守卫，覆盖原本必须刷村民才能获取的无配方物品：
  - **烧烤乐事（Barbeque's Delight）5 种 1 级屠夫专属调料**：
    - **孜然粉**（`barbequesdelight:cumin_powder`）：`玻璃瓶 + 2× 小麦种子 + #c:foods/pepper_powder + #c:salts`
    - **辣椒粉**（`barbequesdelight:chili_powder`）：`玻璃瓶 + 2× #c:crops/chili_pepper + #c:salts`
    - **蜂蜜芥末酱**（`barbequesdelight:honey_mustard_sauce`）：`蜂蜜瓶 + #c:foods/vinegar + 小麦种子 + #c:salts`
    - **布法罗酱**（`barbequesdelight:buffalo_sauce`）：`玻璃瓶 + #c:crops/chili_pepper + #c:foods/butter + #c:foods/vinegar + #c:crops/garlic`
    - **烤肉酱**（`barbequesdelight:barbeque_sauce`）：`玻璃瓶 + #c:crops/tomato + #c:foods/vinegar + 糖 + #c:crops/onion`
  - **赣味乐事（Gan Delight Reborn）7 种村民专属调料与食材**：
    - **五香粉**（`2×`）：`#c:foods/cinnamon + #c:foods/pepper_powder + #c:crops/chili_pepper + #c:foods/ginger + #c:salts`
    - **椒盐**（`2×`）：`#c:salts + #c:foods/pepper_powder`
    - **芝麻**（`4×`）：`小麦种子 + 甜菜种子 + 骨粉`
    - **香油**（`1×`）：`玻璃瓶 + 2× 芝麻 + #c:foods/cooking_oil`
    - **陈皮**（`2×`）：熔炉 / 烟熏炉 / 营火烘烤 `#c:fruits/orange`
    - **莲藕**（`2×`）：`睡莲 + 泥巴 + 骨粉`
    - **蒜苗**（`2×`）：`#c:crops/garlic + 骨粉`
  - **原版 Minecraft 村民交易专属经典道具（3 种）**：
    - **钟**（`minecraft:bell`）：`3× 木棍 + 5× #c:ingots/gold + 1× #c:nuggets/gold`
    - **鞍**（`minecraft:saddle`）：`5× #c:leathers + 1× #c:ingots/iron + 2× #c:strings`
    - **地球旗帜图案**（`minecraft:globe_banner_pattern`）：`纸 + 指南针 + 绿宝石`
- **8GB 实机验证**：
  - ModMind 构建通过（**316 Mods**），KubeJS `7/6/15` 脚本 0 报错 0 警告，`[UnboundRecipes] Registered 17 villager-trade-only item crafting recipes`，`Added 853 recipes ... with 0 failed recipes`，`[UnboundUnify]` 与 `[UnboundJEI]` 全绿。

---

## [0.4.45] - 2027-01-01

### 🔁 打通 Cognition「认知」⇄ 机械动力「液态经验」原生管道双向 20:1 互通（附修复 CEI 灌注机崩服 Bug）
- **原生管道双向精确换算引擎**（[XpFluidCompat.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/xp/XpFluidCompat.java)、[unbound_integration.mixins.json](modules/unbound_integration/src/main/resources/unbound_integration.mixins.json)）：
  - 针对 **Cognition 认知流体**（`cognition:cognitium_source`，`20 mB = 1 XP`）与 **机械动力附魔工业 / 生物动力液态经验**（`create_enchantment_industry:experience`，`1 mB = 1 XP`）因换算比例相差 20 倍导致管道无法直连的问题，构建全链路 20:1 守恒换算引擎，内置槽位级余数累加器（`0..19 mB`），即使在机械动力 16 RPM（`8 mB/tick`）低转速泵下也能零卡滞、零损耗、零复制流畅转换：
    - **认知 → 机械动力机器（管道直连）**：
      - [CeiConfigurableFluidTankCompatMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/CeiConfigurableFluidTankCompatMixin.java)：CEI **烈焰人附魔室、烈焰人锻造室、经典烈焰人附魔室、经验灯笼** 直接接收管道输入的 `认知`，自动按 `20 mB → 1 mB` 存入 `液态经验`。
      - [CeiInfuserCompatMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/CeiInfuserCompatMixin.java)：CEI **灌注机（Infuser）** 直接接收管道输入的 `认知` 并按 20:1 存入 `液态经验`。
      - [CreateBiotechBuddingExperienceCompatMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/CreateBiotechBuddingExperienceCompatMixin.java) & [CreateBiotechEvokerChamberCompatMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/CreateBiotechEvokerChamberCompatMixin.java) & [CreateBiotechExperiencePumpCompatMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/CreateBiotechExperiencePumpCompatMixin.java)：`Create: Biotech` 的 **经验母岩、唤魔者附魔室** 直接接收 `认知` 按 20:1 转换，**经验泵** 可直接从 Cognition 经验方尖碑抽取 `认知`。
    - **液态经验 → 经验方尖碑（管道直连）**：
      - [CognitionObeliskTankCompatMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/CognitionObeliskTankCompatMixin.java)：Cognition **经验方尖碑（Experience Obelisk）** 直接接收管道输入的 `create_enchantment_industry:experience`（及 `create_biotech:experience`），严格按 `1 mB → 20 mB` 存入 `认知`。
- **CEI 原生 DataMap 与工作盆换算配方补齐**：
  - [experience.json](overrides/kubejs/data/create_enchantment_industry/data_maps/fluid/unit/experience.json)：向 CEI `create_enchantment_industry:unit/experience` DataMap 登记 `cognition:cognitium_source = 20`，让 CEI **打印机、经验舱口、注液器经验修补、开放管道** 全部原生支持 `认知`。
  - [cognitium_to_experience.json](overrides/kubejs/data/unbound/recipe/mixing/cognitium_to_experience.json)：新增免加热机械动力搅拌配方 `200 mB 认知 → 10 mB 液态经验`，便于在通用流体储罐或 AE2 流体网络中显式转储（与 `经验块` 压榨配方零冲突）。
- **顺带修复 CEI「灌注机」放置即崩服 Bug**（[CeiInfuserCompatMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/CeiInfuserCompatMixin.java)、[build.gradle](modules/unbound_integration/build.gradle)）：
  - `Create: Enchantment Industry 2.4.2` 的 `InfuserBlockEntity.updateInfusionStats()` 调用了旧版 3 参 `EnchantmentTableStats.gatherStats(LevelReader, BlockPos, int)`，与包内 `ApothicEnchanting 1.6.4` 的 2 参签名不匹配导致放置灌注机立即抛出 `NoSuchMethodError` 崩服；现通过 `@Redirect` 重定向至 2 参 `gatherStats(LevelReader, BlockPos)` 彻底修复。
- **8GB 实机 4 组管道端到端验证**：
  - ModMind 构建通过（**316 Mods**），KubeJS `7/6/14` 脚本 0 报错 0 警告、`[UnboundUnify]` 与 `[UnboundJEI]` 全绿。
  - 16 RPM（`8 mB/tick`）实机实测全部 4 组链路精确守恒：`经验方尖碑 → 动力泵 → 烈焰人附魔室`（20:1 流畅转换）、`流体储罐 100 mB 液态经验 → 动力泵 → 经验方尖碑`（精确转为 `2000 mB 认知`）、`经验方尖碑 → 生物动力经验泵 → 经验母岩`（20:1 精确注入）、`经验方尖碑 → 动力泵 → 灌注机`（零崩服且 20:1 精确注入）。

---

## [0.4.44] - 2027-01-01

### ✨ 允许附魔台（含神化附魔台）直接附出「闲手诅咒」（`botanypots:idle_hands`）
- **新增魔咒标签补全**（[in_enchanting_table.json](overrides/kubejs/data/minecraft/tags/enchantment/in_enchanting_table.json)）：
  - 原版 `Botany Pots` 仅将 **闲手诅咒（`botanypots:idle_hands`）**（放进漏式植物盆内采集时永久不消耗工具耐久）放入村民交易标签 `#minecraft:tradeable`，导致普通附魔台与神化附魔台均无法附出。
  - 现将其以非覆盖方式追加至 `#minecraft:in_enchanting_table`（`required: false`），神化附魔台、原版附魔台以及 Create 附魔工业烈焰人附魔师均可正常在 **魔咒能量 25~50** 区间对书或锄头/剪刀直接附出「闲手诅咒」。
- **8GB 实机验证**：
  - ModMind 构建通过（**316 Mods**），KubeJS `7/6/14` 脚本 0 报错 0 警告、`[UnboundUnify]` 与 `[UnboundJEI]` 全绿。
  - 实机执行 `/neoforge tags minecraft:enchantment query botanypots:idle_hands` 确认已挂载 `minecraft:in_enchanting_table`、`botanypots:negate_harvest_damage`、`create_enchantment_industry:blaze_enchanter/enchanting` 等全部 6 个标签。

---

## [0.4.43] - 2027-01-01

### 🎬 修复鼓风机思索（Ponder）演示动画崩溃（含 Create: Dragons Plus 批量染色等全部鼓风机场景）
- **根因定位**：打开 `create:encased_fan`（鼓风机）思索动画时，Ponder 会一次性编译挂载在鼓风机上的全部场景（含 `Create: Dragons Plus` 批量染色与 `Create: Enchantment Industry 2.4.2` 的神化联动场景 `CEIAXPonderScenes.bulkSalvaging`）；而 **Apotheosis 8.9.0** 将旧版稀有/神话拆解材料字段 `Apoth.Items.RARE_MATERIAL` / `MYTHIC_MATERIAL` 重命名为 `LUMINOUS_CRYSTAL_SHARD` / `GODFORGED_PEARL`，导致编译 `bulkSalvaging` 时抛出 `NoSuchFieldError`，连带使整个鼓风机思索窗口无法打开并在 JEI 中触发「获取原料提示框时崩溃」。
- **内置兼容性补丁**（[CeiApotheosisPonderFixMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/CeiApotheosisPonderFixMixin.java)、[unbound_integration.mixins.json](modules/unbound_integration/src/main/resources/unbound_integration.mixins.json)）：
  - 在 `unbound_integration` 新增客户端 `@Pseudo` Mixin，精准将 `CEIAXPonderScenes.bulkSalvaging` 与 `lambda$bulkSalvaging$4` 对旧字段的 `GETSTATIC` 访问重定向至 `apotheosis:luminous_crystal_shard` 与 `apotheosis:godforged_pearl`（带向后兼容回退）。
- **8GB 实机验证**：
  - ModMind 构建通过（**316 Mods**），KubeJS `7/6/14` 脚本 0 报错 0 警告、`[UnboundUnify]` 与 `[UnboundJEI]`（181 条 ME 装罐机配方）全绿。
  - 实机对 `create:encased_fan` 长按 `W` 打开思索界面，日志确认触发 `[UnboundFix] Redirected Create: Enchantment Industry Ponder Apoth.Items rarity material fields for Apotheosis 8.9.0 compatibility.`，零 `NoSuchFieldError`，鼓风机全部思索动画（含批量染色、批量拆解等）顺利渲染打开。

---

## [0.4.42] - 2026-12-31

### 🧪 修复「高级酿造台」普通药水无法触发酿造 + 补齐「ME装罐机」JEI 专属配方页（全包 316 Mods）
- **根治 Easy Brewing「高级酿造台」无法酿造普通药水 Bug**（[hearthandharvest-common.toml](overrides/config/hearthandharvest-common.toml)）：
  - **根因定位**：`炉火与丰收（Hearth & Harvest 1.4.3）` 默认启用 `stackWaterBottles = true`，其 `WaterBottleMixin` 拦截 `ItemStack.getMaxStackSize()` 时仅给水瓶返回 `16`，同时硬编码给所有非水瓶的 `minecraft:potion`（粗制药水、迅捷药水等）强制 `return 1`，覆盖掉了 `Easy Brewing` 的 `PotionItemMixin`（16 堆叠）。导致高级酿造台模拟往输出槽塞入 3 瓶普通药水成品时因槽位上限为 `1 < 3` 而拒绝启动酿造。
  - **无侵入配置修复**：将 `overrides/config/hearthandharvest-common.toml` 中 `stackWaterBottles` 设为 `false`，把水瓶与全部药水的 16 堆叠统一交回 `Easy Brewing` 接管。
- **新增 ExtendedAE「ME装罐机（ME Canner）」JEI 专属配方分类**（[MeCanerJeiPlugin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/client/jei/MeCanerJeiPlugin.java)、[build.gradle](modules/unbound_integration/build.gradle)、[zh_cn.json](modules/unbound_integration/src/main/resources/assets/unbound_integration/lang/zh_cn.json)、[en_us.json](modules/unbound_integration/src/main/resources/assets/unbound_integration/lang/en_us.json)）：
  - 在 JEI 中为 `extendedae:caner` 补齐 **「ME装罐机 · 流体灌装」** 与 **「ME装罐机 · 流体排空」** 两类配方页（共注册 **181 条** 配方，覆盖 `空玻璃瓶 + 250 mB 水 ⇄ 水瓶` 以及全部有效源流体的 `空桶 + 1000 mB 流体 ⇄ 流体桶`）。
  - 在 JEI 中查 `水瓶` / `水桶` / `熔岩桶` 用途或配方，或对着 `ME装罐机` 按 `U` 均可直达，并支持 AE2 样板编码终端 `+` 按钮直接一键填入样板。
- **8GB 实机端到端验证**：
  - ModMind 构建通过（**316 Mods**）；KubeJS `7/6/14` 脚本 0 报错 0 警告、`[UnboundUnify]`（`220 组 / 2660 标签绑定 / 2383 输入 + 409 输出`）与 `[UnboundJEI] Registered 181 ExtendedAE ME Canner fill/empty JEI recipes.` 全绿。
  - 实机验证：`minecraft:potion[water]` 与 `minecraft:potion[awkward]` 均可正常 16 堆叠；高级酿造台内 `7× 水瓶 + 1× 地狱疣` 顺利酿出 `3× 粗制药水`（剩余 `4× 水瓶`），`3× 粗制药水 + 1× 糖` 顺利酿出 `3× 迅捷药水`。

---

## [0.4.41] - 2026-12-31

### 💧 打通 ExtendedAE「ME装罐机（ME Canner）」原生空玻璃瓶 ⇄ 水瓶双向自动灌装
- **内置功能增强**（[ExtendedAeCanerBottleMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/ExtendedAeCanerBottleMixin.java)、[unbound_integration.mixins.json](modules/unbound_integration/src/main/resources/unbound_integration.mixins.json)、[build.gradle](modules/unbound_integration/build.gradle)）：
  - 针对原版空玻璃瓶未注册为标准流体容器导致 ExtendedAE `ME装罐机` 无法灌水瓶的痛点，新增双向支持：
    - **填充模式（FILL）**：`1× 空玻璃瓶 + 250 mB 水 → 1× 水瓶`（消耗 80 AE），与 `ME装罐机` 原生的 `ICraftingMachine` 自动回吐完全衔接——**直接把 ME 样板供应器贴在 ME装罐机上**，写一条处理样板即可直接从 **ME 无限水元件** 1 刻秒灌水瓶（连带原生的水桶/熔岩桶灌装，彻底零管道、零机械动力！）。
    - **排空模式（EMPTY）**：`1× 水瓶 → 1× 空玻璃瓶 + 250 mB 水`（消耗 80 AE，且严格校验为纯净水瓶，不会误排空其他药水）。
- **FTB 百科同步**：已在第 10 章酿造节点（[zh_cn.snbt](overrides/config/ftbquests/quests/lang/zh_cn.snbt) / [en_us.snbt](overrides/config/ftbquests/quests/lang/en_us.snbt)）补充 `ME装罐机` 自动灌水瓶/水桶/熔岩桶用法提示。
- **8GB 实机端到端验证**：
  - ModMind 编译与全部完整性任务通过（**316 Mods**）；KubeJS `7/6/14` 脚本 0 报错 0 警告、`[UnboundUnify]` 与 `RecipeManager.hadErrorsLoading() = false` 全绿。
  - 实机放置 `extendedae:caner` + 顶面 `ae2:creative_energy_cell`，实测排空模式将 `1× 水瓶` 精准拆解为 `1× minecraft:glass_bottle + 250 mB minecraft:water`，切回填充模式立即触发 `[UnboundFix] ExtendedAE ME Canner glass bottle <-> water bottle (250 mB) support active.` 并将 `250 mB 水 + 空玻璃瓶` 瞬间灌回标准 `minecraft:potion[potion_contents={potion:"minecraft:water"}]`。

---

## [0.4.40] - 2026-12-30

### 🧪 替换自动酿造模组：移除粗糙的「Advanced Brewing Stands」，换装精致成熟的「Easy Brewing 1.3.1」（全包 316 Mods）
- **移除 Mod**：彻底卸载 `Advanced Brewing Stands 2.0.0`（GUI 简陋且上游漏注册 NeoForge `Capabilities.ItemHandler.BLOCK` 导致 AE2 样板供应器无法推入原料），并清理对应本地化覆盖文件与锁文件记录。
- **换装 Mod**：装入 **Easy Brewing（简易酿造）`1.3.1+1.21.1-neoforge`**（Modrinth `DusK80tO:cWb5uNbt`，零必需前置依赖，已同步锁定至 [modmind.modpack.lock.json](modmind.modpack.lock.json) 与 [modmind.pack.json](modmind.pack.json)，全包维持 **316 Mods**）：
  - **高级酿造台（`easybrewing:item_brewing_station`）**：精美原版风格贴图与 3D 模型渲染，将**燃料、瓶子、原料、成品输出**四类槽位彻底分离（成品进入独立 `OutputItemStackHandler`，**永不提前误抽半成品**）。
  - **面板 6 面可视化配置 & 原生能力注册**：右侧提供顶/底/前/后/左/右 6 个按钮点击设置每面槽位，原生正确注册 `Capabilities.ItemHandler.BLOCK` 并内置 **机械动力动力臂** 兼容，完美适配 AE2（瓶子面常驻水瓶/粗制药水 + 原料面直怼 ME 样板供应器 + 输出面直怼 ME 输入总线）。
  - **速度 / 产量升级 & 药水堆叠**：支持 `速度升级 I~III`、`产量升级 I~II` 以及原生可配置**药水堆叠**。
- **100% 简体中文补全 & FTB 百科同步**：
  - 原版已内置简体中文，新增 [overrides/kubejs/assets/easybrewing/lang/zh_cn.json](overrides/kubejs/assets/easybrewing/lang/zh_cn.json) 补齐缺失的 6 条方位按钮翻译（顶/底/正/背/左/右侧，**24/24 = 100%**）。
  - 同步更新 FTB 百科第 10 章节点为「简易酿造（Easy Brewing）：高级酿造台与自动酿药」（[10_mob_botany_xp.snbt](overrides/config/ftbquests/quests/chapters/10_mob_botany_xp.snbt)，全书 **11 章 · 97 节点**，ModMind FTB 诊断 `0` 报错）。
- **同类物品统一审计 & 8GB 实机验证**：
  - 仅注册 7 件专属酿造台与升级件，**0 重复基础原料/作物/金属**。
  - ModMind 锁文件核验通过（`309/309, errors: []`）且构建通过（**316 Mods**）；8GB 实机加载 `26,095` 条配方、KubeJS `7/6/14` 脚本 0 报错 0 警告、`[UnboundUnify]`、`[UnboundFix]` 与 `RecipeManager.hadErrorsLoading() = false` 全绿；实机 `/give` 全部 7 件物品并放置 `高级酿造台` 截图验收，3D 模型与图标渲染精美正常。

---

## [0.4.39] - 2026-12-30

### 🧪 新增 AE2 直连自动酿造模组「Advanced Brewing Stands 2.0.0」+ 全量简体中文汉化 + FTB 指南（全包 316 Mods）
- **新增 Mod**：装入 **Advanced Brewing Stands `2.0.0`**（`AdvancedBrewing-Stands-2.0.0-NeoForge-1.21.1.jar`，CurseForge `1689507:8849458`，零前置依赖，已同步锁定至 [modmind.modpack.lock.json](modmind.modpack.lock.json) 与 [modmind.pack.json](modmind.pack.json)，全包 **315 → 316 Mods**）。
  - **5 级提速进阶酿造台**：铁 / 金 / 钻石 / 绿宝石 / 下界合金酿造台，逐级加快酿造速度，兼容全部原版与模组药水配方。
  - **AE2 零折腾直连自动化**：ME 样板供应器直接贴在进阶酿造台上即可自动将瓶子与原料送入正确槽位（无需分顶面/侧面与中转箱），且**酿造期间自动锁定抽取**，另一面直贴 ME 输入总线即可无误抽回成品。
  - **三大升级插件（每台 2 插件槽）**：`能源插件`（消耗 FE 电力替代烈焰粉）、`水箱插件`（内置 9,000 mB 水箱接水管自动灌装空玻璃瓶）、`容量插件`（每个 +3 瓶位，单次最多 1 份原料同时酿 **9 瓶**）。
- **完整简体中文汉化 & FTB 百科更新**：
  - 原版仅含英/法双语，新增 [overrides/kubejs/assets/advancedbrewing/lang/zh_cn.json](overrides/kubejs/assets/advancedbrewing/lang/zh_cn.json) 完整翻译全部 15 条方块/物品/插件/Tooltip/界面词条（**15/15 = 100%**）。
  - 在 FTB 百科第 10 章新增「进阶酿造台（AE2 直连自动酿药）」玩法节点（[10_mob_botany_xp.snbt](overrides/config/ftbquests/quests/chapters/10_mob_botany_xp.snbt)，全书 **11 章 · 97 节点**，ModMind FTB 诊断 `0` 报错）。
- **同类物品统一审计 & 8GB 实机验证**：
  - 仅注册 8 件专属进阶酿造台与插件，**0 重复基础原料/作物/金属**。
  - ModMind 锁文件核验通过（`309/309, errors: []`）且构建通过（**316 Mods**）；8GB 实机启动加载 `26,096` 条配方、KubeJS `7/6/14` 脚本 0 报错 0 警告、`[UnboundUnify]`（220 组 2,660 项标签绑定、1,719 条配方统一）、`[UnboundFix]` 线程安全补丁与 `RecipeManager.hadErrorsLoading() = false` 全绿；实机 `/give` 全部 5 级酿造台与 3 种插件并截图验收渲染正常。

---

## [0.4.38] - 2026-12-30

### 🐛 恶性 Bug 热修复：彻底根治单人游玩「点方块无响应 + 保存退出永久卡死」服务端线程死循环
- **根因定位（实机 `jstack` 堆栈实锤）**：
  - `Dungeon's Delight 1.5.2` 的 `RottenHeartManager` 使用了一个**非线程安全的全局静态 `WeakHashMap`**，而该类会在每次创建任意 `LivingEntity`（构造函数调用 `setHealth()`）时被触发。
  - 在单人集成服下，`Server thread`（刷怪/实体生成）与 `Render thread`（客户端实体同步）并发读写同一个 `WeakHashMap` 时，会触发经典 Java `WeakHashMap` 并发扩容链表成环，导致 **`Server thread` 永久陷入 `WeakHashMap.get` 100% CPU 死循环**——表现为玩家仍可自由走动，但所有方块交互/打开容器毫无响应，点击保存退出时 Xaero 地图清理线程与主线程等待服务端而永久卡死。
- **根治修复**（[DungeonsDelightRottenHeartSyncMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/DungeonsDelightRottenHeartSyncMixin.java)、[unbound_integration.mixins.json](modules/unbound_integration/src/main/resources/unbound_integration.mixins.json)、[build.gradle](modules/unbound_integration/build.gradle)）：
  - 在 `unbound_integration` 中新增 MixinExtras `@WrapMethod` 线程安全锁，对 `RottenHeartManager.get` 与 `RottenHeartManager.save` 全程加锁串行化（无嵌套锁、零死锁风险、保留原 WeakHashMap GC 回收机制），从根源彻底杜绝并发扩容成环。
- **8GB 实机验证**：
  - ModMind 编译及全部完整性任务（`:prefabPatchIntegrity`、`:journalRegression`、`:megaJournalWithApi`）通过（**315 Mods**）。
  - 8GB 实机日志明确输出 `[UnboundFix] Thread-safe guard active for Dungeon's Delight RottenHeartManager.get/save`，KubeJS `7/6/14` 脚本 0 报错 0 警告，`[UnboundUnify]` 与 `RecipeManager.hadErrorsLoading() = false` 全绿；实机高频召唤多种生物（发光鱿鱼/僵尸/骷髅）并干净停止会话，全部瞬间响应零异常。

---

## [0.4.37] - 2026-12-30

### 📖 新增 FTB 百科独立章节「Unbound 机械与工业设备全览」（全书 11 章 · 96 节点）
- **新增独立章节** [11_unbound_machines.snbt](overrides/config/ftbquests/quests/chapters/11_unbound_machines.snbt)（归属「◈ 工业与星海」分组，紧邻「星际航天与太空巨构」之后；双语文本同步写入 [zh_cn.snbt](overrides/config/ftbquests/quests/lang/zh_cn.snbt) 与 [en_us.snbt](overrides/config/ftbquests/quests/lang/en_us.snbt)），按 **10 大功能小块** 完整盘点 Unbound 0.18.2 自带的全套现代化机器（并确认 Unbound 原生汉化 `39,922 / 39,922` 全覆盖零缺失）：
  1. **总览与通用规则**：Mk1–Mk4 核心升级、升级卡、各面进出/红石配置，以及与 Powah/Pipez/AE2/Flux Networks 线缆直连和 `万用表` 排障。
  2. **① 种植与农业**：`水培床`（无土/无水/无光/真空种植）、`水培护理喷灌机`（自动湿润耕地/水培床+范围催熟，支持骨粉/磷酸盐）与 `海水淡化器`（24 小时产盐）。
  3. **② 基地防御与守护**：`斥力护盾发生器`（推离敌怪+偏转弹射物）、`医疗生物舱`（回血+医疗凝胶回饱食）、`流明探照灯塔`（大片隐形光源网格）与 `重力发生器`。
  4. **③ 经验、附魔与刷怪**：`经验方尖碑虹吸器`（自动吸球转液态经验并存取等级）、`自动附魔矩阵`（附魔/剥离/合并且**零铁砧惩罚**）与 `刷怪笼重构仪`（灵魂瓶刷怪或零卡顿模拟掉落）。
  5. **④ 基地效率黑科技**：`时空加速器`（机器 Tick 加速力场）、`无线充能尖塔`、`真空收集器`（带过滤分拣）、`区块稳定器`、`遥测中继枢纽` 与 `建筑投影仪`（自动建安全壳）。
  6. **⑤ 采矿、扫描与废料回收**：`矿脉共振扫描仪` + `激光采矿塔`（精准挖矿不毁地表）、`物质回收粉碎机` 与 `随身僚机`（肩头智能无人机自动挖掘/耕地/建房）。
  7. **⑥ 发电与无线电网**：燃煤/太阳能/免燃料温差/洋流涡轮、电动力系绳、轨道能量收集阵列、感应发射器、跨维度 `纠缠共振器` 与能量转换器。
  8. **⑦ 加工产线与三大重型多方块**：粉碎机/磁力压砧/电炉/冷冻机/火焰分离器/化工产线，以及 `分子装配大厅（5×5）`、`工业高炉铸造厂（三倍助熔剂炼矿）`、`粒子对撞机舱（反物质/中子尘）`。
  9. **⑧ 全套核能工业**：铀浓缩级联、乏燃料后处理、辐射隔离冷却池、压水/熔盐/快中子增殖/聚变托卡马克四代反应堆，以及热交换器、3600 RPM 蒸汽巨型汽轮机、双曲线冷却塔与中子反射器。
  10. **⑨ 仓储、物流与交通**：数字仓储终端/单元/合成卡/无线终端、自动装配机、气动邮站、快递无人机巢、跨维量子货运节点（兼容 AE2/Create）、轿厢电梯、传送信标与火箭加注/充电塔。
  11. **⑩ 外星维生、深海基地与行星改造**：生物反应器/电解器/氧气穹顶/酸液中和器、鳃场/排水器/薄膜湿门/三型潜艇船坞，以及最大 512 格半径的 `地形改造机`。
- **校验结果**：ModMind FTB Quests 诊断零报错（`chapterCount: 11, questCount: 96, diagnosticCount: 0`）。

---

## [0.4.36] - 2026-12-30

### 📖 新增 FTB 百科第 10 章「刷怪塔、盆栽与经验自动化」+ 近期功能模组全量 100% 汉化
- **FTB 模组百科新增第 10 章**（归属「◈ 工业与星海」分组，全书扩展至 **10 章 · 85 个零前置百科节点**，[10_mob_botany_xp.snbt](overrides/config/ftbquests/quests/chapters/10_mob_botany_xp.snbt)、[zh_cn.snbt](overrides/config/ftbquests/quests/lang/zh_cn.snbt)、[en_us.snbt](overrides/config/ftbquests/quests/lang/en_us.snbt)）：
  - **刷怪、盆栽与经验自动化总览**：梳理四件套分工及与神化刷怪笼、AE2/抽屉、时间之瓶/加速火把的联动路线。
  - **Mob Grinding Utils（3 节点）**：手把手教学「怪物棉签取样 → GM鸡饲料喂鸡出刷怪蛋 → 改写神化刷怪笼」四步闭环；详解诅咒之土/欣喜之土、遮光防爆玻璃、末影抑制器、怪物捣碎器（满级抢夺/斩首/锋利）与吸收漏斗（物品+液体XP双路输出）；说明奇异水槽/巨型储罐、经验固化机与生物刷怪器用法。
  - **Botany Pots & Botany Trees（2 节点）**：详解漏式植物盆栽坐箱子/抽屉/ME 接口实现甘蔗（纸张）、亚麻与各类作物零卡顿量产，搭配沃土/闲手诅咒/加速手段；介绍盆栽全自动林场布局。
  - **Cognition 经验方尖碑（3 节点）**：详解经验方尖碑无损存取、记忆石板远程提取、开悟/幸运护符与全包 `#c:experience` 经验流体管道互通；教学噬菌体+琼脂书架被动经验农场与调试权杖绑定经验泉秒修经验修补装备；梳理分子重组仪、精密祛魔台（精准剥离诅咒/附魔）及海神/地狱/混沌药剂等实用道具。
- **全量简体中文汉化补齐（7 个近期新增模组全部达成 100% 汉化）**：
  - 复核确认 `Botany Pots`（238/238）、`Cognition`（192/192）、`Torcherino`（18/18）、`Mob Grinding Utils`（146/146，含前版补齐的 93 条）与 `ME Requester`（27/27）全部无英文遗漏。
  - 补齐 **Time in a Bottle（时间之瓶）** 残留英文词条（[overrides/kubejs/assets/tiab/lang/zh_cn.json](overrides/kubejs/assets/tiab/lang/zh_cn.json)，4/4 = 100%）。
  - 完整汉化 **Extreme Sound Muffler（超级消音器）** 全部 97 条界面、按键、锚点与配置文本（[overrides/kubejs/assets/extremesoundmuffler/lang/zh_cn.json](overrides/kubejs/assets/extremesoundmuffler/lang/zh_cn.json)，97/97 = 100%）。
- **校验结果**：
  - ModMind FTB Quests 诊断零报错（`chapterCount: 10, questCount: 85, diagnosticCount: 0`）；ModMind 项目构建通过（**315 Mods**）。

---

## [0.4.35] - 2026-12-30

### 🌱 装入刷怪蛋/盆栽/经验自动化四件套「Mob Grinding Utils + Botany Pots + Botany Trees + Cognition」（全包 315 Mods）
- **新增 4 个轻量高实用自动化 Mod**（已同步锁定至 [modmind.modpack.lock.json](modmind.modpack.lock.json) 与 [modmind.pack.json](modmind.pack.json)，所需前置 `Bookshelf 21.1.81`、`Prickle 21.1.11`、`GeckoLib 4.9.6` 整合包已原生具备，全包 **311 → 315 Mods**）：
  - **Mob Grinding Utils `1.1.10+mc1.21.1`**（CurseForge `254241:6804869`）：
    - **刷怪蛋自由制作链**：用 **生物棉签（`mob_grinding_utils:mob_swab`）** 右键任意目标生物取样 → 与桶装液态经验 + 种子合成 **转基因鸡饲料（`mob_grinding_utils:gm_chicken_feed`）** → 喂鸡后直接炸出该生物的**原版刷怪蛋**，搭配神化刷怪笼随心改写任意指定怪物刷怪笼。
    - 附带 **生物粉碎机（`saw`，支持抢夺/斩首/锋利升级）**、**吸收漏斗（物品+液态经验同步吸入）**、**恐怖泥土（`dreadful_dirt` 敌对怪高速刷怪土）** 与 **惬意泥土（友好动物刷怪土）**。
  - **Botany Pots `21.1.44`**（Modrinth `U6BUTZ7K:RjHfHgSn`）+ **Botany Trees `21.1.7`**（Modrinth `mvs7RoIW:aKBCDOy9`）：
    - **漏斗花盆（`botanypots:terracotta_hopper_botany_pot` 等）** 放在箱子、功能性抽屉或 ME 接口上方即可单格全自动循环种植并导出作物与树苗：放甘蔗/亚麻/木头即可零操作、极低 TPS 稳定量产纸张、亚麻纤维、原木与各类农作物（支持搭配农夫乐事沃土等加速土壤）。
  - **Cognition（Experience Obelisk）`2.4.13`**（CurseForge `579484:8406272`）：
    - **经验方尖碑（`cognition:experience_obelisk`）**：海量无损存取经验、一键存取 1/10/全部等级、范围内自动吸附掉落经验球并自带经验修补与被动经验泉喷吐机制。
    - 与 Mob Grinding Utils 流体经验及精妙核心液态经验原生共享 `#c:experience` 标签（同时收录 `cognition:cognitium_source`、`mob_grinding_utils:fluid_xp`、`sophisticatedcore:xp_still`），管道无缝互通。
- **简体中文补全**：
  - `Botany Pots`（238/238）与 `Cognition`（194/192）原生汉化完备；针对 `Mob Grinding Utils` 原生 `zh_cn.json` 仅覆盖 55/146 条的问题，新增 [overrides/kubejs/assets/mob_grinding_utils/lang/zh_cn.json](overrides/kubejs/assets/mob_grinding_utils/lang/zh_cn.json) 补齐全部 93 条缺失翻译（**146/146 100% 汉化**）。
- **同类物品四层统一审计 & 8GB 实机验证**：
  - 全量扫描 4 个新 Mod 注册物品：均为刷怪塔机器/升级件、花盆与经验方尖碑专属功能道具，**0 重复基础作物/金属/原料**，且新增的 Botany Pots/Trees 配方由 `[UnboundUnify]` 自动纳入输入/输出统一（1,714 → **1,719 条配方**，220 组 2,660 项标签绑定）。
  - ModMind 构建通过（**315 Mods**）；8GB 实机测试会话加载 `26,088` 条配方零统一错误、KubeJS `7/6/14` 脚本 0 报错 0 警告、`RecipeManager.hadErrorsLoading() = false`、新 Mod 零报错；实机 `/give` 并发放 `生物棉签`、`转基因鸡饲料`、`生物粉碎机`、`吸收漏斗`、`恐怖泥土`、`漏斗花盆`、`经验方尖碑`、`经验泉` 全部渲染与功能正常。

---

## [0.4.34] - 2026-12-30

### ✨ 附魔台内置「免费一键刷新」按钮（兼容原版 / 神化 / 渡鸦）+ 打通亚麻纤维全途径加工
- **附魔台免费一键刷新（内置于 `unbound_integration`）**：
  - 在原版附魔台、神化附魔台（`ApothEnchantmentScreen`）与渡鸦附魔台（`RavenEnchantmentScreen`）顶部新增 **「↻ 刷新」** 按钮（精准排布于神化 `?` 信息页签左侧，零遮挡、零错位）。
  - 点击即向服务端发送 `unbound_integration:enchant_reroll` 网络包（[EnchantRerollNetwork.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/enchant/EnchantRerollNetwork.java)、[EnchantRerollClient.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/client/EnchantRerollClient.java)），**0 经验、0 青金石消耗**直接重置附魔种子并同步刷新 3 栏附魔词条、符文与神化全部线索提示。
- **打通寂静装备「亚麻纤维（`silentgear:flax_fiber`）」获取与加工路线**（[unbound_industry.js](overrides/kubejs/server_scripts/unbound_industry.js)）：
  - 针对野外最常见的补充模组亚麻（`supplementaries:flax`）无法直接产出寂静装备亚麻纤维的痛点，新增 3 条加工配方与 1 组种子互转：
    - **工作台**：`2× 补充模组亚麻 → 2× 亚麻纤维`（零冲突保留 `1× 亚麻 → 线` 与 `3×3 → 亚麻块`）
    - **农夫乐事砧板刀切**：`1× 补充模组亚麻 + 任意厨刀 → 2× 亚麻纤维`
    - **机械动力石磨**：`1× 补充模组亚麻 → 2× 亚麻纤维`（额外 50% 概率 +1）
    - **双亚麻种子双向 1:1 互转**：`supplementaries:flax_seeds ⇄ silentgear:flax_seeds`（保留各自种植机制，随时切换）
- **8GB 实机验证**：
  - ModMind 编译与打包通过（**311 Mods**）；KubeJS `7/6/14` 脚本 0 报错 0 警告，新增 5 条亚麻配方全部加载成功（`0 failed recipes`），`[UnboundUnify]` 与 `RecipeManager.hadErrorsLoading() = false` 全绿。
  - 实机搭建 15 书架神化附魔台，放入钻石镐与 64 青金石并截图前后对比：点击顶部 **「↻ 刷新」** 按钮后，附魔种子即时刷新（`0 → 1596477264`）、附魔档位从 `[10, …, 30]`（`效率 III`）即时变为 `[9, 23, 30]`（`耐久 III`），符文与神化线索完整同步且青金石与经验 0 消耗。

---

## [0.4.33] - 2026-12-30

### 📦 新增 AE2 自动保底补货扩展「ME Requester 1.5.1」+ 完整简体中文汉化（全包 311 Mods）
- **新增 Mod**：装入 **ME Requester `1.21.1-1.5.1`**（`merequester-neoforge-1.21.1-1.5.1.jar`，Modrinth `E6BFl96N:aDF1ew8Y`，已同步锁定至 [modmind.modpack.lock.json](modmind.modpack.lock.json) 与 [modmind.pack.json](modmind.pack.json)）。
  - **ME 请求器（`merequester:requester`）**：接入 ME 网络后可配置 5 条库存保底规则（目标物品/流体 + 保底库存量 + 单次合成批量），当仓库存量低于阈值时自动向合成 CPU 下单发起合成，工作台与机器加工样板全支持。
  - **ME 请求终端（`merequester:requester_terminal`） & 无线请求终端（`merequester:wireless_requester_terminal`）**：集中查看与编辑全网所有 ME 请求器，并与整合包既有 `ae2wtlib 19.6.1` 原生联动，可合入无线通用终端随身调控。
- **完整简体中文补全**：补齐原版 `zh_cn.json` 缺失的 4 条词条（无线请求终端、快捷键、无可用 CPU 状态提示），写入 [overrides/kubejs/assets/merequester/lang/zh_cn.json](overrides/kubejs/assets/merequester/lang/zh_cn.json)（27/27 条目 100% 汉化）。
- **同类物品统一审计 & 8GB 实机验证**：
  - 仅注册 3 件 AE2 专属功能元件，无重复基础原料或配方冲突，无需改动四层统一表。
  - ModMind 构建通过（**311 Mods**）；8GB 实机启动零报错，KubeJS `7/6/14` 脚本 0 报错 0 警告，`[UnboundUnify]`（220 组 2,660 项标签绑定、1,714 条配方统一）与 `RecipeManager.hadErrorsLoading() = false` 全绿，`[hostilenetworks]` 成功注册并同步全部 **71 个数据模型（含全部 34 个方块数据模型）**；实机发放并验证 `ME 请求器`、`ME 请求终端`、`无线请求终端`、`时间之瓶`、`加速火把`、`二重压缩加速火把`、`青金石矿/绯红铁矿/钛铁矿数据模型` 全部正常渲染与生效。

---

## [0.4.32] - 2026-12-29

### ⛏️ 开启 HNN 方块数据模型 + 全包 34 种金属/矿石方块模型全覆盖 + 新增「时间之瓶」与「加速火把」（全包 310 Mods）
- **启用 Hostile Neural Networks（敌对神经网络）方块数据模型**：
  - 新增 [overrides/config/hostilenetworks.cfg](overrides/config/hostilenetworks.cfg) 开启 `B:"Enable Block Data Models"=true`，原生解锁 **9 种原版矿石方块模型**（含**青金石矿 → 16× 青金石**、煤/铜/铁/金/红石/钻石/绿宝石/下界石英），彻底打通青金石等矿物的自动化量产路径。
- **全包 34 种金属/矿石方块数据模型覆盖 75 种矿石方块**（[overrides/kubejs/data/hostilenetworks/data_models/blocks/](overrides/kubejs/data/hostilenetworks/data_models/blocks/)）：
  - **8 个原版矿石变体补全**：保留原版掉落与耗电，追加 `Meadow` 高山矿石与 `Unbound` 潮汐/行星矿石变体，任意变体均可右键调谐与挖掘升级。
  - **8 个主世界 / 下界 / 末地新增金属模型**：**远古残骸**（下界合金碎片）、**锌矿**（Create）、**绯红铁矿**（Silent Gear，含黑石变体）、**蔚蓝银矿**（Silent Gear）、**方铅矿**（Superb Warfare + Unbound 三变体合一，统一产出标准 `unbound:raw_galena`）、**银矿**（Superb Warfare）、**白钨矿**（Superb Warfare）、**晶质铀矿**（Powah 全 6 种贫/普通/富/深板岩变体）。
  - **17 个 Unbound 太空行星金属模型**：钛铁矿、铱矿、太空朱砂矿（含朱砂壳）、铋矿、锇铱矿（含 r过程铂矿）、r过程铀矿、四方镍纹石矿、精金矿、致密铁矿、幽魂铁矿、铜绿矿、风骨矿、核铁矿、琥珀金矿、铁岩矿、孔雀矿、环金矿（星金），均配置对应行星基底岩石掉落。
  - 补全全部 25 个新增模型的中英文图鉴词条（[zh_cn.json](overrides/kubejs/assets/hostilenetworks/lang/zh_cn.json)、[en_us.json](overrides/kubejs/assets/hostilenetworks/lang/en_us.json)）。
- **新增 2 款主流 Tick 加速 Mod（已锁定至 [modmind.modpack.lock.json](modmind.modpack.lock.json) 与 [modmind.pack.json](modmind.pack.json)）**：
  - **Time in a Bottle `6.5.4`**（`tiab-neoforge-6.5.4.jar`，Modrinth `LQdpBqdS:rG10hU1G`）：随身自动储存游玩时间，右键模拟室等任意方块即可消耗存量时间开启 `2× ~ 256×` 爆发加速；同步补全缺失的中文词条（[overrides/kubejs/assets/tiab/lang/zh_cn.json](overrides/kubejs/assets/tiab/lang/zh_cn.json)，4/4 完整汉化）。
  - **Torcherino `24.0.6`**（`Torcherino-neoforge-1.21-24.0.6.jar`，Modrinth `nrYJaijm:e19toaIH`）：新增加速火把、压缩/二重压缩加速火把、加速南瓜灯与加速灯笼，插在机器旁即可自定义范围与倍率持续加速（原生 18/18 完整简体中文）。
- **同类物品统一审计与静态校验**：
  - 经全包比对，`Time in a Bottle` 与 `Torcherino` 均只注册独立功能道具/火把，配方仅消耗原版材料，无重复原料或配方冲突；34 个 HNN 方块数据模型静态校验 0 错误（75 个方块零重复认领，所有方块/物品 ID 均实存且全部产出标准统一物品）。

---

## [0.4.31] - 2026-12-27

### 🔇 新增「超级消音器（Extreme Sound Muffler 4.07）」+ 完整简体中文汉化（全包 308 Mods）
- **新增客户端 QoL Mod**：装入 `ExtremeSoundMuffler-4.07_NeoForge-1.21.1.jar`（Modrinth `5IIKsxiL:KM1ZKFXI`，已同步锁定至 [modmind.modpack.lock.json](modmind.modpack.lock.json) 与 [modmind.pack.json](modmind.pack.json)）。
  - 打开背包（`E`）点击人物框右上角**红色斜杠小喇叭按钮**（或在按键设置中绑定快捷键）即可打开消音器面板。
  - 支持在「最近 / 全部 / 模组 / 方块」列表中精准搜索并单独静音或调低任意音效音量（如搜索 `railgun` 一键关闭或调小戴森立方计划电磁弹射声音 `dysoncubeproject:railgun`），并支持按**区域锚点（Anchors）**仅在指定基地范围内消音。
- **完整简体中文补全**：原版 JAR 未含 `zh_cn.json`（0/97），新增 [overrides/kubejs/assets/extremesoundmuffler/lang/zh_cn.json](overrides/kubejs/assets/extremesoundmuffler/lang/zh_cn.json) 完成 **97/97 条目 100% 汉化**。
- **同类物品四层统一审计 & 8GB 实机验证**：
  - 纯客户端 UI 模组，无新增物品/方块/配方，无需改动四层统一脚本。
  - ModMind 构建通过（**308 Mods**）；8GB 实机启动零报错，KubeJS `7/6/14` 脚本 0 报错 0 警告，`[UnboundUnify]` 与 `RecipeManager.hadErrorsLoading() = false` 全绿，实机验证生存背包内消音器图标渲染与主界面弹窗交互正常。

---

## [0.4.30] - 2026-12-27

### 💽 商行「③ 能源与网络」上架 1k~16k 无种类限制 ME 磁盘驱动器（新手极简大箱子直出）
- **商行商品新增**（[unbound_shop_seed.js](overrides/kubejs/server_scripts/unbound_shop_seed.js)、[unbound_market.shop](overrides/ldlib2/assets/viscript_shop/shop/unbound_market.shop)）：
  - 在「③ 能源与网络」紧邻既有 ME 存储元件处新增售卖 3 款 **无 63 种类型上限** 的 ME 磁盘驱动器（DISK）：
    - **1k ME 磁盘驱动器**（`ae2things:disk_drive_1k`，可存 1,000 件任意种类物品，**280 币**）
    - **4k ME 磁盘驱动器**（`ae2things:disk_drive_4k`，可存 4,000 件任意种类物品，**460 币**）
    - **16k ME 磁盘驱动器**（`ae2things:disk_drive_16k`，可存 16,000 件任意种类物品，**780 币**）
  - 商店版本号升级至 `v9_ae2_disk_drives_1k_16k_20261227`（旧存档进图自动刷新，保留余额），全商行商品总数提升至 **1,335 件**。
- **8GB 实机验证**：
  - ModMind 构建通过（**307 Mods**）；`[UnboundMarket]` 正常生成 `1,335` 件商品，KubeJS `7/6/14` 脚本 0 报错 0 警告，`[UnboundUnify]` 与 `RecipeManager.hadErrorsLoading() = false` 全绿。
  - **实机兼容性实测通过**：将 `ME 箱子（ae2:chest）` 与 `水晶谐振发电机（ae2:crystal_resonance_generator）` 紧邻放置，成功将 `4k ME 磁盘驱动器` 放入 ME 箱子元件槽并亮绿灯直接上线使用，无需任何 ME 线缆或控制器。

---

## [0.4.29] - 2026-12-27

### ⚡ 新增 4 款 AE2 顶级生态附属 + 商店补齐新手「ME 箱子 + 发电机」即插即用套组（全包 307 Mods）
- **新增 4 款 AE2 附属 Mod（已锁定至 [modmind.modpack.lock.json](modmind.modpack.lock.json) 与 [modmind.pack.json](modmind.pack.json)）**：
  - **AdvancedAE `1.6.12`**（`AdvancedAE-1.6.12-1.21.1.jar`，CurseForge `1084104:8564177`，内置 `AE2AddonLib 1.0.3`）：新增 **量子电脑（Quantum Computer）**无限并行多核合成 CPU、支持按面精准发料的 **高级样板供应器**、自动保底库存的 **量子合成器（Quantum Crafter）**、反应室以及可插功能卡的 **量子护甲**（原生 246/246 全简体中文）。
  - **Applied Create `1.1.8`**（`appliedcreate-1.21.1-1.1.8.jar`，Modrinth `XmZgyZzj:rqrW3P8C`）：深度打通 **AE2 × Create 6.0**，新增直接对接动力合成器阵列的 **安山/黄铜样板供应器**、**应力 P2P 通道**、**ME 变速箱**（旋转应力 ↔ ME 存储双向转换）、**动力能源接收器**、**ME 蓝图加农炮**、**空间装配器** 以及 `1k~256M` **应力存储元件**（原生 86/86 全简体中文，且自动激活与 `ExtendedAE` / `AdvancedAE` / `JEI` 的联动）。
  - **Polymorphic Energistics `0.4.1`**（`polyeng-0.4.1.jar`，CurseForge `941096:5545923`）：为 AE2 合成终端与样板编码终端接入 `Polymorph` 多态配方切换，彻底解决 300+ Mod 大包在 ME 终端里的同料多配方冲突。
  - **AEInfinityBooster `2.1.2`**（`aeinfinitybooster-neoforge-2.1.2-mc1.21.1.jar`，CurseForge `559313:9483395`）：新增 **无限增幅卡** 与 **跨维度卡**，支持在下界、末地、太空轨道巨构及环世界全维度无线访问主世界 ME 网络；同步补齐 26/26 条完整简体中文汉化（[overrides/kubejs/assets/aeinfinitybooster/lang/zh_cn.json](overrides/kubejs/assets/aeinfinitybooster/lang/zh_cn.json)）。
- **商店补齐新手 AE2 极简大箱子方案**（[unbound_shop_seed.js](overrides/kubejs/server_scripts/unbound_shop_seed.js)、[unbound_market.shop](overrides/ldlib2/assets/viscript_shop/shop/unbound_market.shop)）：
  - 在「③ 能源与网络」新增售卖 **ME 箱子（`ae2:chest`，240 币）**，紧邻既有 **水晶谐振发电机（`ae2:crystal_resonance_generator`，220 币）** 与 **4k ME 物品存储元件（`ae2:item_storage_cell_4k`）**，休闲新手买齐三件贴在一起即可秒变超大箱子，零网络布线门槛；全商行商品扩充至 **1,332 件**，并将商店版本升级至 `v8_ae2_me_chest_starter_20261227`（旧存档进入自动无损同步）。
- **同类物品四层统一审计 & 8GB 实机验证**：
  - 经全包比对，4 款新 Mod 均无任何重复作物/原料/基础金属，无需改动四层统一脚本。
  - ModMind 构建通过（**307 个 Mod**）；8GB 实机启动零报错，KubeJS `7/6/14` 脚本 0 报错 0 警告，`[UnboundUnify]`（220 组 2,660 项标签绑定、1,714 条配方统一）与 `RecipeManager.hadErrorsLoading() = false` 全绿，`[UnboundMarket]` 正常生成 1,332 件商品，实机发放 `ME 箱子`、`水晶谐振发电机`、`量子电脑核心`、`高级扩展样板供应器`、`跨维度卡`、`黄铜样板供应器`、`ME 变速箱`、`256M 应力存储元件` 贴图渲染正常。

---

## [0.4.28] - 2026-12-27

### 💾 新增 AE2 超大容量与无类型限制存储扩展：「MEGA Cells」+「AE2 Things」+「AE2 MEGA Things」（全包 303 Mods）
- **新增 Mod（已锁定至 [modmind.modpack.lock.json](modmind.modpack.lock.json) 与 [modmind.pack.json](modmind.pack.json)）**：
  - **MEGA Cells `4.11.0`**（`megacells-4.11.0.jar`，CurseForge `622112:7952621`）：在 AE2 原生 `1k~256k` 之上新增 **`1M / 4M / 16M / 64M / 256M`** 物品/流体/便携存储元件、同规格 **`1M~256M` 巨型合成存储器（MEGA CPU）**、单种物品近乎无限存储的 **MEGA 散装物品存储元件（Bulk Cell）**（搭配压缩卡与解压模块自动互通方块/锭/粒，实机自动收集 `431` 条压缩链）以及高通量 MEGA 接口/样板供应器与超级致密能源元件，并与整合包既有 `ExtendedAE` 晶体装配器/电路切片机原生联动。
  - **AE2 Things `1.4.2-beta`**（`AE2-Things-1.4.2-beta.jar`，CurseForge `609977:5637783`）：`AE2 MEGA Things` 前置模组，引入无 63 种类型上限的 **`1k ~ 256k` ME DISK 驱动盘**；同步补齐其唯一缺失的创造标签汉化键（[overrides/kubejs/assets/ae2things/lang/zh_cn.json](overrides/kubejs/assets/ae2things/lang/zh_cn.json)）。
  - **AE2 MEGA Things `2.0.4`**（`AE2MEGAThings-1.21.1-2.0.4.jar`，CurseForge `1150075:6203833`）：将无类型限制 DISK 驱动盘拓展至 **`1M ~ 256M` 物品与流体 DISK 驱动盘**（`1k~256M` 全档位覆盖，零种类上限）。
- **同类物品四层统一审计**：经全包 300 模组比对，三款模组新增的均为专属存储元件/驱动盘、处理器与 MEGA 专属合金（`sky_steel` / `sky_bronze` / `sky_osmium`），**无任何重复作物/基础原料/金属**，无需改动四层统一脚本；三款模组中文翻译现已 **100% 完整覆盖**（MEGA Cells 134/134、AE2 MEGA Things 32/32、AE2 Things 12/12）。
- **8GB 实机验证**：ModMind 构建通过（**303 个 Mod**）；8GB 实机启动零报错，KubeJS `7/6/14` 脚本 0 报错 0 警告，`[UnboundUnify]`（220 组 2,660 项标签绑定、1,714 条配方统一）全绿，`RecipeManager.hadErrorsLoading() = false`，实机发放 `256M MEGA 物品存储元件`、`MEGA 散装物品存储元件`、`256k/256M 物品与流体 DISK 驱动盘` 及 `256M 巨型合成存储器` 贴图渲染正常。

---

## [0.4.27] - 2026-12-27

### 📖 新增「寂静装备目录（Silent Gear Catalog 1.2.4）」（全包迈入 300 Mod）
- **新增 Mod**：装入 [silentgearcatalog-1.2.4.jar](mods/silentgearcatalog-1.2.4.jar)（CurseForge `1686839:10104604`，已同步锁定至 [modmind.modpack.lock.json](modmind.modpack.lock.json) 与 [modmind.pack.json](modmind.pack.json)）。
  - 游戏内中文名为 **「寂静装备目录」**（`silentgearcatalog:catalog`），配方为 **1× 材料之书（`silentgear:material_book`）居中 + 四周 4× 金锭**，手持右键即可打开可视化检索界面。
  - 原生内置完整简体中文（52/52 条目 100% 汉化）与 JEI 联动：支持按部位、等阶、基础值/倍率/综合值、特性数量对全整合包所有寂静装备材料排序筛选，点击任意特性可一键反查所有带该特性的材料，左/右键图标直达 JEI 配方与用途。
- **同类物品四层统一审计**：经全量 JAR 核查，该 Mod 仅新增工具书 `silentgearcatalog:catalog`，**无任何重复原料/作物/金属**，无需改动四层统一脚本。
- **8GB 实机验证**：ModMind 构建通过（**300 个 Mod**）；8GB 实机启动零报错，KubeJS 7 启动 / 6 客户端 / 14 服务端脚本 0 报错 0 警告，`[UnboundUnify]`（220 组 2,660 项标签绑定、1,714 条配方统一）全绿，`RecipeManager.hadErrorsLoading() = false`，实机发放与图标渲染正常。

---

## [0.4.26] - 2026-12-27

### 🛗 全部 6 座太空巨构全面升级为「Create 6.0 全自动科幻机械电梯」（支持旧存档自动无损改造）
- **全巨构 8 条井道（双翼巨构含双对称井道）全面替换为 Create 6.0 电梯**（[StationCreateElevators.java](modules/unbound_mega/src/main/java/dev/modmind/unbound_mega/compat/create/StationCreateElevators.java)、[StationLayout.java](modules/unbound_mega/src/main/java/dev/modmind/unbound_mega/core/realm/StationLayout.java)、[OrbitalZoneBuilder.java](modules/unbound_mega/src/main/java/dev/modmind/unbound_mega/core/realm/OrbitalZoneBuilder.java)、[GlobalMegaState.java](modules/unbound_mega/src/main/java/dev/modmind/unbound_mega/core/state/GlobalMegaState.java)）：
  - **覆盖全部 6 类巨构**：
    - 双环苍穹星港（`1F~4F`：`星港中枢` / `内环科研` / `生态生活环` / `舰桥指挥穹顶`）
    - 戴森球高能聚能塔站（`1F~4F`：`生态水培中庭` / `船员白钢生活舱` / `聚能指挥舰桥` / `顶冠热能观察台`）
    - 虫洞裂隙加速钻井站（西/东**双对称井道**，`1F~3F`：`亚空间科研层` / `白钢船员生活舱` / `生态穹顶花园`）
    - 垂直尖锐型恒星汲能熔炉塔（**南北双面贯通自动玻璃移门**，`1F~4F`：`熔炉汲能中控` / `铸造大师白钢生活舱` / `全景水培生态层` / `尖顶装甲指挥舰桥`）
    - 炽红系多层地幔深钻站（西/东**双对称井道**，`1F~3F`：`地质钻探中控` / `白钢船员生活舱` / `生态穹顶植物园`）
    - 模块化轨道采集精炼港（`1F~4F`：`工业装卸大厅` / `矿石分拣精炼层` / `白钢船员生活层` / `360° 空管指挥塔`）
  - **零手动组装 · 落地即乘**：每条井道顶部内置装甲封装的 `create:elevator_pulley` + `64 RPM` 无水动力驱动，巨构建成后由服务端自动触发组装并平稳降落停靠于 `1F` 开门迎宾；轿厢采用纯 `linear_chassis` 无胶外露设计、自带 `create:framed_glass_door` 自动玻璃移门、海晶灯照明与 `create:contraption_controls` 滚轮选层器，每层门外配暗线石质呼梯按钮与青色发光楼层牌，且井道纳入站体防破坏保护。
  - **旧存档自动无损升级**：通过 `GlobalMegaState` 的 `createElevatorV1Slots` 迁移标记，玩家进入旧存档已建成的巨构时自动将原量子电梯原地升级为 Create 6.0 电梯；同时保留 `unbound_mega:quantum_elevator` 方块注册，确保零缺方块警告。
- **离线 + 8GB 实机终验**：`unbound_mega` 离线套件 `:phaseZeroTest`（含 7 套 Unbound 字体字形覆盖校验）与 `:wave5BTest`（无 Create 依赖隔离测试）全部通过；8GB 实机运行 `/ubmega complete_all`，全部 **11 组巨构井道**（9 座实例含双翼对称井道）均以 **`64.0 RPM`** 自动组装并自动停靠 `1F` 开门，实测按钮呼梯平稳上行，零报错。

---

## [0.4.25] - 2026-12-27

### 🏯 「江南环水园林府邸」V7 三大内饰深度精装 + 西翼厨房翻倍扩建 + 地下蓝图自动下沉与零掉落清障
- **Prefab 地下蓝图全自动下沉 & 静默清障引擎**（[PrefabUndergroundSupport.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/prefab/PrefabUndergroundSupport.java)、[PrefabClientAutoSinkHelper.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/prefab/PrefabClientAutoSinkHelper.java)、[PrefabAsyncBuildClearMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/PrefabAsyncBuildClearMixin.java)、[PrefabPreviewAutoSinkMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/PrefabPreviewAutoSinkMixin.java)、[ModMindEntry.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/ModMindEntry.java)）：
  - **自动下沉齐平地表**：右键 `player_unbound:jiangnan_grand_estate` 开启 3D 预览或 GUI 时，自动将建筑原点下沉 `45` 格（安全钳位于基岩上方），令 `1F` 庭院草坪与地表零落差齐平，无需手动按下降键。
  - **全包围盒静默预清空（含水/岩浆/方块实体）**：在 `AsyncBuildManager.startTask` 放置前，按玩家实际旋转朝向精确计算 `63×64×55` 世界包围盒，以静默模式移除范围内所有岩石、泥土、树木、水、岩浆、含水方块及方块实体（跳过基岩），彻底解决 Prefab 跳过空气格导致地下四层被原地形/水/岩浆灌满的顽疾。
  - **零残留掉落物清扫**：通过 `ServerTickEvent.Post` 挂载 80 tick 延迟掉落清扫窗口，覆盖异步建造及下一 tick 的 `triggerRedstoneUpdate` 邻居更新，确保放置完毕后范围内残留掉落物严格为 **0**。
- **「江南环水园林府邸」V7 精装终稿（直连 VoxelDesk 建筑工坊重装）**（[jiangnan_grand_estate.nbt](overrides/prefab-extension/jiangnan_grand_estate.nbt)、[jiangnan_grand_estate.png](overrides/prefab-extension/jiangnan_grand_estate.png)、[player_unbound_jiangnan_grand_estate_blueprint.js](overrides/kubejs/startup_scripts/player_unbound_jiangnan_grand_estate_blueprint.js)）：
  - **主府观景大厅**：彻底移除青/白/灰杂色地毯、黄色竖条纹 `unbound:thread_curtain`、蓝黄带釉陶瓦壁画及粗框格子窗，全面升级为统一温暖实木地板（`meadow:reclaimed_pine_planks`）、**无边框通透全景落地玻璃**（`minecraft:light_gray_stained_glass_pane`，配 Continuity CTM 融边）、沉稳深棕围合沙发与扎实落地深橡木茶几。
  - **主府大卧与茶室**：彻底移除刺眼白地毯与黄色线帘，升级为温润胡桃木实木地板（`bountifulfares:walnut_planks`）、三张并排原版白床配深橡木护墙板与对称床头暖灯、扎实落地中式八仙茶桌（`kaleidoscope_cookery:eight_immortals_table`）配四把深橡木椅、无边框落地窗与高悬中式油灯。
  - **西翼中式大厨房翻倍扩建（`110 → 224` 格）**：全面扩宽加长并拆除压抑平吊顶、挑空露出高耸深橡木人字坡顶梁架；地面 100% 换装温暖实木地板（`candlelight:floorboard`）；**彻底删除全部粘土色 `cookingforblockheads:counter` / `cabinet`**，全线替换为深橡木与云杉木厨柜/半高吊柜/青砖水槽/红砖排烟罩与四座点火炉灶（汤锅、大炒锅、炖锅、蒸笼），搭配 9 组 `kaleidoscope_cookery:kitchenware_racks` 厨具挂架、宽敞无遮挡中央满汉全席长岛台及超大无边框樱花荷塘观景窗。
  - **睡莲后置防脱落**：优化 NBT 方块序列为 `非水方块 → 水方块 → 睡莲/王莲`，并移除会引发 `BlockAttachedEntity` 警告的展示框实体。
- **8GB 实机地下埋放终验**：在实心岩石 + 36,518 格水/岩浆 + 含钻石箱子的模拟地层上直接右键蓝图，`Auto-sunk 3D preview Y=64→19` 自动齐平地表，`Pre-cleared 155,926 blocks (fluids=36,518)` 全静默清障，异步建完 `54,968/54,968` 格，延迟清扫 `totalRemoved=34` 后实测 `PASS_ZERO_STRAY_ITEMS`（0 掉落物）、B1~B4 残留岩土/水/岩浆全为 **0**、0 实体报错、Create 6.0 五层电梯稳定保持 `32.0 RPM`（`128/256 SU`）。

---

## [0.4.24] - 2026-12-27

### 🏯 新增商店限定自定义住宅蓝图「江南环水园林府邸（五层·含 Create 6.0 机械电梯）」
- **原生全模组自定义蓝图（V6 终稿）**（[jiangnan_grand_estate.nbt](overrides/prefab-extension/jiangnan_grand_estate.nbt)、[jiangnan_grand_estate.txt](overrides/prefab-extension/jiangnan_grand_estate.txt)、[jiangnan_grand_estate.png](overrides/prefab-extension/jiangnan_grand_estate.png)）：
  - 整体尺寸 **`63 × 64 × 55`**（`DataVersion = 3955`，`54,717` 非空气方块 + `134,031` 显式空气格，`188` 种方块 ID 覆盖 **14 个模组命名空间 + 原版**，`28` 个方块实体与 `14` 只牧场动物实体，VoxelDesk 建筑工坊直连建模与多轮高清审图迭代）。
  - **地上江南环水园林府邸（`1F`，`Y=44..63`）**：宋韵重檐黛瓦双坡顶主府（西厅安缦/苏州柏悦观景大客厅配真实 `refurbished_furniture` 沙发茶几与 `unbound:thread_curtain` 落地纱帘、东厅露明人字木梁主卧与茶室配米白纱幔四柱床）、中央荷花锦鲤湖/九曲桥/六角湖心茶亭/西北假山瀑布/樱花垂柳竹林、西翼满汉全席模组大厨房（`kaleidoscope_cookery` / `farmersdelight` / `cookingforblockheads` 全套炉灶/炒锅/汤锅/蒸笼/厨具架/辣椒串/水槽/双层冰箱/中岛）、东翼生态牧场与青石屠宰备料亭（温润松木禽舍、荷叶鸭塘、牛羊棚干草垛与 `butchercraft` 备料设备）。
  - **地下四层超大科技与扩建平层（`B1`~`B4`，每层约 `55 × 45`，层高 `8~9` 格，方案 A 精装架构）**：
    - `B1` 新中式 AE2 数字仓储与抽屉墙中枢（`ae2` 陨石砖与发光线缆地沟、中央留空 ME 核心基座、东墙 36 个起步 `functionalstorage` 橡木抽屉 + 2 控制器）；
    - `B2` Create 机械动力重工与蒸汽能源大平层（工业铁/黄铜/安山/铜机壳柱网、架空铜管廊、地下传动地沟）；
    - `B3` & `B4` 两层 100% 无柱超大自由扩建大平层 + 四角贯穿玻璃管线竖井 + 隐蔽北侧 44 级应急步梯。
  - **100% 合规 Create 6.0 五层直达机械电梯**：
    - 采用零 `Super Glue` 实体依赖的 `create:linear_chassis` 纯方块 `3×3×5` 轿厢（内置 `contraption_controls`、单水平 `redstone_contact`、`framed_glass_door` 自动滑门）、五层垂直对齐 `elevator_contact`、零凸起墙内 7 格呼梯红石暗线、居中发光楼层牌，以及主府屋顶内六面全密封 `create:andesite_encased_shaft` 穿墙防水水车自驱动 `32 RPM` 滑轮机房；
    - NBT 严格采用**非水方块 `Y→Z→X` 底向上排序 + 全部 706 格水方块末置 + `Y=42` 水面下方全实心封底**，彻底杜绝 Prefab 异步建造漏水。
- **锁定蓝图物品与商行独家上架**（[player_unbound_jiangnan_grand_estate_blueprint.js](overrides/kubejs/startup_scripts/player_unbound_jiangnan_grand_estate_blueprint.js)、[unbound_shop_seed.js](overrides/kubejs/server_scripts/unbound_shop_seed.js) 目录版本升至 `v7_jiangnan_grand_estate_blueprint_20261227`，同步预置 `overrides/ldlib2/assets/viscript_shop/shop/unbound_market.shop`，全商行 1,330 → **1,331 件商品**）：
  - 注册商店限定蓝图物品 `player_unbound:jiangnan_grand_estate`（独立 64×64 像素卷轴图标、`locked: 1b`、无合成配方），上架至无垠星际商行「**⑥ 奇趣与装修**」首位（定价 **`8,800 银币`**）。
- **8GB 实机验证**：KubeJS 7 启动 / 6 客户端 / 14 服务端脚本 0 报错 0 警告，`RecipeManager.hadErrorsLoading() = false`，`[UnboundUnify]` 全绿；实机右键蓝图 3D 预览并执行 Prefab 异步建造（`placed=54717/54717`，`errors=0`，`911ms`），B1 渗水检测严格为 **0 格**，并完成 Create 6.0 五层电梯 `32.0 RPM` 组装、五层按钮呼梯（`1F ↔ B1 ↔ B2 ↔ B3 ↔ B4`）及生存模式实乘直达 `B4` 验证。

---

## [0.4.23] - 2026-12-26

### ✨ 新增 18 种 ME 无限元件 + 商行上架钻石与 5 种基础机壳 + ParCool 指南书全汉化 + Silent Gear 特性全汉化
- **18 种自定义 ME 无限元件**（[startup_scripts/unbound_infinity_cells.js](overrides/kubejs/startup_scripts/unbound_infinity_cells.js)、[server_scripts/unbound_infinity_cells.js](overrides/kubejs/server_scripts/unbound_infinity_cells.js)）：
  - 基于 `ExtendedAE` 原生 `extendedae:custom_infinity_cell` 注册，覆盖 **方块制造机（CobbleGen Galore）其余全部 16 种有效产出**（石头、深板岩圆石、花岗岩、闪长岩、安山岩、凝灰岩、玄武岩、下界岩、黑曜石、AE2 陨石粉、机械动力皓蓝石/绯红岩/石灰岩/赭金砂/熔渣/辉绿岩）以及 **ME 无限熔岩元件**、**ME 无限泥土元件**（与原版无限水/无限圆石合共 20 种）。
  - 为全部 18 种元件制作独立 16×16 像素图标（复刻 ExtendedAE 原生壳体与绿色 LED，按各方块/流体色系配色），并配置对称无冲突的 AE2 合成配方（石英玻璃 + 16k 存储组件 + 钻石 + 目标原料/任意方块制造机）。
- **无垠星际商行扩充**（[unbound_shop_seed.js](overrides/kubejs/server_scripts/unbound_shop_seed.js) 目录版本升至 `v6_diamond_and_infinity_cells_20261226`，同步预置 `overrides/ldlib2/assets/viscript_shop/shop/unbound_market.shop`，全商行 1,324 → **1,330 件商品**）：
  - 在「**② 机械与物流**」新增 **钻石** ×4（240 银币）与机械动力全系 **5 种常用工业机壳**（安山机壳 ×16/80、铜机壳 ×16/75、黄铜机壳 ×16/180、列车机壳 ×8/160、锌机壳 ×16/100）。
- **ParCool 跑酷指南书 100% 全汉化**：
  - 完整汉化 `ParCool 4.0.2.0` 全部 **34 篇 Markdown 指南文档**（`overrides/kubejs/assets/parcool/parcool_guide/zh_cn/`，含新手教程、耐力、技能树、滑索、抓钩、药水、装备与全部 24 个跑酷动作说明，并顺带修复原版文档中的个别断链），同时补齐完整 184 条简体中文界面/目录/词条包（[parcool/lang/zh_cn.json](overrides/kubejs/assets/parcool/lang/zh_cn.json)）。
- **Silent Gear 寂静装备特性全汉化与按键引导**：
  - 在 [unbound_zh_patch/lang/zh_cn.json](overrides/kubejs/assets/unbound_zh_patch/lang/zh_cn.json) 补齐 Silent Gear 4.2.6 漏翻的 **62 条特性名称与详细作用说明**（含壁垒、防火、时运、淘金客、贪婪、猫眼夜视、自愈、锋锐、坚固、淬毒、虚空庇护、广域、风爆等 31 个特性），并将特性栏标题优化为 `特性 <按Shift查看效果>`（成品按 `Shift`、材料按 `Ctrl+Shift` 即可直接查看每个特性的中文效果说明）。
- **8GB 实机验证**：KubeJS 6 启动 / 6 客户端 / 14 服务端脚本全部 0 报错 0 警告，`RecipeManager.hadErrorsLoading() = false`，`[UnboundUnify]` 全绿；实机验证 ME 无限元件图标/名称渲染以及商行 `② 机械与物流` 新增钻石与 5 种机壳均正常。

---

## [0.4.22] - 2026-12-26

### ⚙️ 新增 Create: Additional Logistics（机械动力：额外物流），并将柔性惰性传动杆等核心组件上架无垠星际商行
- **新增模组**：安装 **`Create: Additional Logistics`**（`createadditionallogistics-1.21.1-1.4.5.jar`，Modrinth `CZaz7aje`，整合包 Mod 总数 298 → **299**），为机械动力 6.0 补强低开销惰性传动杆/齿轮、全向柔性惰性传动杆、打包机加速器、包裹编辑器、收银机与高/短坐垫等高级物流组件。
- **同类物品四层审计与兼容**：
  - **四层去重**：全部物品均为机械动力 6.0 专属功能性物流/惰性传动组件，零重复基础原料/作物/金属，无需合并或隐藏 JEI；保留全部原版合成配方与商店直购并存。
  - **中文化与 CarryOn 防护**：补齐模组内 1 条缺失配置译名至 [zh_cn.json](overrides/kubejs/assets/unbound_zh_patch/lang/zh_cn.json)（实现 202/202 100% 汉化），并将 `createadditionallogistics:*`（含 `custom_seat` 坐垫实体）补充至 [carryon-common.toml](overrides/config/carryon-common.toml) 的 `forbiddenEntities` 与 `forbiddenStacking` 黑名单。
- **商店上架**（[unbound_shop_seed.js](overrides/kubejs/server_scripts/unbound_shop_seed.js) 目录版本升至 `v5_create_additional_logistics_20261226`，同步预置 `overrides/ldlib2/assets/viscript_shop/shop/unbound_market.shop`）：
  - 在「**② 机械与物流**」新增 10 种核心部件（全商行 1,314 → **1,324 件商品**）：**柔性惰性传动杆** ×8（130 银币）、**惰性传动杆** ×32（45 银币）、**惰性齿轮** ×16（50 银币）、**惰性大齿轮** ×16（65 银币）、**打包机加速器** ×1（220 银币）、**包裹编辑器** ×2（130 银币）、**收银机** ×1（210 银币）、**账本** ×2（45 银币）、**白色短坐垫** ×4（45 银币）、**白色高坐垫** ×4（45 银币）。
- **8GB 实机验证**：299 个 Mod 正常载入世界，`RecipeManager.hadErrorsLoading() = false`（26,737 条配方），`[UnboundUnify]`（220 组/1,714 配方）与 KubeJS 全绿，实机打开无垠星际商行「② 机械与物流」搜索验证「柔性惰性传动杆（130 银币 → ×8）」正常渲染与交易。

---

## [0.4.21] - 2026-12-26

### 🛠️ 全包 298 个 Mod 实体全量审计：补齐 CarryOn 载具/船只/矿车/傀儡/遗体/座椅防冲突黑名单
- **全量审计**：扫描全包全部 298 个 Mod 注册的实体类型，找出除 `automobility` 外所有存在 `Shift + 右键` 交互冲突或误抱起隐患的非家畜实体，并统一补充至 [carryon-common.toml](overrides/config/carryon-common.toml) 的 `forbiddenEntities` 与 `forbiddenStacking`（完整保留普通家畜、村民、箱子与刷怪笼的正常抱起功能）：
  - **船只/运输船/矿车与农机推车**：原版船/运输船/全系矿车、`farm_and_charm:*`（箱子推车/补给推车/犁车/播种车）、`beachparty`/`blueprint`/`vinery`/`meadow`/`muffins_ovenapi`/`immortalers_delight`/`supplementaries` 各模组船与运输船、`lootr:*`（战利品矿车/展示框）、`tacz:*`（标靶车）。
  - **重型载具与机械实体**：`createbigcannons:*`（火炮炮架/移动炮台）、`create_biotech:ghast_hot_air_balloon`（恶魂热气球）、`create_factory_logistics:*`、`protection_pixel:*`（护甲挂架/隼式无人机）、`lrtactical:*`、`unbound_mega:*`。
  - **高风险功能实体与 Boss**：`modulargolems:*`（傀儡 Shift+右键开装备栏）、`pocketbosses:*`（口袋首领宠物）、`corpse:*`（玩家死亡遗体，防蹲下舔包误抱）、`gateways:*`（永恒之门）、`exposure:*`（相机支架/相框）、`refurbished_furniture:*`/`interiors:*`/`kaleidoscope_tavern:sit`/`kaleidoscope_cookery:scarecrow`/`bakeries:cushion`/`youkaishomecoming:dining_chair`（座椅/坐垫/稻草人），以及 `cataclysm:*`/`bosses_of_mass_destruction:*`/`block_factorys_bosses:*`/`mowziesmobs:*`/`simplyswords:*`。
- **8GB 实机验证**：`carryon-common.toml` 零配置警告/零报错正常加载进世界，`[UnboundUnify]` 与 KubeJS 全绿。

---

## [0.4.20] - 2026-12-26

### 🛠️ 修复 CarryOn 与 Automobility 机动车（及其他载具模组）Shift+右键冲突
- **根因定位**：CarryOn 的 `forbiddenEntities`（禁止抱起实体黑名单）中未包含 `automobility:*`，导致玩家空手 **Shift + 右键** 机动车（意图打开箱子/工作台等车尾附件）时，CarryOn 截胡触发抱起实体并施加缓慢（Slowness）效果引起 FOV 视角缩小，同时吞掉了 Automobility 原本的开箱交互。
- **修复**（[carryon-common.toml](overrides/config/carryon-common.toml)）：将 `automobility:*`、`immersive_aircraft:*`、`man_of_many_planes:*`、`superbwarfare:*`、`unbound:*`、`railways:*` 加入 CarryOn 的 `forbiddenEntities` 与 `forbiddenStacking` 黑名单，彻底防止误抱起载具或拦截载具交互。
- **8GB 实机验证**：`carryon-common.toml` 零报错加载，实机测试带箱子车尾附件的 `automobility:automobile` 交互正常（车外 Shift+右键 与 车内按 `E` 均可正常打开箱子，不再触发 CarryOn 缓慢/视角缩小）。

---

## [0.4.19] - 2026-12-26

### 🛠️ 安装 AE2 JEI Integration，恢复 AE2 全系机器在 JEI 中的配方显示（与商店并存）
- **根因定位**：整合包从未删除过任何 AE2 配方；但在 MC 1.21.1 的 AE2 19.2.x 中，上游移除了内置 JEI 集成（仅自带 REI/EMI 模块），拆分为独立联动模组 `AE2 JEI Integration`。未安装该桥接模组时，JEI 无法展示 AE2 充能器（如指南针充能得陨石罗盘）、压印器、世界转化、物质聚合器、熵变仪等机器配方页签，导致查询时只看得到商店交易页签。
- **修复**：
  - 安装 **`AE2 JEI Integration`**（`ae2jeiintegration-1.2.1.jar`，CurseForge `1074338`，零新增物品/方块/配方，纯 JEI 桥接模组；整合包 Mod 总数 297 → **298**），完整恢复 AE2 的 `Charger`（充能器）、`Inscriber`（压印器）、`Transform`（世界转化）、`Certus Growth`（赛特斯石英生长）、`Attunement`（P2P 调谐）、`Condenser`（物质聚合器）与 `Entropy Manipulator`（熵变仪）共 7 个 JEI 配方页签。
  - **8GB 实机截图验收**：实机在 JEI 查询 `ae2:meteorite_compass`，确认同时展示「充能器（指南针 → 陨石罗盘）」与「商店交易」双页签，零日志报错。

---

## [0.4.18] - 2026-12-26

### 🛠️ 彻底修复无垠星际商行目录在旧存档中未同步刷新（缺少工业平台）的问题
- **根因定位**：此前 `unbound_shop_seed.js` 在 KubeJS 7 Rhino 引擎中链式调用 `server.getServerDirectory().resolve('ldlib2')...` 时路径解析异常，实际把新版 `unbound_market.shop` 写到了游戏根目录而非 ViScriptShop 真正读取的 `ldlib2/assets/viscript_shop/shop/unbound_market.shop`，导致游戏内（尤其旧存档）仍沿用 `v3` 旧版商店目录。
- **修复**：
  - 在 `unbound_integration` 新增纯 Java 路径桥接类 [UnboundShopSyncHelper.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/compat/UnboundShopSyncHelper.java)，直接通过 ViScriptShop 的 `Shop.FORMAT.functionDirectory()`（回退 `LDLib2.getAssetsDir()/viscript_shop/shop`）原子写入 `unbound_market.shop` 与版本标记，并清理游戏根目录残留旧文件。
  - 更新 [unbound_shop_seed.js](overrides/kubejs/server_scripts/unbound_shop_seed.js)（目录版本升至 `v4_industrial_platform_20261226`）：先清 `ShopHelper` 磁盘缓存再刷新旧存档 `ShopSavedData` 并直接写入最新 `ShopInfo`（100% 保留玩家原有货币余额）；同时将「工业平台」「平台建造站」「填充调节器」「流体池」置顶至「**② 机械与物流**」第 1~4 位，无需翻页即可直接购买。
  - 同步更新预置文件 `overrides/ldlib2/assets/viscript_shop/shop/unbound_market.shop` 与 `unbound_market.version`。
- **8GB 实机界面验收**：从旧版 `v3` 预置文件启动进入世界后确认自动覆盖写入 `ldlib2/assets/viscript_shop/shop/unbound_market.shop`（1,314 件商品），实机打开商行并点击「② 机械与物流」，截图确认前 4 项直接显示工业平台（180）、平台建造站（320）、填充调节器（80）与流体池（240）。

---

## [0.4.17] - 2026-12-25

### 🛒 [IP] 工业平台全系改为无垠星际商行限定商品，关闭工作台合成配方
- **禁用合成配方**（[unbound_industry.js](overrides/kubejs/server_scripts/unbound_industry.js)）：移除 `industrial_platform` 全部 4 条工作台合成配方（`platform`、`platform_builder`、`fill_adjuster`、`pool2`）。
- **上架无垠星际商行**（[unbound_shop_seed.js](overrides/kubejs/server_scripts/unbound_shop_seed.js)）：目录版本升至 `v4_industrial_platform_20261225`（6 分类、**1,314 件商品**，老存档自动刷新并保留余额），在「**② 机械与物流**」新增全系 4 件商品：
  - `工业平台`（`industrial_platform:industrial_platform` ×1）：**180 银币**
  - `平台建造站`（`industrial_platform:platform_builder` ×1）：**320 银币**
  - `填充调节器`（`industrial_platform:fill_adjuster` ×1）：**80 银币**
  - `流体池`（`industrial_platform:fluid_pool` ×1）：**240 银币**
- **客户端提示**（[unbound_industrial_platform_tooltip.js](overrides/kubejs/client_scripts/unbound_industrial_platform_tooltip.js)）：为 4 件商品补充「商店限定 · 请在无垠星际商行『② 机械与物流』购买」悬停提示（带 `Item.exists` 守卫）。
- **8GB 实机验证**：4 条原合成配方全部返回 `Unknown recipe`，商店目录精准生成 1,314 件商品并可正常打开界面，KubeJS 客户端（6/6）与服务端（0 failed recipes）零报错。

---

## [0.4.16] - 2026-12-25

### ✨ 新增 [IP] 工业平台（Industrial Platform），一键区块对齐快速铺设基地
- **新增 Mod**：安装 `Industrial Platform`（`Industrial Platform-1.21.1-2.0.1.jar`，CurseForge `1350900`，零前置依赖，双端；整合包 Mod 总数 296 → **297**）。
- **核心功能**：
  - **工业平台（`industrial_platform:industrial_platform`）**：支持 `1×1 区块`（轻型）与 `3×3 区块`（重型）尺寸，提供工业风与棋盘格样式；潜行空手右键可打开搭建界面，自由设置上下填充格数与材料，一键整平并铺设基地地基。
  - **平台建造站（`industrial_platform:platform_builder`）**：支持自定义平台尺寸/样式/材料，并支持读取 `schematics/platform` 目录下的 `.nbt` 蓝图结构。
  - **填充调节器（`industrial_platform:fill_adjuster`）**：手持靠近平台可显示区块边界预览，潜行+滚轮快速调节上下填充高度。
  - **流体池（`industrial_platform:fluid_pool`）**：与机械动力（Create）联动，自动展开大型流体池结构。
- **四层同类物品统一审计**：全量扫描该 Mod 注册的 4 项方块/工具与全部配方/标签，均为独立功能方块/工具，零重复原料/作物/食材，自带完整简体中文 `zh_cn.json` 与 `#c:stone`/`#c:deepslate` 标签。
- **8GB 实机验证**：3 种功能方块与填充调节器实机放置、渲染与 Jade 信息提示正常，4 条配方全部可解锁，`[UnboundUnify]`（220 组 / 2660 绑定 / 1714 条配方）与 KubeJS 零报错。

---

## [0.4.15] - 2026-12-25

### 🛠️ 放宽机械动力软管滑轮无限流体池判定阈值至 2×2（4 格）
- **配置调整**（[create-server.toml](overrides/config/create-server.toml)）：将机械动力（Create）`[fluids]` 段的 `hosePulleyBlockThreshold` 从默认 `10000` 调整为 **`4`**（保留 `bottomlessFluidMode = "ALLOW_BY_TAG"`，即仅允许 `#create:bottomless/allow` 标签内的水与岩浆触发无限源）。
- **效果**：在主世界或任意维度挖一个 **2×2×1（4 格）** 的岩浆源池并下放软管滑轮，即可直接触发无限熔岩池判定（无需再跨维度抽下界岩浆海或挖掘万格大坑），新旧存档均自动生效。
- **8GB 实机验证**：在严格的 2×2×1（4 格）岩浆池上方测试软管滑轮 + 动力泵 + 流体储罐，确认软管滑轮触发 `Infinite: 1b`，储罐实测持续抽入 4,784+ mB（连同内部缓存超 6,500 mB）岩浆且池内 4 格岩浆源完整保留。

---

## [0.4.14] - 2026-12-25

### 🛠️ 移除动力冲压机「铁板 → 蒙皮板」二次冲压配方，避免压制铁板被误压
- **问题**：此前 [unbound_industry.js](overrides/kubejs/server_scripts/unbound_industry.js) 额外注册了 `unbound:industry/hull_press`（`1× create:iron_sheet → 2× unbound:hull_plate`），导致玩家在置物台或地面使用动力冲压机压制铁锭时，刚成型的铁板会立即被连续冲压成蒙皮板。
- **修复**：
  - 从 [unbound_industry.js](overrides/kubejs/server_scripts/unbound_industry.js) 移除 `unbound:industry/hull_press` 二次冲压配方，保留 Unbound 原版工作台配方（`3 铁锭 → 4 蒙皮板`）。
  - 8GB 实机验证确认：置物台上 2 个铁锭经动力冲压机压成 2 个铁板（`create:iron_sheet`）后冲压机立即停机（`Running: 0b`），不再继续二次冲压；原版 `unbound:hull_plate` 配方正常保留，KubeJS 0 失败配方。

---

## [0.4.13] - 2026-12-25

### 🛠️ 修复戴森立方计划（Dyson Cube Project）电磁轨道弹射器发射结构梁/太阳帆时缺乏蓄能与发射动画的问题
- **根因定位（上游 3 处叠加问题）**：
  1. **蓄能进度未同步至客户端**：`EMRailEjectorBlockEntity` 构造器中先后调用了两次 `.setOnTickWork(...)`，后一次耗电回调覆盖了前一次的 `syncObject(progressBarComponent)`，导致客户端 `progress` 始终为 `0`，既无法渲染蓄能电弧，也不会触发发射音效。
  2. **自定义核心着色器与 Iris 光影不兼容 + 图元错误**：原版渲染器把 2 顶点线段直接写入 `VertexFormat.Mode.QUADS` 且依赖自定义核心着色器（`DCPShaders.RAIL_ELECTRIC` / `RAIL_BEAM`），在开启 Iris 光影（Complementary / Photon / Solas / Bliss）时自定义着色器无法生效，导致蓄能电弧、炮口冲击环与升空光束不可见；同时弹丸每 Tick 移动 35.7 格瞬间出屏。
  3. **渲染包围盒过小导致视锥剔除**：原 `getRenderBoundingBox` 仅为 3×3×3 底座范围，抬头看天空光束时整个渲染器会被直接剔除。
- **修复**（`unbound_integration`）：
  - 新增 [DysonRailEjectorSyncMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/DysonRailEjectorSyncMixin.java) 与 [DysonRailEjectorCompatHelper.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/compat/DysonRailEjectorCompatHelper.java)：在 `onTickWork` 与 `serverTick` 稳定同步蓄能进度及炮管俯仰/偏航角，恢复蓄能电弧与发射音效。
  - 新增 [DysonRailEjectorRenderMixin.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/mixin/DysonRailEjectorRenderMixin.java) 与 [DysonRailEjectorRenderHelper.java](modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/client/DysonRailEjectorRenderHelper.java)：改用兼容 Iris 光影与原版/Sodium 的 `RenderType.lightning()` 规范四顶点双面面片渲染炮管蓄能等离子电弧、180 格冲天激光束、5 道扩散冲击波环及平滑加速升空的结构梁弹丸与彗尾；并将渲染包围盒扩展至 `200` 格彻底消除视锥剔除。
  - 8GB 实机投喂结构梁（`dysoncubeproject:beam`）逐帧录屏验证确认：蓄能电弧、冲天双层光束、炮口冲击环与发射弹丸全部清晰可见，零日志报错。

---

## [0.4.12] - 2026-12-25

### ✨ 新增 Colorful Hearts（彩色叠层血条），彻底解决高血量多排心形遮挡画面问题
- **新增 Mod**：安装 `Colorful Hearts`（`colorfulhearts-neoforge-1.21.1-10.5.9.jar`，Modrinth `wQfMUdZT`，零前置依赖，纯客户端 HUD 渲染，零新增物品/方块/配方；整合包 Mod 总数 295 → **296**）。
- **效果**：搭配不设血量上限的「生活调味料：胡萝卜版」，无论玩家通过美食积累多少排生命上限，HUD 均始终压缩为**单排彩色叠层心形**（按颜色层递进区分排数），不再向上堆叠遮挡视野。
- **8GB 实机验证**：在 154 HP（77 颗心 / 原版 8 排）+ 全套钻石护甲生存状态下验证确认：血条干净压缩为单排彩色叠层心形，与已装的 `Detail Armor Bar` 护甲条及 `AppleSkin` 饱食度显示完美共存无错位；`[UnboundUnify]` 与全部 13 个 KubeJS 脚本零报错。

---

## [0.4.11] - 2026-12-25

### 🛠️ 彻底修复 500+ 道森罗炒锅配方原料全部被重复为第 1 格食材的 Rhino 引擎 Bug
- **根因**：KubeJS 7 的 Rhino JS 引擎中，在 `for` 循环体内声明 `const s = ...` 会被提升为函数作用域的只读常量——导致第 1 次迭代绑定 `ingredients[0]` 后，后续所有迭代的赋值均被静默忽略，使 `unbound_wok_bridge.js`（428 道全包炒锅桥接配方）与 `unbound_chinese_wok_80.js`（80 道中华八大菜系炒锅配方）全部退化为「全槽位重复第 1 格原料」（如「安徽牛肉板面」与「日冕牛肉板面」双双变成 5×手工宽板面并互相冲突，「担担面」变成 5×生面条）。
- **修复**：
  - 将 [unbound_chinese_wok_80.js](overrides/kubejs/server_scripts/unbound_chinese_wok_80.js) 与 [unbound_wok_bridge.js](overrides/kubejs/server_scripts/unbound_wok_bridge.js) 循环内变量改为 `var`，并全量审计确认全包所有 KubeJS 脚本不再存在循环内 `const` 隐患。
  - 同步修正 [unbound_cuisinedelight_wok.js](overrides/kubejs/server_scripts/unbound_cuisinedelight_wok.js) 中的翻炒次数字段名（`stir_fry_min_count` → `stir_fry_count`）。
  - 清理 `unbound_wok_bridge.js` 中误桥接至炒锅的 13 个非食物装饰/家电项（冰箱、鞭炮、春联、白羊毛等，原合成方式不受影响），并补全海鲜味噌汤（生鱼 + 干海带 + 生菜）与河豚汤（河豚 + 生菜）汤底原料以消除二者之间的最后 1 处配方冲突。
  - 8GB 实机 `/reload` 热重载验证确认：零 KubeJS 报错、零失败配方；JEI 中「安徽牛肉板面」「日冕牛肉板面」「担担面」均完整恢复 5 种正确差异化食材。

---

## [0.4.10] - 2026-12-25

### 🛠️ 修复 Cuisine Delight 煎锅菜肴被吞掉「不可食用 / 炒糊 / 品质 / 份数」Tooltip 问题
- **根因**：`CuisineDelightFoodHelper` 中此前将煎锅菜肴数据组件 ID 误写为 `cuisinedelight:cooked_food_data`（实际注册名为 `cuisinedelight:cooked`），导致 `hasCookedFoodData(stack)` 对煎锅正常/炒糊菜肴也恒返回 `false`，进而让 `CuisineDelightFoodMixin.appendHoverText` 误取消原版 Tooltip 显示，隐藏了 `不可食用`、`食材 XXX 炒糊了`、`品质`、`份数` 等关键信息。
- **修复**（`modules/unbound_integration/src/main/java/dev/modmind/unbound_integration/compat/CuisineDelightFoodHelper.java`）：
  - 将 `COOKED_DATA_ID` 修正为 `cuisinedelight:cooked`。
  - 8GB 实机煎锅烧糊「炒意面」验证确认：煎锅炒糊菜肴完整恢复红色「不可食用」与 Shift 食材焦糊详情；森罗炒锅烹制的无组件菜肴依旧保留「✦ 炒锅烹制 · 可直接食用」且可正常食用。

---

## [0.4.9] - 2026-12-25

### 🛠️ 修复老存档打开商店仍显示旧版商品目录问题
- **根因**：`ViScriptShop` 会在每个世界存档内持久化缓存一份 `ShopSavedData`（`shopInfoMap`）。玩家此前已打开过商店的老存档，即便磁盘上的 `ldlib2/assets/viscript_shop/shop/unbound_market.shop` 已升级为 1,310 件商品的 `v3` 目录，游戏仍会优先读取存档里的旧版 `v2` 缓存。
- **修复**（`overrides/kubejs/server_scripts/unbound_shop_seed.js`）：
  - 在世界加载（`ServerEvents.loaded`）与玩家首次进服时，自动调用 `ShopSavedData.resetShopInfo` 与 `ViScriptShopServerUtil.reloadOpenShop('unbound_market')` 清理存档内的旧版商店目录缓存，并同步重置切档标记（完全保留玩家角色货币余额）。
  - 8GB 实机验证确认冷启动正常输出 `[UnboundMarket] Refreshed world ShopSavedData for unbound_market` 与 `Generated v3_full_catalog_20261225 unbound_market.shop (6 categories, 1310 items)`，全部 KubeJS 脚本零报错零警告。

---

## [0.4.8] - 2026-12-25

### 🛠️ 全包 1,434 条深度汉化补全、AE2 通用压印模板、商店四大分类全面扩容至 1,310 件商品
- **彻底修复厨锅配方书及全包 295 Mod 英文词条问题**（`overrides/resourcepacks/Unbound_ZH_CN_Complete.zip` + `overrides/kubejs/assets/unbound_zh_patch/lang/zh_cn.json` + `overrides/options.txt`）：
  - **根因**：`minersdelight`（如 `Bat Rolls`）、`createcafe`（198 条）、`muffins_thaidelight`（136 条）、`expandeddelight`（103 条）、`displaydelight`（88 条）、`hybrid_aquatic`（208 条）、`silentgear`（167 条）、`framedblocks`（156 条）等 Mod 在 1.21.1 版本缺失 `zh_cn.json` 或在 `zh_cn.json` 内残留英文原词，且汉化资源包未覆盖。
  - **修复**：全量翻译全部 **1,434 条** 缺失及仍为英文的物品/方块词条（涵盖所有烹饪/饮食/海洋/装备/建筑 Mod），打包为最高优先级资源包 `Unbound_ZH_CN_Complete.zip` 并在 `options.txt` 默认启用，同时写入 KubeJS 兜底语言包（即便重置配置也能保留全部缺失词条中文）。
- **新增可用「AE2 通用压印模板」（`kubejs:universal_press`）**（`unbound_universal_press.js` + `universal_press.png` + `unbound_industry.js`）：
  - 自绘 16×16 AE2 风格四象限电路压印模板图标，支持在 AE2 压印器 / ExtendedAE 扩展压印器中直接压印逻辑、运算、工程、硅板及 ExtendedAE 并行全部 5 种电路（亦支持 4 块基础模板 + 铁块合成或直接从商店购买）。
- **商店「无垠星际商行」全面扩容至 6 大类 · `1,310` 件商品**（`unbound_shop_seed.js` + 同步更新预烘焙 `overrides/ldlib2/assets/viscript_shop/shop/unbound_market.shop` 并修复动态写入路径与版本自动升级校验）：
  - **① 农牧与烹饪**：上架全包所有可种植作物基本种子/种苗（全部使用统一标准项）、原版与全包树木/果树树苗、全套厨具（农夫/森罗/烹饪乐事/懒人厨房/酿酒/烘焙/屠宰/茶饮/异域厨具）及 34 种基础牧场与可爱生物刷怪蛋。
  - **② 机械与物流**：上架除下界合金外的原版全系金属锭（铁/铜/金）与机械动力/工业金属锭（安山合金/锌/黄铜/钢/青铜/铅）、Functional Storage 普通抽屉/流体抽屉/压缩抽屉/全系升级与工具、机械动力 6.0 高级物流全家桶（打包机/重打包机/青蛙港/链式传动/仓库管理员/工厂仪表/邮件箱/纸箱等），以及 Create / Pipez / Tom's Simple Storage / Building Gadgets 2 / Sophisticated Storage & Backpacks / Create Additions 全套入门高频工具与设备。
  - **③ 能源与网络**：专注 AE2 快速起步——4 种基础压印模板 + **通用压印模板** + 并行压印模板、全套基础处理器与印刷硅、石英/福鲁伊克斯/线缆/驱动器/压印器/充能器/终端/1k~16k 存储元件/分子装配室/样板供应器/无线终端；同步上架 Powah 入门能源线缆/太阳能/熔岩/热力发电机/充能球与充能台、以及通量网络（Flux Networks）基础粉尘/方块/核心/接入点/输出点/控制器。
  - **⑥ 奇趣与装修**：动态全量装入**整个小龙虾家具（`refurbished_furniture` 全系 ~455 件家具与家电）**、**机械动力内饰（`interiors` 全系 53 件）**，以及 `candlelight`、`beachparty`、`kaleidoscope_tavern`、`meadow`、`vinery`、`supplementaries`、`exposure`、`railways` 全系装修装饰与珍品，彻底解决装修分类货品不足问题。

---

## [0.4.7] - 2026-12-25

### 🛠️ 全包 295 Mod 深度审计与四层标签通用化大补全（大蒜/蒜瓣/食用油/辣椒/茶叶/金属/35 组存储箱全覆盖）
- **独立子 Agent 全量扫描 295 Mod（含 131 个 Jar-in-Jar、24,325 条配方、3,422 个标签、中英文与汉化包译名）并一次性补齐全部遗漏**：
  - **彻底根治「两个大蒜用途不通」与大蒜家族断层**：
    - 统一 `dumplings_delight:garlic_crate` 与 `ubesdelight:garlic_crate`（`箱装大蒜`），消除 3×3 配方冲突与 JEI 双条目。
    - 解除此前对 `dumplings_delight:garlic_clove`（蒜瓣）、`ubesdelight:garlic_chop`（蒜末）和 `ubesdelight:ginger_chop`（姜末）的 `#c:crops/garlic` / `#c:crops/ginger` 排除，使其可在全包大蒜/生姜烹饪配方（含赣菜 62 道大蒜配方、Ube's Delight、饺子乐事及全部炒锅/异星菜肴）中直接通用；同时在 `ItemUnification.CUTTING_INPUTS` 中将全部整蒜/整姜切配、搅拌与装箱配方锁定为 `unbound:whole_garlic` / `unbound:whole_ginger`，彻底杜绝刷物品循环。
  - **修复引擎与脚本系统性盲区**：
    - `ItemUnification.INPUT_KEYS` 新增 `bait_item` 与 `carcass`，修复鱼笼诱饵与屠宰案板配方硬编码重复物品问题。
    - 修正 `unify_items.js` 将物品 `gan_delight_reborn:soyaoil` 误当标签的笔误，补录漏网的 `gan_delight_reborn:cook_oil`（92 条配方）；清理 `unbound_wok_bridge.js` 中 90+ 处硬编码重复物品输入，全部切换为 `#c:...` 统一标签。
  - **16 组既有分组补齐漏网兄弟项 + 12 组补齐跨模组私有标签**：补录 `gan_delight_reborn:cook_oil`、`chilli_pepper`、`black_pepper`、`muffins_thaidelight:pepper` / `pepper_seeds`、`unbound:copper_sheet`（76 条配方）、`butchercraft:ground_beef`、`youkaishomecoming:ice_cube`、`bakeries:bottle_milk` / `raw_coffee_bean` / `coffee_bean` / `raw_salt_block` / `salt_water_bucket`、`createcafe:coffee_fruit`、`kaleidoscope_cookery:tea_seed`，并补齐 12 组既有分组缺失的模组私有标签（含 `#c:strings`、`#supplementaries:ropes`、`#c:foods/bread`、各类鱼类/海鲜标签等）。
  - **新增 65 组全四层统一（全包重复重定向从 192 项扩展至 `292` 项）**：
    - **24 组食材/作物/肉类/茶饮**：韭菜、青辣椒/绿椒、黄豆、红豆、红薯/烤红薯、竹笋、薄荷、半个椰子、烤花生、咸面团、山羊奶桶、生鸭肉/鸭蛋、生熟羊排、生碎猪肉/猪肉馅、肠衣、绿茶叶、红茶叶、鲜茶叶、干茶叶、咖啡粉、白/绿葡萄。
    - **6 组工业金属与矿物**：铁粉、铅锭、铅块、粗方铅、粗方铅块、硫磺。
    - **35 组 3×3 冲突存储箱/袋/捆**：大蒜箱、茄子箱、黄瓜箱、玉米箱（4 Mod）、玉米粒袋、花生箱（3 Mod）、燕麦捆、棉花捆、面粉袋（4 Mod）、盐袋（3 Mod）、咖啡豆袋（3 Mod）、洋葱/番茄/烂番茄/胡萝卜/土豆/甜菜/毒土豆/苹果（5 Mod）/金苹果/金胡萝卜/蓝莓/樱桃/柠檬/橘子/芒果/红葡萄/甜浆果/发光浆果/可可豆/糖/火药/蘑菇/羽毛存储箱全部统一，消除 3×3 合成冲突。
  - **新增 30 组 `tagOnly` 互通标签**：让 `kaleidoscope_cookery:raw_dough`（保留手拉面机制）、`kaleidoscope_cookery:raw_noodles`（生面条与生面互通）、蒜瓣/蒜末/姜末、特色奶酪（马苏里拉/山羊/绵羊/猩红等）、魔鬼椒、木奶桶、生龙虾/螯虾、切片面包/吐司、爆米花/腌黄瓜/腌洋葱/腌甜菜/咸鱼/玉米片、外星海盐/珍珠/蟹肉、石灰岩、干冰、稻草捆、面包刀、肥皂及盐矿/方铅矿均可在配方中无缝互通，同时完整保护 `Spice of Life: Carrot Edition` 菜肴多样性与各模组专属机制。
  - **8GB 实机验证**：KubeJS `4/4` startup + `5/5` client + `13/13` server 零报错零警告；`[UnboundUnify]` 统一 **`220` 组（`2,660` 条标签绑定）**，重写 **`2,378` 个配方输入与 `409` 个配方输出（覆盖 `1,714` 条配方）**，零统一解析错误。

---

## [0.4.6] - 2026-12-25

### 🛠️ 森罗炒锅双油脂启动验证、机械动力石磨全量桥接森罗石磨、支持 Shift+右键抱起刷怪笼
- **森罗物语炒锅（`kaleidoscope_cookery:pot`）双油脂启动烧锅实机验证通过**：
  - 实机验证在点亮的森罗物语炉灶（`kaleidoscope_cookery:stove[lit=true]`）上的炒锅，无论手持统一标准油脂 `butchercraft:lard` 还是旧存档存量 `kaleidoscope_cookery:oil`，均可通过 `#kaleidoscope_cookery:oil` 共享标签正常右键倒油起锅（`has_oil=false → true`）。
- **机械动力石磨（`create:millstone`）完整桥接森罗物语石磨全部独特产出**（`overrides/kubejs/server_scripts/unbound_kaleidoscope_millstone_to_create.js`）：
  - 动态扫描全部 `kaleidoscope_cookery:millstone` 配方并镜像 **37 条** 独特配方至 `create:milling`（含任意种子 `#c:seeds → 1x butchercraft:lard` 标准油脂、燧石 → 火药、原矿/石英块/紫水晶块/抛光石材/平滑砂岩等），自动将重复输出映射至全包唯一标准物品。
  - 升级机械动力石磨的方解石（`minecraft:calcite`）配方：在保留原版 `75%` 骨粉产出的基础上，同步产出 `2x hearthandharvest:salt`（统一标准盐），完整承接森罗中华美食的方解石磨盐途径。
  - 严格保护机械动力原版石磨主干配方（圆石→沙砾、沙砾→燧石、砂岩→沙子、安山岩→圆石、花岗岩→红沙、小麦→面粉、羊毛→线、稻穗→稻米+草秆），零冲突、零失败配方。
- **支持 Shift + 右键空手抱起与搬运刷怪笼**（`CarryOnSpawnerAllowMixin` + `unbound_compat.mixins.json`）：
  - 在 CarryOn 的 `ListHandler.isPermitted(Block)` 针对 `minecraft:spawner` 放行，解除 NeoForge 默认 `#c:relocation_not_supported` 标签对刷怪笼的拦截。
  - 实机测试确认生存模式下空手 Shift + 右键可直接抱起刷怪笼，异地放下后完整保留 `SpawnData`、`SpawnPotentials` 及 Apothic Spawners 全部 NBT 属性。

---

## [0.4.5] - 2026-12-25

### 🛠️ Cuisine Delight 炒锅与可食用修复、油脂四层统一与杀猪掉油、Relics 额外饰品栏即插即生效
- **修复 Cuisine Delight（烹饪乐事）全部菜肴无法食用 & 全面接入森罗物语炒锅**（`CuisineDelightFoodMixin` + `CuisineDelightFoodHelper` + `overrides/kubejs/server_scripts/unbound_cuisinedelight_wok.js` + `unbound_shipping_tags.js`）：
  - **根因**：`BaseFoodItem.getFoodProperties()` 在缺少专属煎锅组件 `cuisinedelight:cooked_food_data` 时直接返回 `null` 且 `getUseDuration()` 返回 `72000` tick，导致非煎锅途径产出或获取的菜肴完全无法食用。
  - **修复**：为缺少煎锅组件的全部 Cuisine Delight 菜肴提供分档营养/饱和度/农夫乐事滋养或舒适效果与满饱食度可食用支持（32 tick 正常进食，吃完正确返还 `cuisinedelight:plate`，同时完整触发 `Spice of Life: Carrot Edition` 吃新食物加血量上限）；同时保留原煎锅烹制的多份数与评分逻辑不受影响。
  - **炒锅配方接入**：为全部 **21** 道独立菜肴（杂炒意面、炒意面、肉酱意面、海鲜意面、蔬菜意面、什锦炒饭、炒饭、火腿炒饭、肉粒炒饭、海鲜炒饭、蔬菜炒饭、小炒肉、时蔬炒肉、海味炒肉、炒海鲜、时蔬海鲜、炒时蔬、西瓜炒肉、炒蘑菇、番茄炒蛋、可疑的大杂烩）新增森罗物语炒锅（`kaleidoscope_cookery:pot`）配方，全部使用统一 `#c:...` 标签与 `cuisinedelight:plate` 载体，并自动纳入出货箱收购价体系（全包自动定价食物提升至 **`3,077` 种**）。
- **油脂（`butchercraft:lard` / `kaleidoscope_cookery:oil`）四层统一与杀猪掉油彻底修复**（`ItemUnification.java` + `UnifyDropLootModifier.java` + `KaleidoscopeOilPotBlockMixin` + `KaleidoscopeOilPotHandlerMixin` + `KaleidoscopeOilCompatHelper` + `unify_items.js` + `unify_jei_hide.js`）：
  - **四层统一**：以 ButcherCraft `butchercraft:lard`（油脂）为唯一标准产物，合并 `kaleidoscope_cookery:oil`；同步绑定 `#c:foods/lard`、`#c:lard`、`#c:oils/lard`、`#kaleidoscope_cookery:oil` 等共享标签，并在 JEI 隐藏旧版重复项 `kaleidoscope_cookery:oil`（总计 125 组纯标签统一，1,549 输入 / 290 输出覆盖 1,214 条配方，0 失败配方）。
  - **森罗物语油壶与炒锅无缝原生兼容**：新增 `KaleidoscopeOilPotBlockMixin` & `KaleidoscopeOilPotHandlerMixin`，让森罗物语油壶（`kaleidoscope_cookery:oil_pot`）与自动化存取直接兼容并产出标准 `butchercraft:lard`，炒锅刷油同步支持 `butchercraft:lard`。
  - **杀猪掉油脂全刀具修复**：将 `#c:tools/knife`、`#c:tools/knives`、`#farmersdelight:tools/knives` 及 ButcherCraft 全系刀具并入 `#kaleidoscope_cookery:kitchen_knife`，并在 `UnifyDropLootModifier` 新增 `LivingDropsEvent(LOWEST)` 全局后置统一与兜底掉落——彻底消除 Global Loot Modifier 执行顺序残留 `kaleidoscope_cookery:oil` 或 ButcherCraft 屠夫刀替换战利品表漏掉油脂的问题，用任意菜刀/厨刀/屠夫刀击杀猪系生物均稳定只掉落标准 `butchercraft:lard`。
- **修复 Relics / RAR-Compat 饰品装备到额外饰品栏不生效问题**（`RelicsResearchAutoUnlockMixin` + `unify_items.js` + `data/unbound_integration/curios/slots/*.json`）：
  - **根因**：① 全部 42 件 `rarcompat`（Artifacts 遗物化饰品）及 3 件核心 Relics（`Phantom Boot`、`Springy Boot`、`Holy Locket`）的基础 0 级能力被星座研究门槛（`ResearchData.stars`）默认锁定，直接佩戴到饰品栏时 `isAbilityUnlocked()` 返回 `false` 导致完全无效果；② `unbound_integration` 的 11 个饰品槽位此前开启了 `add_cosmetic: true`，容易误将遗物放入仅展示外观的装饰栏位；③ 通用额外饰品栏 `curios:curio`（6 格）此前未收录全部 Relics 物品。
  - **修复**：解除基础能力的强制星座研究阻塞（保留 Relics 经验升级与高阶能力解锁体系），关闭整合包自定义槽位的误导性装饰栏，并将全包 **72 件** Relics / Artifacts 遗物绑定至 6 格通用 `curios:curio` 额外饰品栏——实机佩戴 `artifacts:crystal_heart` 至 `curio` 槽位即时生效增加生命上限。

---

## [0.4.4] - 2026-12-25

### 🛠️ 抱生物摇头、出货箱结算/全包食物定价、炒锅 520+ 中华美食与诡异下界砖配方综合修复
- **修复 CarryOn 抱起生物时头部疯狂摇晃/抽搐 Bug**（`CarryOnRenderStabilityMixin` + `CarryOnRenderCache`）：
  - 根因：CarryOn 渲染被抱起的生物时每帧调用 `EntityType.create(nbt, level)` 重新实例化实体，导致 `Entity.getId()` 每秒递增 60–144 次，触发 `EMF + Fresh Animations` 的 `random(id)` 头部朝向动画每帧随机跳变，且未清零 `yHeadRotO/yBodyRot/yBodyRotO/xRot/yRot`。
  - 修复：按玩家 UUID + 维度 + NBT 缓存渲染实体并分配稳定确定性 ID，同步清零头身旋转差值与步行动画速度，实机抱猪确认完全静止不摇头。
- **彻底修复出货箱卖货没收到钱 & 无价格提示的双重 Bug**（`ShippingBoxViScriptCompatMixin` + `ShippingBoxTooltipPolishMixin` + `overrides/kubejs/data/shipping_box/exchange_rules/unbound.json` + `unbound_shipping_tags.js`）：
  - **根因 1**：`shipping_box 1.3.2` 反射查找 `ViScriptShopServerUtil.addMoney(ServerPlayer, int)`，但 `ViScriptShop 1.2.5` 已改为 `double` 签名，导致 `ViScriptShopUtil.isAvailable()` 恒为 `false`，所有虚拟货币结算全部落空且自带价格 Tooltip 全部被跳过；现通过 Mixin 完整桥接 `double` 签名，实机出货结算精准入账角色绑定账户（`当前余额：xxx◎ (+xxx◎)`）。
  - **根因 2**：存在 KubeJS 时 `shipping_box` 会跳过 `config/shipping_box/exchange_rules/` 只读数据包路径；现已迁移至 `overrides/kubejs/data/shipping_box/exchange_rules/unbound.json` 并清理 4 条过时旧物品（`582/582` 条零报错加载）。
  - **全包 3,056+ 食物与全部食材全覆盖收购价 + Tooltip 底部显示**：保留 573 条精细单品定价（含全部异星融合料理、中华炒锅名菜、农作物等），并新增 7 档食物评分标签 + 2 档食材标签自动覆盖全包其余全部可食用食物与 53 类食材标签组；同步优化标签规则 Tooltip 直接显示物品中文名（如 `[1个 锅包肉 → 155◎]`、`[1个 苹果 → 8◎]`），不再显示原始 `#tag`。
- **森罗物语炒锅（`kaleidoscope_cookery:pot`）中华美食大扩充（新增 523 道炒锅配方，全包炒锅菜肴突破 580+ 道！）**：
  - **全新原创 80 道「中华八大菜系与家常铁锅热炒」名菜**（`unbound_chinese_wok_80.js` + 80 张独立 16×16 像素画图标 + 完整中英文译名与风味 Tooltip）：涵盖川菜（口水鸡、夫妻肺片、鱼香茄子、蚂蚁上树、宫保虾球、担担面、香辣小龙虾等）、湘菜（辣椒炒肉、剁椒鱼头、毛氏红烧肉、东安鸡、农家一碗香等）、粤菜（干炒牛河、避风塘炒蟹、蚝油生菜、蒜蓉粉丝扇贝、菠萝咕噜肉、腊味煲仔饭等）、鲁菜京津（九转大肠、葱烧海参、糖醋鲤鱼、葱爆羊肉、京酱肉丝、木须肉、老北京炸酱面等）、苏浙（松鼠桂鱼、红烧狮子头、响油鳝糊、叫花鸡、西湖醋鱼、龙井虾仁、梅菜扣肉等）、徽闽（臭鳜鱼、毛豆腐、胡适一品锅、荔枝肉、海蛎煎、沙茶面等）、东北西北（锅包肉、溜肉段、铁锅炖大鹅、猪肉炖粉条、孜然羊肉、油泼面等）及经典家常爆炒，全包可食用美食突破 **`3,056+` 种**。
  - **443 道全包中华与热菜双轨桥接进炒锅**（`unbound_wok_bridge.js`）：不删改原模组配方，将赣菜（67 道）、妖怪归家（37 道）、仙境乐事（34 道）、森罗中华美食（25 道）、森罗炖锅菜（23 道）、无垠中华小吃（14 道）、异星融合热菜（71 道）等 443 道菜肴全量接入炒锅翻炒制作，食材全部走统一 `#c:...` 标签（`0` 失败配方）。
- **移除「1 烈焰火盆 → 1 下界砖」诡异合成配方**（`fix_cross_mod_overrides.js`）：移除 `mynethersdelight:crafting/blazier_cooling` 拆解配方，消除 JEI 查询下界砖时仅显示烈焰火盆合成下界砖的误导。

### 专服握手修复与首次连接复核

- 航点兼容模组 W2W2 改为双端加载。专服补注册 Muffins 的震屏通道，并在屠宰师交易池缺失时调用原模组初始化逻辑。正式专服启用 235 个 JAR，保留在线认证。
- 最终包无探针隔离测试首次连接 1/1 成功，JEI 完成启动，随后正常断开。未复测重连、村民交易、出货箱结算或震屏与航点显示，尚未完成封版验收。记录见 `build/v044-join/report.md`。

### 纯标签互通与专服同步

- 切菜板按整料、触手、鱿鱼块和切片分别选料，修复 5 条已复现的重复增产路线。熟蛋退出生蛋标签，消除 12 条回炉自环。工作台转换配方仍为 0。
- 保留带组件的原料限制。12 条分档伯纳西酱搅拌配方合并为 1 条，单次用油后产酱和空瓶。玉米串只拆出 6 根标准玉米。恢复 Create Café 的椰子、草莓、薄荷和香草糖浆配方。
- 村民与流浪商人统一报价，并在读取旧报价时保留交易次数、价格及自定义组件。修正 Slice & Dice 的瓶装物品分支，保留流体分支。7 条食品和 5 条工业配方改用共享标签。
- 补全辣椒和咖啡果互通，生菜与卷心菜分开，番茄退出成菜标签。修复 JEI 标准熟培根误隐藏及 3 组上游标签缺失引用。
- 刷新专服清单并修正出货箱菜单对客户端类的依赖。8 GB 隔离验证覆盖 295 个客户端模组与 234 个专服模组。KubeJS 脚本错误 0，配方解析错误由 46 降至 42，无新增。989 份报价无旧品，Slice & Dice 漏收标准品由 141 条降至 0，JEI 标准品可见 107/107。

## [0.4.3] - 2026-12-24

### 🏷️ 全包同类物品「纯标签原生互通」重构（彻底移除工作台 1:1 转换配方）
响应“掉落物统一 + 全量共享标签直接互通、不再靠工作台 1:1 转换凑合”的设计要求，对全包 295 个 Mod 的全部配方 JSON 与物品标签 JSON 执行全量扫描并完成四层统一机制升级：

- **彻底移除 193 条工作台 1:1 转换配方**（`overrides/kubejs/server_scripts/unify_items.js`）：
  - 删除 `unbound_unify:convert_*` 全部工作台无序互转配方（如「农夫乐事面团 ↔ 机械动力面团」），JEI 工作台配方页彻底清爽，实机 KubeJS 新增配方数由 `431` 降至 `240`（`0 failed`）。
- **全量标签传播升级至 `1,859` 条物品-标签绑定（覆盖全部 124 组统一类目）**：
  - 自动汇总全包 295 个 JAR 中全部被合并项原有的 **302 条物品标签** + **44 条跨模组配方实际引用的私有/别名标签**，统一传播给每组唯一标准产物（Canonical）及组内全部成员：
    - 补齐 `[Let's Do] Bakery`（`bakery:dough`、`bakery:flour`、`bakery:chocolate`、`bakery:milk`）、`Farm & Charm`（`farm_and_charm:dough`、`butter`、`flour`、`onion`、`tomato`、`pasta`、`corn`、`oat`、`strawberry`、`raw_bacon`、`milk`）、`Candlelight`（`candlelight:cheeses`、`chocolate`）、`Rustic Delight`（`rusticdelight:cooking_oil`）、`Herbal Brews`（`herbalbrews:is_milk`）、`Brewin' and Chewin'`（`brewinandchewin:foods/cheese_wedge`）、`Cultural Delights`（`culturaldelights:cheese_wedges`）、`Bountiful Fares`（`bountifulfares:fermentation_water_sources`）、`Cooking for Blockheads`（`cookingforblockheads:ingredients`）及通用 `c:dough`、`c:milk`、`c:milks`、`c:plantoil`、`c:grain/rice`、`c:crops/chilipepper`、`c:foods/pasta`、`c:crops/greenonion` 等关键标签。
  - 玩家持任意统一后的标准产物（如农夫乐事小麦面团），无需工作台转换即可直接参与机械动力、Bakery、Farm & Charm、Candlelight、Rustic Delight、Expanded Delight 等全部模组的配方。
- **升级 `ItemUnification.java` 配方 JSON 重写引擎**（`modules/unbound_integration/.../ItemUnification.java`）：
  - 新增 `list` 输入键支持（覆盖 `cuisinedelight:plate_cuisine`）；
  - 新增 `primary` 输出键支持（将 `bountifulfares:milling` 磨坊产出的面粉统一重定向至标准 `create:wheat_flour`）；
  - 新增 `neoforge:components` 复合原料重写支持（将 `bakeries` 的 12 条机械动力搅拌配方中写死的 `bakeries:olive_oil` 重写为 `#c:foods/cooking_oil`）；
  - 实机统一覆盖提升至 **`1,564` 处配方输入、`288` 处配方输出（跨 `1,225` 条配方）**，全过程 `0` 报错。
- **更新项目长期工程规范**（`AGENTS.md`）：明文禁止用工作台 1:1 转换配方凑合同类物品互通，固化纯标签 + 掉落/输出统一规范。

---

## [0.4.2] - 2026-12-24

### 🛠️ 全包 295 Mod 跨模组互相覆盖全面排查与修复（零删途径、双轨并行）
针对全包 295 个 Mod 执行全量 JAR 配方、掉落表与标签覆写审计，彻底修复全部破坏性跨模组覆盖问题：

- **修复 3 处破坏性原版生物掉落表覆盖**（`overrides/kubejs/data/minecraft/loot_table/entities/`）：
  - **鱿鱼（`squid`）与发光鱿鱼（`glow_squid`）**：修复 `Cultural Delights` 覆盖掉落表导致原版**墨囊（`ink_sac`）与荧光墨囊（`glow_ink_sac`）完全不再掉落**的严重问题；现改为双池合并，击杀同时掉落原版墨囊与 `Cultural Delights` 鱿鱼（均受抢夺附魔加成）。
  - **牛（`cow`）**：修复 `Gan Delight Reborn` 覆盖牛掉落表导致火焰烤熟牛排与抢夺机制失效、且将皮革/牛肉/牛肚塞入单池三选一的问题；现完整恢复原版皮革 + 生/熟牛肉（含火烤与抢夺）双池，并追加独立统一标准牛肚池（`butchercraft:tripe`）。
- **修复 35 条被其他模组禁用、改机台或冲突覆盖的配方**（`overrides/kubejs/server_scripts/fix_cross_mod_overrides.js`，实机零报错加载）：
  - **恢复被 `Cultural Delights` 用 `neoforge:false` 删掉的原版煲汤与发酵蛛眼**：`mushroom_stew`（蘑菇煲）、`beetroot_soup`（甜菜汤）、`rabbit_stew`（红/棕蘑菇双版本兔肉煲）、`fermented_spider_eye`（恢复原版工作台合成，同时保留 `Cultural Delights` 发酵桶高产路线）。
  - **修复 `Bountiful Fares` × `Bakery` × `Blueprint` × `Naturalist` 四方混战覆盖原版烘焙**：恢复原版小麦合成 `bread`、`cake`、`cookie`、`pumpkin_pie`（南瓜派不再强迫要面粉），并保留面粉替代路线；同步修复 `Friends&Foes` 将 `beehive`（蜂箱）锁死为仅可用橡木板的问题，还原任意木板 `#minecraft:planks`。
  - **恢复被 `Expanded Delight` 与 `Cultural Delights` 禁用/改机台的农夫乐事核心配方**：恢复被 `Expanded Delight` 用 `neoforge:never` 删除的 `farmersdelight:melon_juice`（西瓜汁），恢复 `apple_pie`、`chocolate_pie`、`sweet_berry_cheesecake`、`stuffed_potato` 原版工作台配方并保留烘焙炉路线，恢复 `pie_crust` 牛奶路线并保留黄油路线，恢复 `mutton_wrap` 面包路线并保留玉米饼路线，修复 `cooking/fried_rice` 三方覆盖冲突恢复标准 4 料厨锅配方。
  - **修复 `More Delight` 覆写 6 款三明治导致整块面包不能合的问题**：为 `farmersdelight:bacon_sandwich` 及 5 款 `Expanded Delight` 三明治保留面包片路线的同时补回整块面包（`#c:foods/bread`）合成路线。
  - **合并 `Crabber's Delight` × `Hybrid Delights` 切菜板切热带鱼与河豚的覆写冲突**：切热带鱼与河豚同时兼顾双方产物，不再互相吞掉配方。
- **补全 3 处跨模组食材标签别名**（`unify_items.js`）：补齐 `c:flour`（`Bountiful Fares`）、`c:foods/dough/wheat`（`Cultural Delights`）与 `c:foods/milk`，消除面粉/面团/牛奶标签断层。

---

## [0.4.1] - 2026-12-23

### 🛠️ 修复农夫乐事「小麦 + 水桶 → 面团」配方丢失问题
- **根因**：`Expanded Delight` 覆写了 `data/farmersdelight/recipe/wheat_dough_from_water.json`，将农夫乐事原版「任意小麦 + 水桶（不耗水）→ 面团」（`farmersdelight:dough` 动态配方）替换成了**必须额外加盐且消耗水桶**的普通配方，导致玩家看 JEI 提示放小麦与水桶无法合成、且在 JEI 查不到对应工作台配方。
- **修复**：在 `overrides/kubejs/server_scripts/unbound_industry.js` 中：
  1. 还原农夫乐事原版 `farmersdelight:wheat_dough_from_water`（`type: farmersdelight:dough`），任意 1–8 个小麦 + 水桶均可合成等量面团且不消耗水；
  2. 额外补充一条 **JEI 可见的工作台无序配方** `unbound:industry/wheat_dough_from_water_jei`（1 水桶 + 3 小麦 → 3 面团，`keepIngredient` 同样不耗水），让玩家在 JEI 一目了然查到并直接合成。

---

## [0.4.0] - 2026-12-23

星际美食大拓展与前期经济减负特性更新（`0.4.0` · **星海百味版**）：新增 **160 道原创外星融合料理**，全包可尝美食突破 **2,977 种**，并大幅轻量化出货箱合成配方。

### 🌌 核心新增：160 道「无垠星海 · 异星融合料理」（方案 A 混合工艺）
- **全量盘活 `unbound` 太空生态原料**：基于 `unbound` 模组全部 **87 种可获取外星农作/异兽肉/海产/菌菇/特色盐/冰晶** 与 `unbound_mega` **4 种巨构珍稀食材**（零重力星果、日冕耀斑果、地幔黑松露、虚空霜莓），搭配全包统一 `#c:...` 地球基础原料，推出 **10 大星际菜系共 160 道零撞菜原创美食**：
  1. **星际炙烤与异兽烧烤（20 道）**：玫瑰盐晶炙烤绒角羊排、鲸盐炭烤红树牛腩、火果秘制炙焰肋排、托林油煎冰霜禽胸、日冕耀斑炙烤羊腿串等。
  2. **深海异星刺身与星辰寿司（18 道）**：深海巨蛤/风暴鱼/鳐鱼/珊瑚鱼/电鳗/星际河豚薄切刺身、荧光鱼籽军舰卷、海葡萄鲜蟹手卷、欧罗巴玄冰全鱼刺身船等。
  3. **异星谷物面点与星际主食（20 道）**：翡翠谷海鲜焖饭、蛋白石花椰菜芝士焗饭、地幔黑松露木星奶油意面、暮光小米金汤拉面、荧光菌菇芝士披萨等。
  4. **外星菌菇煲与星系火锅/浓汤（18 道）**：熔炉菌盖烈焰麻辣火锅、发光菌王鲜菇煲、日冕耀斑果超辣牛油火锅、冰火双鸳鸯虚空地幔锅等。
  5. **星际烘焙与木星云甜品（20 道）**：木星云奶油金果千层酥、琥珀莓芝士蛋糕、零重力星果舒芙蕾、虚空霜莓马卡龙、机械注液巧克力膨膨果等。
  6. **彗星干冰冷饮与星际茶饮（18 道）**：干冰气泡星辰莫吉托、欧罗巴玄冰冷萃青茶、红树奶盖紫颂波霸奶茶、虚空霜莓冷萃乌龙、零重力星果杨枝甘露等。
  7. **中华名菜 × 异星食材「星汉融合」（16 道）**：地幔黑松露蟹黄小笼包、日冕耀斑果牛肉板面、炙热块茎麻婆豆腐、海葡萄金汤酸菜鱼、虚空霜莓老北京冰糖葫芦、金星金果佛跳墙等。
  8. **机械动力流水线 · 宇航员工业口粮（12 道）**：压缩翡翠谷能量棒、宇航员冻干木星奶油冰块、星舰自热菌菇小火锅、星舰双层战术便当、零重力星果能量胶囊等。
  9. **星港夜市小食与便携零嘴（10 道）**：炙热块茎玫瑰盐薯条、玫瑰盐晶星爆玉米花、海葡萄鲸盐脆片、壳鸡蛋黄金蛋卷、酸莓果丹皮卷等。
  10. **巨构终局 · 宇宙御膳全席（8 道）**：戴森耀斑星海至尊佛跳墙、地幔黑松露银河刺身船、环世界生态世纪国宴、银河系九宫格至尊御便当、无垠星海终极宇宙满汉全席等。
- **6 种混合工艺无缝接入**：农夫乐事厨锅（80 道）+ 工作台（33 道）+ 机械动力搅拌（25 道）+ 机械动力压制（9 道）+ 机械动力注液（7 道）+ 农夫乐事切菜板（6 道），全部配方含 `Item.exists` 守卫，实机注册 `160/160` 零报错。
- **全套像素美术、图鉴与经济联动**：160 张独立 `16×16` 高对比像素画图标、完整中英文译名、T1–T4 分层彩色 Tooltip、出货箱 160 条收购定价（120–3,000 ◎），实机 Spice of Life 食物图鉴精准增长至 **`2,977` 种**。

### 🛠️ 体验与工程优化
- **出货箱（`shipping_box:shipping_box`）合成配方大幅轻量化**：去除原版 4 绿宝石 + 2 钻石门槛，改为 **6 任意木板（`#minecraft:planks`）+ 1 任意木箱（`#c:chests/wooden`）+ 1 铁锭（`#c:ingots/iron`）**（保留原配方 ID，兼容全部进度与日志引导），开局第一天即可启用田园出货经济。
- **仓库级同类物品统一铁律持久化**：新增仓库根目录 `AGENTS.md`，将“新加 Mod 必须执行四层同类物品合并且零断配方/零减途径”固化为项目长期工程准则。

---

## [0.3.0] - 2026-12-23

大型美食生态里程碑更新（`0.3.0` · **究极满汉全席版**），全面对齐并超越 `Create-Delight-Remake` 的美食体量，全包升级至 **295 个 Mod**，实机 Spice of Life 图鉴收录达 **2,817 种可食用食物**（不含 `Quality Food` 星级占格，另含料理乐事自由炒锅动态组合菜肴）。

### 🍜 核心新增（39 款美食/烹饪/酿酒/烘焙/机械烹饪模组 + 6 款前置库）
- **中华与东方料理大满贯**：`Kaleidoscope Cookery（森罗厨房 1.7.0）`、`KaleidoscopeChineseFood（森罗中餐 1.2.1）`、`Kaleidoscope Tavern（森罗酒馆 1.2.0）`、`Kaleidoscope World Liquor（森罗世界名酒 1.2.1）`、`Dumplings Delight Rewrapped（饺子乐事 1.4.1）`、`Youkai's Homecoming（妖怪们的归家 3.0.8）`、`Cuisine Delight（料理乐事自由炒锅 1.2.11）`、`[GD] Gan Delight Reborn（赣味乐事 2.3.04）`。
- **水果 / 甜品 / 冰淇淋 / 奶茶 / 欧式庄园烘焙**：`Fruits Delight（水果乐事 1.2.14）`、`Neapolitan（那不勒斯风味 6.0.1）`、`Bakeries（专业烘焙坊 1.0.7）`、`Create Cafe（机械动力咖啡馆 1.4.3）`、`Bountiful Fares（丰饶佳肴 3.1.2）`、`Ube's Delight（紫薯乐事 0.4.16）`、`Muffin's Thai's Delight（泰式乐事 2.0.3）`、`Rustic Delight（田园乐事 1.7.1）`、`Expanded Delight（拓展乐事 0.1.4）`、`[Let's Do]` 全家桶（`Farm & Charm`、`Bakery`、`Vinery`、`Candlelight`、`HerbalBrews`、`Beachparty`、`Meadow`）。
- **机械动力食品加工自动化**：`Create: Central Kitchen（中央厨房 2.6.2b）`、`Create: Ratatouille（料理鼠王 1.4.1）`、`Create Slice & Dice（切片切丁 4.3.4）`、`Create: Gears and Tavern（齿轮与酒馆 1.2.0）`。
- **冒险 / 肉类 / 发酵 / 摆盘体验**：`Butchercraft（屠宰工艺 2.6.5）`、`Dungeon's Delight（地牢乐事 1.5.3）`、`Miner's Delight +（矿工乐事 1.4.5）`、`Vintage Delight（复古乐事 0.3.3）`、`Corn Delight（玉米乐事 1.1.8）`、`More Delight（更多乐事 26.05.20a）`、`Luncheon Meat's Delight（午餐肉乐事 1.0.7）`、`Immortalers Delight（长生乐事 1.0.10）`、`Display Delight（3D 摆盘 1.7.0）`、`Chef's Delight（厨师村民 1.0.6）`、`Crate Delight（箱装乐事 26.07.01）`。
- **原创 KubeJS「中华街头名小吃」（16 款，配 16×16 像素图标与双语名称）**：**手工宽板面、安徽牛肉板面、武汉热干面、柳州螺蛳粉、西安腊汁肉夹馍、天津煎饼果子、上海鲜肉小笼包、重庆麻辣毛肚火锅、老北京冰糖葫芦、扬州炒饭、川味麻婆豆腐、宫保鸡丁、金汤酸菜鱼、广式叉烧包、铁板烤鱿鱼串、冰镇老北京酸梅汤**，全配方接入统一 `#c:...` 食材标签。

### 🛠️ 跨模组深度兼容与全量同类物品统一
- **严格执行「同类物品合并」铁律（扩展至 124 组 / 193 项重复原料）**：
  - 自动统一 10 种盐、8 种面粉、5 种面团、5 种玉米与 4 种玉米粒、6 种黄油、6 种奶酪切片与 5 种奶酪轮、5 种咖啡豆、4 种番茄/花生/椰子/食用油、5 种醋，以及洋葱/水稻/大蒜/生姜/辣椒/茄子/黄瓜/生菜/芹菜/燕麦/芋头/草莓/蓝莓/蔓越莓/红葡萄/柠檬/橙子/芒果/榴莲/樱桃/豆腐/酱油/培根/香肠/鱿鱼/螃蟹/虾/金属板锭等全部重合原料。
  - 实机统一 **1,200 个配方** 中的 **1,540 处输入** 与 **286 处输出**；所有 Mod 原有获取/种植/加工途径零删减，老存档均提供 `unbound_unify:` 1:1 转换配方。
- **自研跨模组底层兼容补丁（`UnboundCompatMixinPlugin` / `unbound_compat.mixins.json`）**：
  - `FarmersDelightModTagsCompatMixin`：恢复 `ModTags.CABBAGE_ROLL_INGREDIENTS` 静态字段，使 `Youkai's Homecoming 3.0.8` 完美兼容 `Farmer's Delight 1.3.4`。
  - `BlockEntityTypeDeferredSetGuardMixin`：为 `Muffin's Thai's Delight` 的 `BlockEntityTypeMixin` 增加 `Placebo DeferredSet` 安全防护，确保与 `Apotheosis`、`Hostile Neural Networks` 零冲突启动。

---

## [0.2.2] - 2026-12-23

### 🛠️ 修复客户端物品渲染崩溃与缺失贴图
- **彻底修复 `FramedBlocks` 全部双拼方块在 JEI/合成/背包中的客户端渲染崩溃（`ER OR` / `渲染原料时崩溃`）**：
  - 根因：`FramedDoubleBlockModel.getModels()` 在客户端资源重载早期（`ModelManager`/`BlockModelShaper` 缓存尚未填充前）被图形/CTM 模组提前触发，永久缓存了 `Tuple(null, null)`，导致 `Framed Divided Slab`、`Framed Double Slab/Stairs/Panel/Slope` 等 40+ 个双拼架构方块在 JEI 合成预览、Camo 涂装预览与背包渲染时全部抛出 `NullPointerException`。
  - 修复：在 `unbound_integration` 新增客户端 Mixin `FramedDoubleBlockModelMixin`，拦截 `FramedDoubleBlockModel.getModels()`——清理过早缓存的空值元组、仅在双半模型均解析完成后才写入缓存，并在资源重载早期提供基于 `originalModel` 的安全非缓存回退；实机验收 JEI 零 `ER OR`、零 `ErrorUtil` 报错。
- **补全 4 道巨构御膳 KubeJS 物品贴图外观**：
  - 排查全包自研模组与 KubeJS 资源，定位 4 道巨构御膳贴图（`zero_g_starfruit_tart`、`magma_truffle_ramen`、`void_frostberry_elixir`、`dyson_corona_banquet`）原为 125 字节全透明空白 PNG（0 个可见像素）。
  - 参照现有 8 款外星美食的 16×16 像素艺术风格重绘全部 4 张高精度贴图，实机验收背包、手持与 JEI 均清晰显示。

---

## [0.2.1] - 2026-12-23

### 🛠️ 全包重复物品统一与配方全通用
- **四层无缝物品统一方案（覆盖全包 248 个 Mod）**：
  - **统一范围**：覆盖烘焙与核心烹饪原料（面团、面粉、盐、盐块、黄油、奶酪切片/奶酪轮、食用油、巧克力棒、盐水瓶/桶、辣椒粉、面包片）、作物与种子（**玉米棒与玉米粒统一至 `Cultural Delights`**，同时全兼容 `Hearth & Harvest` 全部玉米配方；亚麻种子/玉米饼/绳子标签互通）、海鲜与肉类食材（螃蟹、虾、蛤蜊肉、河豚片、鱿鱼须、香肠、肉干、珍珠/珍珠块、鮟鱇鱼/食人鱼/水滴鱼等）、工业金属与板材（锌板统一至 `Create Crafts & Additions`、铜板统一至 `Create`、钢锭/钢块统一至 `Superb Warfare`、青铜锭统一至 `Create Big Cannons`、铁棒标签互通）。
  - **保护生活调味料（Spice of Life）多样性**：刻意保留 15 组同名成品菜肴与饮品（啤酒、蜂蜜酒、果酱、苹果酒、披萨、热狗、虾仁炒饭等），确保玩家吃新食物叠血量上限不受影响。
  - **Layer 1 · 全模组配方 JSON 预重写引擎（`RecipeUnifierMixin` + `ItemUnification`）**：在 `RecipeManager.apply` 头部（优先级 500）统一将全包 248 个 Mod 的合成/机械动力加工/厨具/砧板/陈酿等配方输入重写为共享 `#c:...` 标签、输出重定向至标准物品（实机共统一 **275 个配方** 中的 **288 处输入** 与 **67 处输出**，零解析错误）。
  - **Layer 2 · 全局掉落物统一（`UnifyDropLootModifier`）**：注册 NeoForge `GlobalLootModifier`，自动将作物收割、矿块/盐块/钢块挖掘、水产捕捞与箱子战利品中掉落的旧版重复物品无缝替换为标准物品。
  - **Layer 3 · KubeJS 7 物品标签互通与旧存档 1:1 转换（`unify_items.js`）**：补全主标签与各模组通用别名标签，并在 `unbound_unify:` 命名空间下为全部 47 个旧重复物品提供工作台 1:1 无序转换配方，老存档无缝过渡。
  - **Layer 4 · JEI 重复条目清理（`unify_jei_hide.js`）**：通过 `RecipeViewerEvents.removeEntries('item', ...)` 隐藏 47 个已合并的旧重复条目，搜索面团、玉米、锌板等仅保留唯一标准项（保留成品菜肴与功能性差异物品）。

---

## [0.2.0] - 2026-12-22

首个特性里程碑更新（`0.2.0`），重磅实装自研独立社区级模组 **Pocket Bosses（口袋首领）** 与 **懒人厨房（Cooking for Blockheads）**，全包升级至 **248 个 Mod（含 5 个自研模组）**。

### ✨ 核心新增
- **全新自研独立模组：`Pocket Bosses（口袋首领 v0.1.0）`**（零硬依赖，纯原版 NeoForge 1.21.1 亦可单装）：
  - **按 Mod 严格增量激活**：内置 32 只精选 Boss（原版 4 + 灾变 8 + BOMD 4 + 莫维奇 3 + 方块工厂 5 + 暮色森林 8），严格按已安装 Mod 与实体注册表双重判定激活（UNBOUND 当前精确激活 **24 只**，未装暮色森林 0 报错）；支持数据包 `data/<ns>/pocket_bosses/*.json` 与 `#c:bosses` / `#neoforge:bosses` 标签兜底拓展。
  - **32 款 Q 版 3D 萌宠模型 + 夜间自发光眼瞳**：全 32 种 Boss 拥有独立 articulated `ModelPart` Q 版骨骼、`64×64` 像素贴图与 `RenderType.eyes` 夜间发光眼瞳/符文，含待机、行走/悬浮、可爱坐姿、近战与施法动画。
  - **首杀必掉宠物蛋 + 联机共享 + 驯服助战**：首次击败任意已激活 Boss 必掉 `pocketbosses:boss_pet_egg`（48 格内造成伤害的联机队友同步解锁图鉴、成就与首杀蛋；重复击杀默认 15% 掉落可配），右键方块孵化并驯服；空手右键切换蹲下/跟随，潜行右键设为主宠，喂食回血并累积经验/好感；跟随时协同主人作战（友军/其他宠物免伤、不破坏方块）。
  - **特色元素被动技能**：冰系（冰霜巨兽、雪怪、雪怪首领、雪女王）支持真正的**踏水成冰（霜冰行者，自动自然融化）**；火系（焰魔、炼狱龙、九头蛇、下界合金巨兽）支持**主人近战攻击点燃敌人 3 秒**；全 32 只 Boss 各自拥有独立轻趣被动（仅当前主宠 16 格内生效，支持图鉴一键切换「仅外观模式」）。
  - **32 种专属 3D 终极技能特效（`V` 键施放）**：新增独立同步实体 `PocketBossVfxEntity` 与 `PocketBossVfxRenderer`，对照 32 格体素概念图实现全套发光 3D 几何技能特效（末影龙紫纹吐息法阵、监守者同心音波环、焰魔炽盾斩与符文盾、黑曜石碑五方尖碑雷电阵、虚空之花巨型发光莲花等），叠加音效与右下角主宠血条/冷却 HUD（`V` 键零冲突、默认不破坏地形）。
  - **可丢弃昏迷物品 + 贴地倒地 + 金苹果金光浮空复活**：宠物零血时掉落可正常按 `Q` 丢弃的「昏迷的首领」（`pocketbosses:dormant_boss_core`），完整保留名字、主人、UUID、成长、装备与冷却；手持右键地面将宠物按几何包围盒贴地平放躺倒（熄灭发光眼瞳、停止 AI，潜行右键可随时收回）；对倒地宠物右键**金苹果**召唤垂直**金色光柱**，宠物在金色螺旋粒子中缓缓浮空、翻转苏醒并重燃眼瞳，3.5 秒后满血落地复活（中途保存读档自动续播）。
  - **首领图鉴（`O` 键 / 合成物品）**：动态展示当前已激活进度（`X / 24`）、未解锁暗影剪影模式、按来源 Mod 筛选、实时 3D 旋转预览、主宠选择与战斗/仅外观模式切换。
  - **预留未来宠物养成扩展 API**：`dev.modmind.pocketbosses.api.*` 完整持久化 `PetProgressionData`、`IPetSkill`/`SkillUnlockSpec`、`PetEquipmentInventory`/`IPetEquipmentItem`/`PetStatModifier`、`IPetFoodRegistry`、`PetStatCalculator`。
- **新增美食与厨房模组：`Cooking for Blockheads（懒人厨房 21.1.26）`**：
  - 通过 Modrinth 安装并复用已有 `Balm 21.0.68`，自带完整中文汉化；提供多方块联动厨房（烹饪台、冰箱、烤箱、水槽与无脑烹饪书），与农夫乐事及十余款美食乐事拓展无缝联动，大幅提升做菜体验。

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
