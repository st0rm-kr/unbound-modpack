---
description: UNBOUND modpack mandatory rule: adding any new mod requires 4-layer duplicate item unification without breaking recipes or reducing acquisition paths.
---

# UNBOUND · 新加 Mod 同类物品统一铁律

在为 **UNBOUND · 无垠星海**（`D:\ModMind Projects\unbound`）添加任何新 Mod 时，**在构建发布或合并分支前，必须完成同类物品四层合并**，禁止留存同名/同物异源重复原料或作物。

## 强制准则

1. **先扫再合**：安装新 Mod 后，必须将新 Mod 注册的全部物品与现有整合包做全量比对（匹配注册名、单复数/别名如 `corn`/`maize`、`salt_dust`/`alpine_salt`、`tomato_seed`/`tomato_seeds`，以及中英文译名）。
2. **唯一标准产物**：每一类重复原料、作物、种子、果蔬、乳制品、调味料、海鲜、肉类或工业金属/板/锭/块，只保留 **1 个标准项（canonical）**，并复用整合包既有标准项（如 `farmersdelight:wheat_dough`、`create:wheat_flour`、`hearthandharvest:salt`、`culturaldelights:corn_cob`、`hearthandharvest:butter`、`hearthandharvest:cheese_slice`）。
3. **零断配方、零减途径**：
   - **严禁**通过删除原 Mod 配方、删掉落或禁用作物来“消除重复”。
   - 必须通过四层统一机制把**输入改为共享 `#c:...` 标签**、**输出与掉落重定向到唯一标准产物**，确保原 Mod 的所有种植、采集、击杀、机器加工与合成途径全部可用且汇聚为同一种可堆叠产物。
4. **豁免边界（不可误合）**：
   - **不合并/不隐藏成品菜肴与饮品**（保护 `Spice of Life: Carrot Edition` 的吃新食物加血量上限体系）。
   - **不合并功能/机制不同的方块、工具、机器或世界生成矿石/野生作物**（如扳手、炉灶、不同机制绳索、`silentgear:iron_rod`、不同用途装备配件等；若需配方互通仅用 `tagOnly` 互通标签，不改写输出、不隐藏 JEI）。
5. **四层同步与安全守卫**：
   - 必须同步更新 `ItemUnification.java`（含配方重写与掉落表）、`unify_items.js`（全量共享标签与各模组私有标签继承；**禁止**靠工作台 1:1 转换配方凑合互通）和 `unify_jei_hide.js`（隐藏被替代的旧重复项），详见技能 `unbound-item-unification`。
   - KubeJS 脚本中所有物品引用必须用 `Item.exists(id)` 守卫，防止 JAR 内未注册的贴图/模型残桩导致脚本报错。
6. **实机验证门禁**：合并修改后必须通过 ModMind 构建并在 8GB 测试会话（`maxMemoryMb: 8192`）中核查 `[UnboundUnify]` 统计、零统一配方解析错误、零 KubeJS 报错及随机抽样掉落/标签/JEI 正常。
