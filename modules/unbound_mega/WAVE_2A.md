# Unbound Mega · Round 2 Wave 2A

Minecraft 1.21.1 · NeoForge · unbound_mega

## 验证

- 托管构建 e052a505-169e-4405-a150-3ef45e0a7187：:phaseZeroTest、:test、:build 通过，BUILD SUCCESSFUL in 12s。
- [JAR](build/libs/unbound_mega-0.1.0.jar) · 609772 字节 · SHA-256 D3CD9799A7DE62A35FF32B70A25C3524A08006C7BF17CF04E5DA609FA7DF8258
- 93 个资源 JSON；Wave 2 校验 7 个站内生产核心及模板空间。原七个定义的 16 个模板仍由 PhaseThreeChecks 检查；新建 4 个模板一并纳入 WaveTwoChecks 的阻挡扫描。兼容包外 me.moltea.unbound 导入为 0。
- WAVE_2A_OK：发现与立项读写、重复蓝图与轨道拒绝、矿池、批量边界、频道轮询与维度隔离、熔炉、锚点。WAVE_2A_DEFINITION_OK：动态枢纽槽位 19 与非法轨道拒绝。原有 5 配方 × 3 速度及暂停恢复通过。

## 接口与整合验收

- [CosmosNetwork](src/main/java/dev/modmind/unbound_mega/machine/CosmosNetwork.java) 内嵌六种载荷。Wave 2B 接入 shuttle 回调和 MachineEntity.lastPulseTick()；Wave 2C 接替 show 回调和 MachineScreen。沙盘按左右键按钮切换天体，点击空轨道立项，点击已有工程聚焦。物流坪填写频道后点击供给或需求，供给侧每趟 1000 FE、最多 64 件。锚点普通右键打开库存，潜行右键登站。
- 建议在整合包测试世界先实际使用望远镜、前往下界和末地并检查另一位玩家的索引，再用 `/ubmega discover_all`、`/ubmega commission unbound:earth LOW_ORBIT unbound_mega:orbital_harvester`、`/ubmega complete_all` 检查建站和聚焦。给采集核心接入 FE；检查 40 刻脉冲、满仓、跨区块频道、锚点、重启及代理能力。
- 仅模块测试，未启动整合包或实测客户端、多人联机及第三方设备。离线编译类路径未含 JEI/Jade，未注册插件；预留 MachineEntity.describeStatus()、MultiblockProxyBlock.displayName()、ForgeProcess.RECIPES。新机器模型引用现有资源，非定制美术。动态区使用 OrbitalZone 配置；Unbound 启动期重力注册仍使用原内置定义，动态区实际重力需整合实测。

## 本轮写入文件

工作台基线核对：以下 69 个文件加本清单共 70 项变化。另有 13 个既有结构模板重新生成但字节未变，未列入差异。

- [src/main/java/dev/modmind/unbound_mega/client/ClientJournal.java](src/main/java/dev/modmind/unbound_mega/client/ClientJournal.java)
- [src/main/java/dev/modmind/unbound_mega/client/HolotableScreen.java](src/main/java/dev/modmind/unbound_mega/client/HolotableScreen.java)
- [src/main/java/dev/modmind/unbound_mega/client/MachineScreen.java](src/main/java/dev/modmind/unbound_mega/client/MachineScreen.java)
- [src/main/java/dev/modmind/unbound_mega/client/TargetScreen.java](src/main/java/dev/modmind/unbound_mega/client/TargetScreen.java)
- [src/main/java/dev/modmind/unbound_mega/compat/unbound/UnboundAdapterImpl.java](src/main/java/dev/modmind/unbound_mega/compat/unbound/UnboundAdapterImpl.java)
- [src/main/java/dev/modmind/unbound_mega/core/journal/JournalSnapshots.java](src/main/java/dev/modmind/unbound_mega/core/journal/JournalSnapshots.java)
- [src/main/java/dev/modmind/unbound_mega/core/MegaCommands.java](src/main/java/dev/modmind/unbound_mega/core/MegaCommands.java)
- [src/main/java/dev/modmind/unbound_mega/core/MegaServer.java](src/main/java/dev/modmind/unbound_mega/core/MegaServer.java)
- [src/main/java/dev/modmind/unbound_mega/core/Projects.java](src/main/java/dev/modmind/unbound_mega/core/Projects.java)
- [src/main/java/dev/modmind/unbound_mega/core/realm/OrbitalZoneBuilder.java](src/main/java/dev/modmind/unbound_mega/core/realm/OrbitalZoneBuilder.java)
- [src/main/java/dev/modmind/unbound_mega/core/realm/OrbitalZones.java](src/main/java/dev/modmind/unbound_mega/core/realm/OrbitalZones.java)
- [src/main/java/dev/modmind/unbound_mega/core/state/CommissionedProject.java](src/main/java/dev/modmind/unbound_mega/core/state/CommissionedProject.java)
- [src/main/java/dev/modmind/unbound_mega/core/state/GlobalMegaState.java](src/main/java/dev/modmind/unbound_mega/core/state/GlobalMegaState.java)
- [src/main/java/dev/modmind/unbound_mega/core/travel/TravelNetwork.java](src/main/java/dev/modmind/unbound_mega/core/travel/TravelNetwork.java)
- [src/main/java/dev/modmind/unbound_mega/core/type/MantleDrill.java](src/main/java/dev/modmind/unbound_mega/core/type/MantleDrill.java)
- [src/main/java/dev/modmind/unbound_mega/core/type/MegastructureType.java](src/main/java/dev/modmind/unbound_mega/core/type/MegastructureType.java)
- [src/main/java/dev/modmind/unbound_mega/core/type/OrbitalHarvester.java](src/main/java/dev/modmind/unbound_mega/core/type/OrbitalHarvester.java)
- [src/main/java/dev/modmind/unbound_mega/core/type/PlanetYields.java](src/main/java/dev/modmind/unbound_mega/core/type/PlanetYields.java)
- [src/main/java/dev/modmind/unbound_mega/core/type/WormholeTap.java](src/main/java/dev/modmind/unbound_mega/core/type/WormholeTap.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Anchors.java](src/main/java/dev/modmind/unbound_mega/machine/Anchors.java)
- [src/main/java/dev/modmind/unbound_mega/machine/CosmosNetwork.java](src/main/java/dev/modmind/unbound_mega/machine/CosmosNetwork.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Footprint.java](src/main/java/dev/modmind/unbound_mega/machine/Footprint.java)
- [src/main/java/dev/modmind/unbound_mega/machine/ForgeProcess.java](src/main/java/dev/modmind/unbound_mega/machine/ForgeProcess.java)
- [src/main/java/dev/modmind/unbound_mega/machine/GlobalLogisticsNetwork.java](src/main/java/dev/modmind/unbound_mega/machine/GlobalLogisticsNetwork.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Logistics.java](src/main/java/dev/modmind/unbound_mega/machine/Logistics.java)
- [src/main/java/dev/modmind/unbound_mega/machine/LogisticsMode.java](src/main/java/dev/modmind/unbound_mega/machine/LogisticsMode.java)
- [src/main/java/dev/modmind/unbound_mega/machine/MachineBlock.java](src/main/java/dev/modmind/unbound_mega/machine/MachineBlock.java)
- [src/main/java/dev/modmind/unbound_mega/machine/MachineEntity.java](src/main/java/dev/modmind/unbound_mega/machine/MachineEntity.java)
- [src/main/java/dev/modmind/unbound_mega/machine/MachineMenu.java](src/main/java/dev/modmind/unbound_mega/machine/MachineMenu.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Machines.java](src/main/java/dev/modmind/unbound_mega/machine/Machines.java)
- [src/main/java/dev/modmind/unbound_mega/machine/MultiblockProxyBlock.java](src/main/java/dev/modmind/unbound_mega/machine/MultiblockProxyBlock.java)
- [src/main/java/dev/modmind/unbound_mega/machine/MultiblockProxyEntity.java](src/main/java/dev/modmind/unbound_mega/machine/MultiblockProxyEntity.java)
- [src/main/java/dev/modmind/unbound_mega/machine/PortBuffers.java](src/main/java/dev/modmind/unbound_mega/machine/PortBuffers.java)
- [src/main/java/dev/modmind/unbound_mega/ModMindEntry.java](src/main/java/dev/modmind/unbound_mega/ModMindEntry.java)
- [src/main/resources/assets/unbound_mega/blockstates/command_holotable.json](src/main/resources/assets/unbound_mega/blockstates/command_holotable.json)
- [src/main/resources/assets/unbound_mega/blockstates/mantle_drill_anchor.json](src/main/resources/assets/unbound_mega/blockstates/mantle_drill_anchor.json)
- [src/main/resources/assets/unbound_mega/blockstates/planetary_logistics_pad.json](src/main/resources/assets/unbound_mega/blockstates/planetary_logistics_pad.json)
- [src/main/resources/assets/unbound_mega/blockstates/rift_tap_anchor.json](src/main/resources/assets/unbound_mega/blockstates/rift_tap_anchor.json)
- [src/main/resources/assets/unbound_mega/lang/en_us.json](src/main/resources/assets/unbound_mega/lang/en_us.json)
- [src/main/resources/assets/unbound_mega/lang/zh_cn.json](src/main/resources/assets/unbound_mega/lang/zh_cn.json)
- [src/main/resources/assets/unbound_mega/models/block/command_holotable.json](src/main/resources/assets/unbound_mega/models/block/command_holotable.json)
- [src/main/resources/assets/unbound_mega/models/block/mantle_drill_anchor.json](src/main/resources/assets/unbound_mega/models/block/mantle_drill_anchor.json)
- [src/main/resources/assets/unbound_mega/models/block/planetary_logistics_pad.json](src/main/resources/assets/unbound_mega/models/block/planetary_logistics_pad.json)
- [src/main/resources/assets/unbound_mega/models/block/rift_tap_anchor.json](src/main/resources/assets/unbound_mega/models/block/rift_tap_anchor.json)
- [src/main/resources/assets/unbound_mega/models/item/command_holotable.json](src/main/resources/assets/unbound_mega/models/item/command_holotable.json)
- [src/main/resources/assets/unbound_mega/models/item/mantle_drill_anchor.json](src/main/resources/assets/unbound_mega/models/item/mantle_drill_anchor.json)
- [src/main/resources/assets/unbound_mega/models/item/planetary_logistics_pad.json](src/main/resources/assets/unbound_mega/models/item/planetary_logistics_pad.json)
- [src/main/resources/assets/unbound_mega/models/item/rift_tap_anchor.json](src/main/resources/assets/unbound_mega/models/item/rift_tap_anchor.json)
- [src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json](src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json)
- [src/main/resources/data/unbound_mega/loot_table/blocks/command_holotable.json](src/main/resources/data/unbound_mega/loot_table/blocks/command_holotable.json)
- [src/main/resources/data/unbound_mega/loot_table/blocks/mantle_drill_anchor.json](src/main/resources/data/unbound_mega/loot_table/blocks/mantle_drill_anchor.json)
- [src/main/resources/data/unbound_mega/loot_table/blocks/planetary_logistics_pad.json](src/main/resources/data/unbound_mega/loot_table/blocks/planetary_logistics_pad.json)
- [src/main/resources/data/unbound_mega/loot_table/blocks/rift_tap_anchor.json](src/main/resources/data/unbound_mega/loot_table/blocks/rift_tap_anchor.json)
- [src/main/resources/data/unbound_mega/recipe/command_holotable.json](src/main/resources/data/unbound_mega/recipe/command_holotable.json)
- [src/main/resources/data/unbound_mega/recipe/mantle_drill_anchor.json](src/main/resources/data/unbound_mega/recipe/mantle_drill_anchor.json)
- [src/main/resources/data/unbound_mega/recipe/planetary_logistics_pad.json](src/main/resources/data/unbound_mega/recipe/planetary_logistics_pad.json)
- [src/main/resources/data/unbound_mega/recipe/rift_tap_anchor.json](src/main/resources/data/unbound_mega/recipe/rift_tap_anchor.json)
- [src/main/resources/data/unbound_mega/structure/drill/shaft.nbt](src/main/resources/data/unbound_mega/structure/drill/shaft.nbt)
- [src/main/resources/data/unbound_mega/structure/drill/well.nbt](src/main/resources/data/unbound_mega/structure/drill/well.nbt)
- [src/main/resources/data/unbound_mega/structure/sun/dome.nbt](src/main/resources/data/unbound_mega/structure/sun/dome.nbt)
- [src/main/resources/data/unbound_mega/structure/sun/frame.nbt](src/main/resources/data/unbound_mega/structure/sun/frame.nbt)
- [src/main/resources/data/unbound_mega/structure/sun/ring.nbt](src/main/resources/data/unbound_mega/structure/sun/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/wormhole/ring.nbt](src/main/resources/data/unbound_mega/structure/wormhole/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/wormhole/tap.nbt](src/main/resources/data/unbound_mega/structure/wormhole/tap.nbt)
- [src/test/java/dev/modmind/unbound_mega/PhaseThreeChecks.java](src/test/java/dev/modmind/unbound_mega/PhaseThreeChecks.java)
- [src/test/java/dev/modmind/unbound_mega/PhaseZeroChecks.java](src/test/java/dev/modmind/unbound_mega/PhaseZeroChecks.java)
- [src/test/java/dev/modmind/unbound_mega/Wave2AChecks.java](src/test/java/dev/modmind/unbound_mega/Wave2AChecks.java)
- [src/test/java/dev/modmind/unbound_mega/WaveTwoChecks.java](src/test/java/dev/modmind/unbound_mega/WaveTwoChecks.java)
- [tools/BuildStations.ps1](tools/BuildStations.ps1)
