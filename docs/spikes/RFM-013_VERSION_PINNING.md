# RFM-013 — Loot / Config Version Pinning Spike

- 日期：2026-12-30
- 分支：`spike/rfm-013-version-pinning`，基于 `fabric/rewrite` 提交 `b163beba`（全部本地，不推送）
- 试验模块：`:spikes:rfm-013`，Java 25 纯 Java library + JUnit Jupiter 5.11.4；**不是 Mod 运行时依赖，不进入最终 JAR**。
- **结论：`Validated`（限定为可复用的纯 Java 领域基础原型）。** 18/18 专项测试通过、全仓 22/22 单测通过、构建/模块边界/打包门禁通过；`rims-0.1.0-m0.jar` 仍为 `e5cf6a3f7fc3905fe961f95b89d666a01b25d09785278754d1d4e1343df9800f`，未被此 Spike 改动。

> **后续演进（保留原型历史）：**本报告是从独立原型分支 `spike/rfm-013-version-pinning` @ `380e1fd591e8ed1bf896ffb1ba202930b4d5d9a5f16a70fb537338d725ba15aa` 原样收录到生产分支的历史文档；原型代码不并入生产树。已验证子集已提升并冻结为正式生产 [Runtime Data Contracts v1](../architecture/RUNTIME_DATA_CONTRACTS_V1.md)，位于 `rims-api` 的 `io.github.shir0tak1na.rims.api.runtime`，随 `fabric/rewrite` 的新 JAR 打包。原型的包名与 `CatalogValidationException` 不是正式契约。本页 `Validated` 只针对子集原型；正式契约仍不包含 JSON/IO/实际重载调度/LootService/完整游戏实例集成，也不关闭 RFM-013 其余验收或 Phase 3。

## 1. Goal / Non-goals

目标：让配置、Loot 定义在加载时校验成不可变快照，用内容哈希标识版本；每个新实例原子固定一套定义，管理员 reload 后旧实例保持旧定义，新实例只看到新定义；同时验证嵌套池循环/缺失引用、结构上限、权重边界及 RNG 隔离。

非目标：本 Spike **不实现**生产 LootService、抽奖算法、概率分布、Minecraft/JSON 解析与文件 IO、配置命令、游戏实例生命周期、持久化或热重载线程适配。它证明可放到未来生产模块的纯逻辑契约与边界，不冻结最终公共 API，不关闭 RFM-026 或任何 Phase 3 Issue。

## 2. 实现结构（限定在 `spikes/rfm-013`）

| 组件 | 职责 |
|---|---|
| `LootEntry` / `LootPool` | sealed 加权条目（物品或嵌套池引用）与不可变池草案；构造时复制输入列表 |
| `LootCatalog.compile` | 全量校验后生成排序、不可变 catalog；按域分隔二进制规范编码计算 SHA-256 |
| `ConfigSnapshot.compile` | 类型化配置（Int/Long、Bool、String）不可变快照，排序键规范编码与 SHA-256 |
| `DefinitionBundle.compose` | 不可分割的 config+loot 对；`definitionHash` 组合二者内容哈希，不能只更新一半 |
| `DefinitionRegistry` | 线程安全发布；`install` 生成递增 generation 与新的不可变 `Published`；`pinForNewInstance()` 原子取回一个 generation/bundle 对，旧 pin 永不改写 |
| `InstanceRandom` | 每实例独立 `SplittableRandom` 状态，无静态共享 RNG；需要实例引用才能推进序列 |
| `CatalogValidationException` | 稳定错误码 + 字段路径，拒绝时不會返回半成品快照 |

### 规范化与边界常量

- Loot 域 `rims.loot-catalog.v1`：池按 namespaced ID 排序；条目顺序**保留**（顺序对抽取权重语义有意义）；ID/类型/权重/子池名均以长度前缀 UTF-8+整数编码，避免分隔符歧义。改变权重、物品、条目顺序、池结构都会改变哈希；仅改变输入池/配置 Map 的插入顺序不会改变哈希。
- Config 域 `rims.config-snapshot.v1`：键排序，值带类型标签；`IntValue(10)`、`BoolValue(true)`、`StringValue("10")` 不会碰撞。Bundle 域 `rims.definition-bundle.v1` 绑定 config 哈希 + loot 哈希。
- 权重闭区间 `[1, 1_000_000]`；最多 `1024` 个池、每池 `1024` 条目、总计 `10_000` 条目、嵌套深度上限 `64` 条边；Config 最多 `1024` 项、键长 `<=128`、字符串值长 `<=4096`。

## 3. 验收矩阵与结果

| 工程预案要求 | 测试 | 结果 |
|---|---|---|
| 实例创建固定 catalog/config hash | `DefinitionPinningTest.reloadChangesOnlyFuturePins`：install v1→pin A→install v2→pin B；验证 generation/label/config ticks/loot weight/definitionHash，A 的旧值全保留，B 得新值 | PASS |
| reload 只影响新实例，旧 pin 与 publication 不被改写 | 同上：旧 pin 引用不可变 bundle，B/current 指向 v2，A 哈希与 payload 不变 | PASS |
| 并发 reload 与 pin 不撕裂 config/loot | `concurrentPinsNeverTearConfigFromLoot`：1 writer 连续 200 次 install；4 readers 各 2,000 次 pin，共检查 8,000 个快照；每次验证 pinned generation、config generation、loot weight 三者一致 | PASS |
| config/loot 内容哈希确定性、覆盖两输入 | `ConfigSnapshotTest` 3 项、`DefinitionPinningTest.definitionHashIsDeterministicAndCoversBothInputs`：排序无关、值/类型敏感、任一输入变化 bundle hash 变化，相同内容重装 generation 仍递增而内容哈希稳定 | PASS |
| 输入不可变性 | `LootCatalogValidationTest.compiledCatalogIsDeeplyImmutableAgainstInputMutation`、`ConfigSnapshotTest.snapshotIsImmutableAfterCompilation`：编译后改/清空外部草案不影响快照，内部集合不可写 | PASS |
| 嵌套池循环 | self-cycle、A↔B、A→B→C→A 全拒绝；错误含 `CYCLIC_POOL_REFERENCE` 与完整链 `rims:a -> rims:b -> rims:c -> rims:a` | PASS |
| 缺失引用、重复/空池/非法 ID | `rejectsMissingReferencesAndAllCycleShapes`、`rejectsMalformedIdsDuplicatesAndEmptyPools` | PASS |
| 合法共享/菱形嵌套不误报；深度上限 | 四池菱形通过；65 节点链（64 条边）通过，66 节点链报 `NESTING_TOO_DEEP` | PASS |
| 超大规模输入边界 | 1025 池→`TOO_MANY_POOLS`；1025 条目/池→`TOO_MANY_ENTRIES`；11 个满池（11264 条）→`TOO_MANY_TOTAL_ENTRIES`；Config 超 1024 项/超长键/超长字符串/空值均拒绝 | PASS |
| 权重边界 | `1` 与 `1_000_000` 接受；`0`、负数、`1_000_001`、嵌套引用权重 0 拒绝，错误码 `INVALID_WEIGHT` 带路径 | PASS |
| RNG 隔离 | `InstanceRandomIsolationTest` 3 项：同 seed 可复现；A/B 不同 seed 交错抽取不改变各自基准序列；不同 seed 不同序列；非法 bound 拒绝且合法值始终在范围 | PASS |
| 错误配置/非法 label | `ConfigSnapshotTest.rejectsInvalidKeysNullsAndOversizeInputs`、`DefinitionPinningTest.rejectsInvalidPublicationLabels`、未 install 时 pin/current 抛状态错误 | PASS |

## 4. 复现命令与结果

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:$PATH"
cd _rims_repo
./gradlew :spikes:rfm-013:test --no-daemon --console=plain
./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain
```

- 专项：`BUILD SUCCESSFUL`；`ConfigSnapshotTest` 3、`DefinitionPinningTest` 4、`InstanceRandomIsolationTest` 3、`LootCatalogValidationTest` 8，共 **18/18**，0 failures/errors/skipped。
- 全仓：`BUILD SUCCESSFUL in 17s`，30 tasks executed；原有 4 项单测 + 本 Spike 18 项共 **22/22**；RFM-006 检查 6 条生产 project 边仍全部允许（Spike 无自有项目依赖）；打包验证继续 PASS，最终 JAR SHA 与未加入 Spike 前一致。
- JDK 为 Temurin 25.0.5.1；Gradle 9.9.4；无新外部运行时依赖，JUnit 仅测试。

## 5. 已知限制与后续（不掩盖）

1. 这是纯 JVM 原型，不是 Dedicated Server 集成测试；尚未从真实 JSON/数据包读取定义，也未接到 Minecraft 事件或命令。哈希针对规范化后的已验证模型，不等同于原始文件字节哈希；如需“源文件内容哈希”应另存 canonical source bytes。
2. SHA-256 仅作内容标识/版本固定，不是签名或安全边界；未防恶意资源耗尽（解析器流式/字节大小限制留待生产加载层），本 Spike 仅限制模型数量/深度。
3. `DefinitionRegistry.install` 线程安全且发布原子，但 reload 应由 Core 在服务器线程完成/代理调度；本 Spike 未验证与 Minecraft server tick/reload 生命周期的接线。
4. `InstanceRandom` 只验证 RNG 状态隔离；尚未实现带权抽取、嵌套 resolve 展开、抽取次数 roll、配置版本 pin 到实际 `GameInstance`。这些属于生产 Loot/Config 与 Core 阶段，不能以本报告代替。
5. 生产化前应把这些原型迁入适当模块并冻结契约（RFM-006 边界、RFM-016/017/026），补数据文件格式/schema 校验、错误聚合/本地化、文档与性能基准。

## 6. 决策

采用“验证后不可变规范化快照 + 内容哈希 + 单次原子 pin + 每实例显式 RNG”的方向。它用最小代码证明版本固定不依赖全局可变当前配置：旧实例只要持有自身 pin，就不可能被后续 reload 改变。
