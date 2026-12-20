# Unbound Mega v2 · Phase 0 交接

目标为 Minecraft 1.21.1、NeoForge 21.1.268 和 Java 21。仅在本模块执行 ModMind 托管构建，构建会运行 `phaseZeroTest` 离线 JVM 检查。成功时日志输出 `PHASE_ZERO_CHECKS_OK` 和断言数。

## 依赖与隔离

- `../unbound_mega_api/build/libs/unbound_mega_api-0.1.0.jar` 是独立文件依赖。消费端不会触发兄弟工程构建，也不会内嵌这个 JAR。
- 本次托管平台按名称和短名都没有解析到 Unbound，关系表为空。构建只读使用父包已锁定的 `../../mods/unbound-neoforge-1.21.1-0.18.2.jar`，核对 SHA-256 `3275c013635a52e5797f7e71ca94f5f3715a6d0f5541dfae7ce63d28a2b2f117`。仅将内包公开 API 类置于本模块临时编译目录。运行时需要父包提供完整 Unbound 及其依赖。
- 适配器只通过公开 API 查询或订阅。附属注册入口是 `compat.unbound.MegaAddon`。Unbound 只允许在 `UnboundAddon.register` 调用期间使用本附属的真实上下文注册重力。静态重力请求须在该窗口前提交，过期的新请求明确报错。数据包加载和重载在注册窗口之后，所以 JSON 中的重力与加压半径只作校验及存储，当前没有自动开启的重力区或持续供氧任务。对接与离港返回 `false`。

## 父包隔离验收

1. 使用新隔离存档和三个独立模组 Unbound、Unbound Mega API、Unbound Mega。先不加载样例，检查只读 provider 存在且条目为空，维度仅新增 `unbound_mega:orbital_space`。
2. 如需非空态，将 [样例包](../src/test/resources/phase0/pack.mcmeta) 所在的整个 `phase0` 目录放入隔离世界的 `datapacks` 目录，再执行 `/reload`。对应的 [定义](../src/test/resources/phase0/data/mega_test/unbound_mega/megastructures/observatory.json) 为 `mega_test:observatory`，槽位 2 原点为 (8192, 128, 0)。阶段初始为 0/2，当前缺铁块 64、玻璃 3,000,000,000。测试中使用占位翻译键和结构标识，未提供客户端语言包、结构或实体。样例与阶段进度互相独立。
3. 在没有月球发现和登陆记录的存档检查锁定态。任一玩家实际发现或登陆月球后，两名玩家应收到相同的永久解锁状态。已有相应记录的玩家登录时也会回查。单纯抵达由 `reached` 条件单独处理。原生日志键可配置为 `unbound:body/moon` 或 `unbound:shipyard`，查询先尝试原生路径，再尝试完整资源键。
4. 移除样例并重载，快照应回到空列表。重新加载同 ID 的样例可读回解锁记录。重启后记录保存在主世界 `data/unbound_mega_global.dat`。断开连接时客户端清空缓存，另一存档不会沿用上次的快照。
5. 如要验证失败回滚，可在隔离样例中制造重复槽位或无效物品 ID 后重载。整批应被拒绝，前一批有效定义继续工作。

## 数据边界

- 路径为 `data/<namespace>/unbound_mega/megastructures/<path>.json`，文件内 `id` 必须与路径一致。标题键按 `mega.<namespace>.<path>` 派生。列表按日志顺序、ID 排序，贡献显示前五名。
- 槽位从 0 开始，步长 4096，中心高度 128。相对甲板坐标 X、Z 取 -2048 至 2047，Y 取 -192 至 191。每批定义独占槽位，并校验整个槽位不超过世界边界。
- 阶段连续编号 1 至 1024，每阶段 1 至 128 项正整数材料。快照按下一未完成阶段计算长整型差额。加载器按最坏情况检查单包字节预算。行为配置仅保存，不执行产出。
- 本阶段未实现实际投料入口、结构放置、物流、领取、队伍权限或界面。离线测试直接调用状态记录方法，不向玩家暴露命令或客户端写入通道。
