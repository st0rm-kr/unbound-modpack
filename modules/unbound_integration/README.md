# Unbound Integration v2

本模组为 Minecraft 1.21.1、NeoForge 和 Unbound 0.18.2 提供《无垠日志》。客户端和服务端应使用同版 JAR。右键日志或输入 `/ubguide` 打开路线。节点支持查看配方、追踪进度和领取个人奖励。`/ubguide stop` 优先取消巨构缺料追踪，再取消任务追踪。

## 路线和进度

[内置路线](src/main/resources/unbound_integration/journal.json) 包含 19 章、143 个节点。[资源生成脚本](journal.gradle) 校验它与[整包同步副本](docs/U37-guide.json) 逐字节一致，并生成两套语言键。服务端与客户端读取同一份内置目录。旧整合包中的外部 guide.json 不参与生成或加载。

持有目标记录背包中出现过的最大数量。合成、维度抵达、进度达成与使用物品由游戏事件和统计补充。个人存档沿用原文件名、节点 ID 和奖励收据。原金币奖励按相同数量改发绿宝石。售货箱任务检查持有记录与放置统计，实际销售结算不参与判定。

左下角默认按进度显示章节，可切换到全部章节。鼠标移到章节栏后滚动，切换不影响《星辰日志》的偏好。创造模式的「Unbound: 无垠开拓」依次收录日志、巨构和装备物品。

## 全服巨构

构建前需要已有的同级 unbound_mega_api 0.1.0 JAR。该 API 只用于编译和独立契约测试。客户端存在 Provider 时，《无垠日志》才显示巨构页。实际施工进度、贡献榜和缺料由 Provider 提供。JEI 查询和缺料追踪都在客户端执行。路线中的个人备料与抵达目标独立计算。

## 验证

托管 build 会运行 journalRegression、megaJournalWithApi、megaJournalWithoutApi 和 prefabPatchIntegrity。前两类测试使用独立 JVM，不能替代游戏内界面验收。参见[整包验收卡](docs/U37.md)。
