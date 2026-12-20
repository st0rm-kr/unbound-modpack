# R10 · Prefab Custom Addon 专服首登

## 返修交付 · 2026-12-16

**请用 `build/libs/unbound_integration-0.1.0.jar` 复验**，SHA-256 为 `27153dc8806e8d997cf09c6d623396a13dd4af5a9d14802759044d3b5818d5e8`。原工单 `02faa4af-b2a2-4158-8f25-faa8c2c3931d` 的首版 `9bc6c2f4` 已在整包首登失败。下方保留首版和首次核验记录。

主工作台的 56 JAR 专服 `dcad90e0-2cc5-44c1-beec-d19307f441c6` 在 09:00:30 首登时，`PrefabCustomAddon.onPlayerLoggedIn:443` 触发类变换。ASM 合并栈帧时，`TransformerClassWriter.getCommonSuperClass` 解析了客户端 `Minecraft`，触发 `RuntimeDistCleaner` 拒载。首版的 16 项检查只测到取消回调，未覆盖回调执行前的失败。

本次沿用下文同一只读输入，构建及检查前后完整 SHA-256 一致。原有插件仍只在物理专服按 `prefab_custom_addon`、FML 版本 `2.7.1` 和完整哈希动态选取。原 Mixin 改作标记，`preApply` 再核对选取结果、Mixin 全名、目标类和私有静态方法 `resolveGameDir()Ljava/nio/file/Path;`。清掉原指令、帧、异常表、局部变量表及其注解后，仅生成原回退值 `FMLPaths.GAMEDIR.get()`。未改登录、偏好、同步或日志处理。

| 验证 | 结果 |
| --- | --- |
| 托管构建 `32ed57de-2b66-40eb-b32c-695c53767ceb` | 22 秒成功，29 项中执行 23 项，6 项已是最新。生产代码、隔离检查、JAR、既有回归及 `check` 通过。 |
| 独立 `R10PrefabCheck` | 托管 JDK 21 加 `-Xverify:all`，使用成品、`build/classes/java/u05` 和项目已解析的加载器及库。附属只作文件输入。28 项通过，退出码 0。 |
| 原始类对照 | 保留调试表读取实物。存在 `mc` 局部变量及异常处理器。在无客户端类的环境中，整类 `COMPUTE_FRAMES` 如预期因缺少 `net/minecraft/client/Minecraft` 失败。 |
| 变换后 | 调用成品插件的 `preApply` 后，用相同 ASM 写出整类并重读。无客户端引用，仅余 `GETSTATIC GAMEDIR`、`INVOKEVIRTUAL get`、`ARETURN`。异常表和局部表为空，最大栈深 1，局部槽 0。隔离加载该类，实际调用两次，均返回 FML 游戏目录。 |
| 边界和成品 | 其他字段及方法不变。客户端、缺附属、异版本、异哈希、不可读路径不启用。其他 Mixin、类、访问标志和方法描述符不改写。成品 312 项、源码包 154 项，无检查类、附属实现或嵌套 JAR。构建脚本、关系、依赖、加载元数据及 Mixin 配置哈希不变。 |

**待主工作台验证**　本模块没有启动游戏。上述检查直接调用插件，未运行完整的 NeoForge 织入和登录流程。请在有、无偏好文件的冷服分别首登并重连，确认玩家能进入、无对应侧别错误，复核同步和偏好持久化。

---

## 首版记录（已由上方返修替代）

**本模块已完成精确专服兼容，整包首登待主工作台实测。** Minecraft 1.21.1、NeoForge 21.1.268、命名空间 `unbound_integration` 保持不变。下方保留了首次核验受阻时的记录。主工作台随后提供了已由父项目托管锁和分发哈希核验的实物，解除了输入阻塞。

## 精确版本与调用链

只读输入为 `build/r10-pack-input/prefab-custom-addon-3.0.0.jar`。构建和隔离检查前后的 SHA-256 均为 `6fd777f166642d7faeeaa80dbc149ae1c3fdf07d1d2bb36c617413a5315eaf34`。该文件未加入 Gradle、运行类路径或模块发行包。

| 读取位置 | 实际结果 |
| --- | --- |
| `META-INF/MANIFEST.MF` 的 `Implementation-Version` | `3.0.0` |
| `META-INF/neoforge.mods.toml` 中唯一的模组入口 | `prefab_custom_addon`，`2.7.1` |
| 本工程 FML 4.0.45 的 `ModFileParser.modsTomlParser` 解析结果 | `getMods().get(0).getVersion()` 和 `IModFileInfo.versionString()` 实测均为 `2.7.1` |

该版本 `ModFileInfo.versionString()` 取第一个模组入口的版本字符串。隔离检查还确认 `getFile().getFilePath()` 指向提供的原始 JAR。使用清单的实现版本来判断模组版本会漏选本文件。

只读字节码显示，`onPlayerLoggedIn` 在偏移 21 调用 `ServerPackSyncServer.onPlayerJoin`，在 24 调用 `PlayerPreferences.get`。首次加载时，`load` 在 0 经 `getPrefsFile` 解析目录，缺文件时在 15 为旧偏好迁移再次解析。私有静态方法 `resolveGameDir()Ljava/nio/file/Path;` 在 0 调用客户端 `Minecraft.getInstance`，异常表覆盖区间 `[0,22)`，捕获 `Throwable` 后在 27 使用 `FMLPaths.GAMEDIR.get()`。预建偏好文件无法避开第一次调用。

## 生效条件与改动

- 原 Mixin 配置增加 `PrefabMixinPlugin`。它只在物理专服查找 `prefab_custom_addon`，按自报版本 `2.7.1` 和完整 JAR 的 SHA-256 动态追加 `PrefabPreferencesMixin`。本模块原有通用和客户端列表保持原样。
- 补丁用 `@Pseudo` 和字符串目标，在上述静态方法入口直接返回原回退值。完整描述符、`remap = false` 和 `require = 0` 限制了注入范围。没有改动登录事件、同步、偏好读写及迁移、材料、建筑、日志或测试判定。
- 单机和物理客户端不会查询附属。缺失、不同版本、同版本不同内容或文件不可读取时不追加补丁。重新打包的文件即使版本相同也需重新核验。

## 构建、隔离检查与清理

本轮托管构建 `613031c3-e59a-42ff-9003-8ebb3ebfa111` 用时 24 秒，`compileJava`、`jar`、`compileU05Java`、18 个既有回归任务、`check` 和 `build` 均成功。成品 `build/libs/unbound_integration-0.1.0.jar` 的 SHA-256 为 `9bc6c2f44a45bb7fed5632df0a72997be25321ad9a36c616ac2c76eb46344341`。已检查成品 312 个条目及源码包 154 个条目。二者均包含新插件和注入类的对应文件，没有测试类、第三方实现或嵌套 JAR，加载元数据未增加必装或可选依赖。

`R10PrefabCheck` 由原有隔离源码集编译，未挂接或改变已有任务。构建后用托管 JDK 21 独立运行，类路径包含成品、`build/classes/java/u05` 和工程已解析的加载器及库，精确输入只作为文件参数。进程退出码 0，共 16 项通过。

```text
PASS isolated classpath
PASS manifest 3.0.0
PASS private static target and fallback
PASS NeoForge prefab_custom_addon entry=2.7.1 versionString=2.7.1
PASS FML primary path is the input JAR
PASS exact dedicated server selection
PASS physical client including singleplayer skips lookup
PASS optional absence
PASS different declared version
PASS different bytes
PASS unreadable path
PASS dynamic registration only
PASS optional string target
PASS exact cancellable HEAD
PASS FMLPaths.GAMEDIR return 1
PASS FMLPaths.GAMEDIR return 2
```

检查只读解析附属类，使用真实 FML 元数据及模拟的物理侧和查找结果来测试选择条件，直接调用成品的注入回调两次，验证取消原方法并返回同一个 `GAMEDIR`。已清理本次临时目录。保留主工作台提供的输入和第一次核验留下的测试关系，未改动依赖清单、构建脚本和加载元数据。未发布，未启动客户端或服务器。

**整包验收边界**　未验证游戏内实际织入或冷服首登。由主工作台沿用原判定，分别检查有、无偏好文件时的冷启动首登和同进程重连，复核同步、偏好持久化、材料与建筑，以及客户端、单机和无附属场景。

---

## 首次核验记录（提供精确实物前）

以下为当时的结果及基线哈希，当前交付以上文为准。

**结论：精确依赖核实受阻，未实施补丁。** 本次只核对 Unbound Integration（`unbound_integration`，Minecraft 1.21.1，NeoForge 21.1.268）。现有 JAR 不含 R10 修复，不能作为首登验收包。

### 目标与托管回执

| 项目 | 整合包工作台给定目标 | 本模块实际核到的文件 |
| --- | --- | --- |
| 文件 | `prefab-custom-addon-3.0.0.jar` | `prefab-custom-addon-1.6.0.jar` |
| 自报版本 | `2.7.1` | `1.6.0` |
| SHA-256 | `6fd777f166642d7faeeaa80dbc149ae1c3fdf07d1d2bb36c617413a5315eaf34` | `35126bdec6c2f5cdb619b8c524f9a7c333c174a6eae702ba84432bfaf47e6216` |

原关系中没有该附属。按可选目标调用 `modmind_addon_prepare`，先使用 Modrinth 同名项目 `i4msNeGb`，工具自动登记了文件 `nlLgn10K`。通过 `modmind_addon_relationships` 回读并计算本地文件哈希，结果如上。随后用 CurseForge 按原名核对，托管工具报告与已添加目标使用相同的模组 ID，未返回可核实的新关系。本模块的依赖、附件和隔离实例中没有找到目标哈希。未从整合包目录取文件，未复制第三方实现，未以其他版本推断方法签名。

### 兼容范围与待验项目

据整合包工作台的两次冷启动记录，每次首登均有两条针对 `net.minecraft.client.Minecraft` 的 RuntimeDistCleaner 侧别错误，同进程重连没有。其字节码调查显示，`onPlayerLoggedIn` 先同步再取偏好，`load` 经 `getPrefsFile` 解析一次目录，缺文件时再解析一次。原解析先访问客户端类，异常后才走 `FMLPaths.GAMEDIR.get()`。预建文件仍会触发第一次访问。这些观察尚未在本模块独立复核。

继续实施前，需在本模块通过托管流程解决同 ID 冲突并核到上表目标哈希、实际模组 ID、版本、方法描述符、静态性和回退类型。候选改动仅限物理专服下精确匹配的 `PlayerPreferences.resolveGameDir`，在访问客户端类之前返回与原回退相同的目录。客户端（含单机内置服务器）、未装附属、版本或签名不匹配均应保留原行为。不得跳过登录处理、偏好读写或同步，不过滤日志。

尚未执行 R10 隔离测试。整合包工作台后续应分别用有、无偏好文件的冷服验证首登与重连，沿用原判定，复查同步、偏好持久化、材料和建筑，以及客户端和无附属场景。本工单没有启动游戏。

### 构建与清理

- 托管构建 `ab78adad-49eb-4407-8cea-a8932ead8f68` 成功，耗时 19 秒。29 项中执行 19 项、10 项已是最新，原有 `check` 通过。`compileJava` 和 `jar` 均为 `UP-TO-DATE`，没有编译新补丁。
- `build/libs/unbound_integration-0.1.0.jar` 的 SHA-256 仍为 `6cd41f40c29a845fdddea47dea42fc024f50f6a09992af337d2bf4e4c5204b51`。检查全部 310 个条目，没有嵌套 JAR、模块包外的类或 Prefab 条目。包内 NeoForge 依赖和 Mixin 配置未增加 Prefab。
- 准备工具曾写入可选版本限制和构建依赖。已将不匹配的关系调整为 `test`，并恢复原构建脚本，包括 Create 的 GameTest 条件。`build.gradle` 和 `src/main/resources/META-INF/neoforge.mods.toml` 与核实前逐字节一致。没有改动生产源码、原有测试、任务或日志书。
- **本模块仍有托管记录和文件。** `modmind.relationships.json`、`modmind.dependencies.json` 登记了测试目标及其传递依赖。模块的 `libs/modmind` 和隔离实例 `.modmind/minecraft/mods` 保留了该 1.6.0 文件以及 Prefab 1.0.0、LDLib 1.0.27.a、Cloth Config 15.0.130。未获明确移除授权，未删除已登记关系或文件。关系审计对该测试目标仍报告缺少 `ldlib2`。再次同步关系时需复查生成的 Gradle 依赖段。未操作整合包清单、其他模块、存档或发布渠道。
