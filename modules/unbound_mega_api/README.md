# Unbound Mega API

Minecraft 1.21.1 · NeoForge 21.1.268 · Java 21 · `unbound_mega_api`

Phase 0 只提供公共契约。根包为 `dev.modmind.unbound_mega_api`。引擎负责实现端口、注册表、数据加载与持久化，日志端只读取快照。API 不依赖任何第三方内容模组。

## 接入

先在本模块执行 ModMind 托管构建。同级消费者以普通文件依赖引用 `../unbound_mega_api/build/libs/unbound_mega_api-0.1.0.jar`，各自独立构建。不要引用源码包，不要把 API 类或 JAR 复制进消费者。运行时由父包单独提供 API JAR。

日志接入方应先隔离 API 模组缺席的情况。API 存在时，`MegaJournalProvider.current()` 初始为空。引擎注册供应者后才显示入口。供应者未取得当前世界的数据时可返回 `MegaJournalSnapshot.empty()`。

- [公共签名](docs/PUBLIC-API.txt) 由 Java 21 的 `javap -public` 从 0.1.0 二进制包导出。
- [字段与生命周期](docs/idea.md) 说明跨模块的数据约定。
- [契约检查](src/contractTest/java/dev/modmind/unbound_mega_api/ContractCheck.java) 由托管构建的 `check` 阶段执行。测试使用单独的 JVM 加载二进制包，结果写入 `build/reports/contract-check.txt`，不会启动客户端或服务端。
