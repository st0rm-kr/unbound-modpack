# Round 3 · Wave 3A

NeoForge 1.21.1 · unbound_mega · [JAR](build/libs/unbound_mega-0.1.0.jar)

托管构建 test / check / build 通过，PhaseZero、PhaseThree、WaveTwo、2A、2B、2C、3A 通过。CheckStations 校验 20 个模板。兼容包外 Unbound 导入 0。

Wave 3B：菜单遥测 padDiagnostic 为本地化键，pairedPads 为配对数。钻机和虫洞共用轨道采集核心。

整合实测：新建站点，从同星地面测试 49,999/50,000 FE 和创造模式，第三人称检查轿厢；旋转视角检查预览、飞船与日环；测试气闸、太阳能、穿脱供氧服、Y<90 回收、戴森阶段 0/1 供电及光束。旧站未强制覆盖，避免破坏玩家设备。

## 文件清单

- 删除 src/main/java/dev/modmind/unbound_mega/machine/ElevatorBridge.java
- [tools/BuildStations.ps1](tools/BuildStations.ps1)
- [tools/CheckStations.ps1](tools/CheckStations.ps1)
- [src/main/java/dev/modmind/unbound_mega/client/render/PlacementPreviewRenderer.java](src/main/java/dev/modmind/unbound_mega/client/render/PlacementPreviewRenderer.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/ShuttleFlightManager.java](src/main/java/dev/modmind/unbound_mega/client/render/ShuttleFlightManager.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/OrbitalClient.java](src/main/java/dev/modmind/unbound_mega/client/render/OrbitalClient.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/OrbitalSkyEffects.java](src/main/java/dev/modmind/unbound_mega/client/render/OrbitalSkyEffects.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/MachineRenderer.java](src/main/java/dev/modmind/unbound_mega/client/render/MachineRenderer.java)
- [src/main/java/dev/modmind/unbound_mega/client/render/ElevatorCabinEntityRenderer.java](src/main/java/dev/modmind/unbound_mega/client/render/ElevatorCabinEntityRenderer.java)
- [src/main/java/dev/modmind/unbound_mega/machine/ElevatorCabinEntity.java](src/main/java/dev/modmind/unbound_mega/machine/ElevatorCabinEntity.java)
- [src/main/java/dev/modmind/unbound_mega/machine/MachineEntity.java](src/main/java/dev/modmind/unbound_mega/machine/MachineEntity.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Footprint.java](src/main/java/dev/modmind/unbound_mega/machine/Footprint.java)
- [src/main/java/dev/modmind/unbound_mega/machine/Machines.java](src/main/java/dev/modmind/unbound_mega/machine/Machines.java)
- [src/main/java/dev/modmind/unbound_mega/machine/PortBuffers.java](src/main/java/dev/modmind/unbound_mega/machine/PortBuffers.java)
- [src/main/java/dev/modmind/unbound_mega/machine/CosmosNetwork.java](src/main/java/dev/modmind/unbound_mega/machine/CosmosNetwork.java)
- [src/main/java/dev/modmind/unbound_mega/core/OrbitalRules.java](src/main/java/dev/modmind/unbound_mega/core/OrbitalRules.java)
- [src/main/java/dev/modmind/unbound_mega/core/realm/OrbitalZoneBuilder.java](src/main/java/dev/modmind/unbound_mega/core/realm/OrbitalZoneBuilder.java)
- [src/main/java/dev/modmind/unbound_mega/compat/unbound/UnboundAdapterImpl.java](src/main/java/dev/modmind/unbound_mega/compat/unbound/UnboundAdapterImpl.java)
- [src/test/java/dev/modmind/unbound_mega/PhaseZeroChecks.java](src/test/java/dev/modmind/unbound_mega/PhaseZeroChecks.java)
- [src/test/java/dev/modmind/unbound_mega/PhaseThreeChecks.java](src/test/java/dev/modmind/unbound_mega/PhaseThreeChecks.java)
- [src/test/java/dev/modmind/unbound_mega/WaveTwoChecks.java](src/test/java/dev/modmind/unbound_mega/WaveTwoChecks.java)
- [src/test/java/dev/modmind/unbound_mega/Wave3AChecks.java](src/test/java/dev/modmind/unbound_mega/Wave3AChecks.java)
- [src/main/resources/assets/unbound_mega/lang/en_us.json](src/main/resources/assets/unbound_mega/lang/en_us.json)
- [src/main/resources/assets/unbound_mega/lang/zh_cn.json](src/main/resources/assets/unbound_mega/lang/zh_cn.json)
- [src/main/resources/data/unbound_mega/structure/drill/shaft.nbt](src/main/resources/data/unbound_mega/structure/drill/shaft.nbt)
- [src/main/resources/data/unbound_mega/structure/drill/well.nbt](src/main/resources/data/unbound_mega/structure/drill/well.nbt)
- [src/main/resources/data/unbound_mega/structure/forge/chamber.nbt](src/main/resources/data/unbound_mega/structure/forge/chamber.nbt)
- [src/main/resources/data/unbound_mega/structure/forge/constraint.nbt](src/main/resources/data/unbound_mega/structure/forge/constraint.nbt)
- [src/main/resources/data/unbound_mega/structure/forge/sanctum.nbt](src/main/resources/data/unbound_mega/structure/forge/sanctum.nbt)
- [src/main/resources/data/unbound_mega/structure/hub/canopy.nbt](src/main/resources/data/unbound_mega/structure/hub/canopy.nbt)
- [src/main/resources/data/unbound_mega/structure/hub/deck.nbt](src/main/resources/data/unbound_mega/structure/hub/deck.nbt)
- [src/main/resources/data/unbound_mega/structure/jupiter/ring.nbt](src/main/resources/data/unbound_mega/structure/jupiter/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/jupiter/well.nbt](src/main/resources/data/unbound_mega/structure/jupiter/well.nbt)
- [src/main/resources/data/unbound_mega/structure/mars/ring.nbt](src/main/resources/data/unbound_mega/structure/mars/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/mars/well.nbt](src/main/resources/data/unbound_mega/structure/mars/well.nbt)
- [src/main/resources/data/unbound_mega/structure/mercury/ring.nbt](src/main/resources/data/unbound_mega/structure/mercury/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/mercury/well.nbt](src/main/resources/data/unbound_mega/structure/mercury/well.nbt)
- [src/main/resources/data/unbound_mega/structure/moon/ring.nbt](src/main/resources/data/unbound_mega/structure/moon/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/moon/well.nbt](src/main/resources/data/unbound_mega/structure/moon/well.nbt)
- [src/main/resources/data/unbound_mega/structure/sun/dome.nbt](src/main/resources/data/unbound_mega/structure/sun/dome.nbt)
- [src/main/resources/data/unbound_mega/structure/sun/frame.nbt](src/main/resources/data/unbound_mega/structure/sun/frame.nbt)
- [src/main/resources/data/unbound_mega/structure/sun/ring.nbt](src/main/resources/data/unbound_mega/structure/sun/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/wormhole/ring.nbt](src/main/resources/data/unbound_mega/structure/wormhole/ring.nbt)
- [src/main/resources/data/unbound_mega/structure/wormhole/tap.nbt](src/main/resources/data/unbound_mega/structure/wormhole/tap.nbt)
- [src/main/resources/data/unbound_mega/unbound_mega/megastructures/earth_orbital_hub.json](src/main/resources/data/unbound_mega/unbound_mega/megastructures/earth_orbital_hub.json)
- [src/main/resources/data/unbound_mega/unbound_mega/megastructures/jupiter_harvester.json](src/main/resources/data/unbound_mega/unbound_mega/megastructures/jupiter_harvester.json)
- [src/main/resources/data/unbound_mega/unbound_mega/megastructures/mars_harvester.json](src/main/resources/data/unbound_mega/unbound_mega/megastructures/mars_harvester.json)
- [src/main/resources/data/unbound_mega/unbound_mega/megastructures/mercury_harvester.json](src/main/resources/data/unbound_mega/unbound_mega/megastructures/mercury_harvester.json)
- [src/main/resources/data/unbound_mega/unbound_mega/megastructures/moon_harvester.json](src/main/resources/data/unbound_mega/unbound_mega/megastructures/moon_harvester.json)
- [src/main/resources/data/unbound_mega/unbound_mega/megastructures/stellar_forge.json](src/main/resources/data/unbound_mega/unbound_mega/megastructures/stellar_forge.json)
- [src/main/resources/data/unbound_mega/unbound_mega/megastructures/sun_dyson_ring.json](src/main/resources/data/unbound_mega/unbound_mega/megastructures/sun_dyson_ring.json)
