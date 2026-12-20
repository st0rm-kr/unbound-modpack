# Unbound Equipment v2 · 模组侧交接

目标环境为 Minecraft 1.21.1、NeoForge 21.1.268、Unbound 0.18.2、GeckoLib 4.9.6。沿用项目的 Gradle 产物版本 0.1.0。旧物品已移除，历史存档中对应的物品没有自动迁移逻辑。

## 接口核验

对本地 Unbound 外层 JAR 的 META-INF/jarjar/unbound_pack.jar 与构建目录提取副本计算 SHA-256，两者均为 F86CF7966EF88B57A55D9CF84982D66F6092809230B17B060D0DF159DF76F1A3。
通过 JDK 21 javap 核对以下签名及 NeoForgePlatform.addons 的扫描逻辑。NeoForge 从模组文件的类扫描结果发现直接实现 UnboundAddon 的类，调用无参构造函数。Addons.open 仅在本模组的注册回调期间接受当前上下文。

- UnboundAddon.register(AddonContext) 返回 void。AddonContext.namespace() 返回 String，id(String) 返回 ResourceLocation。
- Spacesuit.addModule(AddonContext, String, SuitModuleSpec) 返回 ResourceLocation。SuitModuleSpec.of(ResourceLocation) 延后解析物品。Spacesuit.modules(LivingEntity) 返回 List<ItemStack>。
- Spacesuit.worn(LivingEntity) 返回 boolean。charge 和 oxygen 接收 LivingEntity，返回 int。setCharge(LivingEntity,int) 限服务端。
- LifeEvents.CLIMATE 的 ClimateFelt.modify(ServerPlayer,float,float) 返回 float。OXYGEN_USE 的 OxygenUse.modify(LivingEntity,int) 返回 int。
- Environment.gravity(Entity)、localHeat(ServerPlayer)、acidity(ServerPlayer) 返回 float。breathable(ServerLevel,Vec3)、breathes(LivingEntity) 返回 boolean。
- Ships.of(Player) 返回 Entity。Travel.destinationOf(ResourceKey<Level>) 返回 Destination，本模组不注册目的地。

## 玩法和整合验收

1. 用独立测试存档检查模组载入、原生宇航服改装菜单中的五个扩展项、原生供氧和电量。模块按需从宿主直接取电。热盾按实际耗氧请求累计，每四单位消耗一单位。
2. 给装备改装台接入 FE。缓冲上限 2000 万 FE，每刻最多转入 5 万 FE。胸甲上限 1000 万 FE，扫描仪上限 20 万 FE。胸甲每五刻向随身扫描仪各补充最多 2500 FE。
3. 将胸甲放入主槽。拖动、Shift 点击、互换、关闭重开、破坏方块并重新放置，确认六个槽位按原位置随胸甲保存，重复类型被拒绝。扫描仪仅使用充电槽。
4. V 切换面罩，G 切换推进。沿视线前后移动，左右平移，跳跃上升，潜行下降。低重力下按住跳跃缓降。B 沿视线搜索 4 至 10 格落点，上下各容许两格。检查草丛、断崖、低顶、实墙、液体、危险地面、断电和乘船。
5. 右键扫描消耗 1000 FE，半径 12 格，最多 12 个目标，显示 6 秒。可通过 unbound_equipment:sonar_targets 方块标签调整目标。
6. 在真空、冷热、酸性环境及水下分别对照全套与缺件状态。用原版光照和实际光影包检查面罩、核心、环翼和改装台投影。
7. 整合包侧校准五种材料配方产量与恒星熔炉进度。当前 JSON 提供独立合成路径，未写入其他模组或整合包。

## 验证范围

托管构建任务 d59ea6dd-9963-4100-8fe3-d17d2065aaf5 成功。6 项逻辑测试和 2 项资源测试通过。产物 SHA-256 为 FD5EEDBFD3177190A1C83238A6DA055AB3F5C378F756BF665BE68A6BDFA97E6D。
托管客户端和服务端未获得本项目的游戏会话。以上游戏内验收步骤尚待执行。当前模组知识库索引为空，无法独立核对上级工作台的路线 A 全文。
