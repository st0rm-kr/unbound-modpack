# Phase 0 契约约定

## 定义与进度

`definition.MegastructureDef` 对应架构 §4.1。宿主、维度、结构模板、物品和贴图使用资源 ID，解析和存在性检查由引擎处理。`compat.UnlockCondition` 保留数据包中的 mode、condition 和 target，适配器和定义共用同一类型。

- `OrbitalZone.slotIndex` 从 0 开始。建造框使用分区原点的相对方块坐标，包含两端，构造时冻结可变坐标。
- `StageSpec.stage` 从 1 连续编号，`currentStage` 表示已完成的阶段数，0 表示尚未竣工任何阶段。
- 建材总需求、日志缺口和贡献分值均为 `long`。列表保留调用方排序并进行防御性复制。
- 天空盒光束颜色使用 `#RRGGBB`。无产出时允许空列表及零周期。产出配置只描述参数。

## 接入点

- `compat.UnboundPort` 对应 §3.1 的 14 个方法。天体的太空维度与可降落维度分开表达，无目的地时后者为 `Optional.empty()`。星舰句柄仅供服务端即时对接，不能保存到日志或持久化状态。
- `compat.NoopUnboundPort` 不保存回调、不触发事件。测试可继承并按需覆盖。实际适配器由引擎注入。
- `compat.DysonPort` 读写全服太阳帆总数及按节点 ID 区分的已完成壳层单位数，均为非负 `long`。引擎选择唯一的存储实现。
- 类型按 `typeId()` 注册，行为按资源 ID 注册。重复 ID 应拒绝，未找到时返回空值。生命周期回调使用 `MegaContext`，遥测使用只读的 `MegaReadView`。
- 引擎启动时调用 `MegaJournalProvider.register`。再次注册替换旧供应者，禁止传入空引用。快照不含玩家权限或操作入口。
