# Pocket Bosses · 口袋首领

适用于 Minecraft Java 1.21.1、NeoForge 21.1.268 和 Java 21。客户端与服务端均需安装 Pocket Bosses。运行时只要求 Minecraft 与 NeoForge。JUnit 依赖仅供开发测试。

## 收集与战斗

- 首次击败每种首领时，击杀者和 48 格内实际造成伤害的参与者各获得一枚专属宠物蛋。再次击败时，每人独立判定，默认概率 15%。宠物蛋可以赠送，使用者成为主人。
- 对方块使用蛋来孵化。右键宠物切换跟随和坐下，潜行右键选择主宠并查看状态。喂熟肉、金苹果、附魔金苹果、紫颂果、烈焰粉或浮冰可恢复生命并获得成长奖励。
- 按 O 或使用首领图鉴。点击左上角切换来源，点击卡片查看详情，把鼠标移到技能行查看效果。图鉴选择同种宠物时优先距离近的个体，潜行右键可指定个体。
- 被动在 16 格内生效，HUD 和 V 键技能的范围为 24 格。各自在范围内优先选择指定个体，再选同种主宠，最后选最近的跟随宠物。坐下、昏迷和复活中的宠物不参与选择。仅外观模式会停用被动和战斗。
- 图鉴由书和紫水晶碎片无序合成。

## 昏迷与复活

1. 宠物生命耗尽时，会掉落一件「昏迷的首领」`pocketbosses:dormant_boss_core`。它保留原宠物的名字、主人、UUID、成长、装备、染色、坐姿和技能冷却。**请及时拾取**。按 Q 能正常丢弃，它会被火烧毁、随时间消失或掉入虚空丢失。
2. 手持它右键地面，宠物就会躺下。放置失败不消耗物品。此时宠物不会移动或参战，也不会受到普通伤害。主人可在复活开始前按住 Shift 右键收回。背包已满时，物品会落在主人脚边。
3. 手持金苹果右键昏迷的宠物，消耗一个金苹果。金色光柱出现，宠物缓缓升起、转身、睁眼。70 游戏刻后（正常速度下为 3.5 秒），宠物满血苏醒并恢复跟随。途中保存退出后，重新加载会接着剩余时间复活。

可在通用配置中将 `revivalCatalyst` 改为其他物品 ID，默认值为 `minecraft:golden_apple`。空手右键昏迷的宠物可查看当前所需物品。

## 数据包与配置

项目使用 [架构说明](docs/ARCHITECTURE.md) 中的实体注册表与来源模组双重判定。内置列表见 [32 项清单](docs/ROSTER.md)。配置文件由 NeoForge 在运行实例生成。

| 配置 | 用途 |
| --- | --- |
| `pocketbosses-common.toml` | `repeatKillEggDropChance`、`autoSupportTaggedBosses`、`revivalCatalyst` 以及生命、攻击、护甲、速度和冷却倍率 |
| `pocketbosses-client.toml` | `showPetHud`、`emissiveEyes` |

`allowUltimateTerrainDamage` 默认关闭。当前技能实现不破坏方块，此字段保留给将来的地形效果。开启标签后备时读取 `#c:bosses` 和 `#neoforge:bosses`。未匹配的实体根据名称推断元素并复用已有外形和技能。

数据包在 `data/<命名空间>/pocket_bosses/<文件名>.json` 声明条目，按 `entityId` 添加或替换。下面的示例仅展示格式，未装入默认名单。

```json
{
  "sourceModId": "minecraft",
  "entityId": "minecraft:ravager",
  "signature": "netherite_monstrosity",
  "health": 36,
  "attack": 5,
  "armor": 4,
  "speed": 0.30,
  "cooldown": 480
}
```

`signature` 选择造型、元素、被动和终极技能组合。冷却单位为游戏刻。缺省时使用该造型的冷却。执行 `/reload` 后用 `/pocketbosses active` 查看生效名单。新增条目取对应实体的语言名称。

## 管理员验收

权限等级 2 可执行以下指令。

```text
/pocketbosses active
/pocketbosses egg minecraft:warden
/pocketbosses core minecraft:ender_dragon
/pocketbosses unlock_all
/pocketbosses reset_cd
```

单独加载模组时应显示 4 种首领。外部模组的实体 ID 与版本需要在装有对应模组的测试实例对照检查。[三分之四视角](docs/previews/quarter.png)、[正面](docs/previews/front.png)和[侧面](docs/previews/side.png)由测试读取 ModelPart 的顶点与 UV 绘制，供检查静态造型。游戏内发光效果、动作和界面需要在客户端核对。

## 开发

[成长数据](src/main/java/dev/modmind/pocketbosses/api/PetProgressionData.java)、[装备](src/main/java/dev/modmind/pocketbosses/api/PetEquipmentInventory.java)与[宠物快照](src/main/java/dev/modmind/pocketbosses/api/PetSnapshotComponent.java)使用不可变更新。修改后使用返回的新值。食物扩展由 `PetFoods.INSTANCE` 注册，技能扩展由 `Skills.register` 注册。预留的副技能和协同技能槽尚无单独按键。

托管构建包含 JUnit。开发服务器选用 GameTest 目标，覆盖联机参与、主宠、正常丢弃、昏迷收回和复活读档。测试类与结构在发布 JAR 中排除。
