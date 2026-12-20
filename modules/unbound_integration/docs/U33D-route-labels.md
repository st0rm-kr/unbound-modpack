# U33D · 工业专网航线标签

仅改 `unbound_integration` 客户端展示。`TerminalNames` 按维度 ID 本地化，缺译保留原 ID；`TerminalConsole` 分离分类、设备名和位置；`TerminalScreen` 在来源分组、设施、接收端、航线、删除确认和编辑选择中复用。取代 U20 的端点临时序号：源／端加 UUID 前八位，碰撞时补不同片段，悬停查完整 UUID。仅航线保留序号；专网快照没有轨号，不从排序推断。

按 OrbitU05A 提供的字段回归（非读档）：`源 ff392afb  月球  5 46 4` → `端 8384be6c  主世界  35 246 35  /  通用·木桶`。太阳系是来源分类，工业精炼站外运仓是设备名。

2026-12-15 托管构建 `d58b9d5c-434f-426e-be97-8960db5b2c64` 成功，退出码 0。共 1,158 项，含 [导航 27](../build/reports/u33d/navigation.txt)、[终端 117](../build/reports/u20/regression.txt)、[新增标签 25](../build/reports/u33d/route-labels.txt)。`U33DRegression` 调用 `RouteLabelRegression`，覆盖同维三木桶、同址仓储、刷新增删重排、碰撞、失联、未知维度及四档 GUI 估宽。未启动游戏或读写原档，整包画面由父工单验收。

本地 [导航基线](U33D-navigation.md) 为 `f2c95c06…`（82/82 主源码匹配源码包），未在模块内独立核对父包标记 `9c0eec2c…`。构建前后抽离终端显示相关类，其余 216 个类的汇总摘要一致。[运行 JAR](../build/libs/unbound_integration-0.1.0.jar) 596,282 字节，SHA-256 `035efa0580b6e35be7ffd2d4c873d4b65db856ebaf08ed5e40cdef1ae2cca920`。
