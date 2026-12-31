# RIMS Runtime Data Contracts v1

> 状态：**Frozen v1（纯 Java 领域契约基础）**　日期：2026-12-30（Asia/Shanghai）　范围：历史冻结时为本地实现，当时无 push、无远端 tag；其后分支已推送供远程审查。
>
> **2026-12-31 治理口径：** 生产子集保留见 [v3.2 状态矩阵](../governance/RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md) §6 与 ADR-REV-001：本契约不自动关闭 RFM-013，不表示真实 JSON/IO、LootService、GameInstance pin 或 reload 生命周期已接线，也不开放 Phase 3。以下测试数、6 条边、33,176-byte `c555…` JAR 等为冻结快照；当前产物与7条边见 [构建证据摘要](evidence/item-authoring-v1-evidence.txt)。

本文是 `rims-api` 中 `io.github.shir0tak1na.rims.api.runtime` 正式生产契约的规范。它把 RFM-013 原型中已验证的配置、Loot、定义束、版本固定与实例随机状态子集提升为可复用契约；**不表示 RFM-013 的完整生产集成已经完成，也不开放 Phase 3。** 可执行规范是生产源码与 `modules/rims-api/src/test/java` 下的契约测试；原型在独立本地分支，`spikes/rfm-013` 不进入生产构建或 JAR。

> **后续演进说明（不改变冻结契约）：** 本文的 API、哈希、金向量与 v1 验证数字是冻结快照。之后 `RimsCore` 已接入独立的手写物品 v1（见 [物品定义与身份契约 v1](ITEM_AUTHORING_V1.md)）：它使用 `api.item` / `data.item` / `services.item` 解析 JSON、发布物品目录并提供 `/rimsitem` 诊断，不调用或实现本页的 `ConfigSnapshot`、`LootCatalog`、`DefinitionRegistry` 或实例生命周期。因此下文“v1 未实现/未接入”描述的是本 runtime 契约层的范围，不是当前整个 Mod 的功能清单；runtime 契约仍未接入物品目录、游戏实例或热重载。


## 1. 已冻结的公共 API

| 类型 | 对外入口 | 语义 |
|---|---|---|
| `ConfigValue`（sealed） | `IntValue(long)`、`BoolValue(boolean)`、`StringValue(String)` | 三种类型化标量；字符串构造拒绝 null，其余标量不可变 |
| `ConfigSnapshot` | `compile(Map<String, ConfigValue>)`；`values()`、`value(String)`、`size()`、`contentHash()` | 校验、规范化、排序并冻结的配置；深度不可变、线程间可安全共享 |
| `LootEntry`（sealed） | `ItemEntry(String itemId, int weight)`、`PoolReference(String poolId, int weight)` | 权重条目闭集；物品和嵌套池引用即使同名也不会混淆 |
| `LootPool` | `new LootPool(String id, List<LootEntry> entries)`；`id()`、`entries()` | 不可变草案；构造时 `Objects.requireNonNull` + `List.copyOf`，拒绝 null id/list/元素 |
| `LootCatalog` | `compile(List<LootPool>)`；`pools()`、`poolCount()`、`pool(String)`、`contentHash()` | 校验并冻结完整目录；空目录合法，单池不得为空；线程间可安全共享 |
| `DefinitionBundle` | `compose(ConfigSnapshot, LootCatalog)`；`config()`、`loot()`、`definitionHash()` | 不可分割的配置 + Loot 二元定义束；不复制/不改写两个不可变分量 |
| `DefinitionRegistry` | `install(String label, ConfigSnapshot, LootCatalog)`、`current()`、`pinForNewInstance()` | 线程安全的同进程发布边界；返回不可变 `Publication` / `PinnedDefinitions`，均有 `generation()`、`label()`、`bundle()` |
| `RuntimeDataVersion` | `new RuntimeDataVersion(configHash, lootCatalogHash, itemCatalogHash, mapCatalogHash)` | 四个槽位的不可变、语法校验载体；后两槽派生尚未定义 |
| `InstanceRandom` | `new InstanceRandom(long seed)`；`nextInt(int bound)`、`nextLong()` | 每实例独立、可变、非线程安全的 PRNG 状态包装 |
| `DataValidationException` | `error()`、`code()`、`path()`；可携带 `DataValidationError`、路径、诊断 detail 构造 | 继承 `IllegalArgumentException`；`code()` 等于枚举名，供程序判断；detail 文本仅用于诊断 |

`pools()` / `values()` 返回不可修改的按键/ID 升序视图；编译后外部草案的修改、清空或列表复用都不会被快照观察到。`pool(id)` / `value(key)` 用 `Optional` 表示不存在，null 查询参数抛 `NullPointerException`。`ConfigSnapshot.compile(null)`、`LootCatalog.compile(null)`、`DefinitionBundle.compose` 的 null 分量属于调用方编程错误，抛 `NullPointerException`。非法**外部草案内容**通过 `DataValidationException` 拒绝，不暴露部分编译对象。

## 2. ConfigSnapshot v1

### 2.1 输入约束

- 顶层是 `Map<String, ConfigValue>`；map 自身不能含重复键。合法输入的结果与 map 迭代顺序无关。
- 最多 `MAX_ENTRIES = 1024` 个顶层条目（含 1024）；超限 `TOO_MANY_CONFIG_ENTRIES`，path `config`。
- 键必须匹配 `[a-z][a-z0-9_.-]*`（小写 ASCII；首字符为字母），长度 `1..128` UTF-16 码元；null、超长或不匹配均 `INVALID_CONFIG_KEY`，path `config`。
- 值为 null：`NULL_CONFIG_VALUE`，path `config.<key>`。
- 字符串值必须是良构 Unicode（没有孤立 UTF-16 代理项）：否则 `INVALID_CONFIG_STRING`，path `config.<key>`。
- 字符串值长度以 `String.length()` / UTF-16 码元计，最多 `4096`；超限 `CONFIG_STRING_TOO_LONG`，path `config.<key>`。先检查良构性，再检查长度。
- `IntValue` 是完整有符号 64 位整数（含 `Long.MIN_VALUE` / `Long.MAX_VALUE`），`BoolValue` 仅真假。v1 没有浮点、列表或嵌套配置值。

### 2.2 规范字节与身份

`contentHash()` 是所有规范字节的 SHA-256，小写十六进制 64 字符。整数使用 `DataOutputStream` 大端二进制补码，不是十进制文本；写入无额外 BOM、填充或终止符。

```text
US-ASCII  'rims.config-snapshot.v1'       // 域串原始字节，无终止符
int32     条目数 N
重复 N 次，按键的 Java 自然升序：
  string  键                    // int32 UTF-8 字节长度 + 该字节序列
  uint8   类型标签
    IntValue    -> 1 + int64 有符号值（大端）
    BoolValue   -> 2 + 1 字节布尔（false=0, true=1）
    StringValue -> 3 + string（同样长度前缀 UTF-8，无 Unicode 归一化）
```

类型标签区分 `IntValue(10)`、`BoolValue(true)`、`StringValue("10")` 等；空快照也绑定域串与条目数 0。身份只覆盖此规范结构，不覆盖 Java 版本、加载时间或来源文件格式。

### 2.3 冻结金向量（`RuntimeDataGoldenTest`）

非空配置草案：`zeta=BoolValue(false)`、`title=StringValue("万千🌊")`、`omega=IntValue(Long.MIN_VALUE)`、`beta=BoolValue(true)`、`alpha=IntValue(-42)`。

| 输入 | SHA-256 `contentHash()` |
|---|---|
| 上述 5 项（任意插入顺序） | `7b9105224c0657b4043d54fd76d14c3a91f63182ff59a84dd835f90a27b1cf8f` |
| 空 map | `d76e7cf8a26c3df2fc8a049e7fbb4ac3058b585b714928ec269e1b1d14f6b4c9` |

## 3. LootCatalog v1

### 3.1 草案结构与限制

- `LootEntry` 只有两种记录：`ItemEntry(itemId, weight)`（叶子物品）和 `PoolReference(poolId, weight)`（指向同一目录中的另一个池）。v1 不在此层解析真实 Minecraft 物品注册表，只验证命名空间 ID 语法和引用完整性。
- `LootPool(id, entries)` 的 id 非 null；entries 非 null、无 null 元素并防御性复制。id 语法、权重、数量、引用等在 `LootCatalog.compile` 校验。
- 单个池至少 1 条非空；空目录 `compile(List.of())` 合法。
- 常量：`MIN_WEIGHT=1`、`MAX_WEIGHT=1_000_000`（闭区间）；`MAX_POOLS=1024`；`MAX_ENTRIES_PER_POOL=1024`；`MAX_TOTAL_ENTRIES=10_000`（所有池累计）；`MAX_NESTING_DEPTH=64`（从任意池出发的最长引用路径边数）。
- ID 分别是物品 `itemId`、引用目标 `poolId` 或池 `id`；均须整串匹配 `[a-z0-9_.-]+:[a-z0-9_./-]+` 且长度 `1..256`。只允许一个小写命名空间冒号；命名空间和下划线合法，例如 `ri_ms:gem`、`rims_:gem` 语法有效；不允许大写、空白、第二个冒号或空段。
- 权重对条目（含嵌套池引用）一视同仁，必须 `1 <= weight <= 1_000_000`；引用条目自身的权重不会替换目标池内权重。
- 池内条目顺序**有意义并原样保留**；重复的物品或引用条目允许并存，不合并权重。顶层池输入顺序不影响结果，目录按 ID 自然升序规范化。

### 3.2 校验顺序与稳定错误

对给定输入顺序，拒绝过程确定：先查池元素总数上限；再按草案输入顺序验证各池的局部规则——`NULL_POOL`（path `pools[i]`）、`INVALID_POOL_ID`（`pools[i].id`）、`DUPLICATE_POOL`（`pools[i].id`）、`EMPTY_POOL`（池 ID）、`TOO_MANY_ENTRIES`（池 ID）、`TOO_MANY_TOTAL_ENTRIES`（当前池 ID）；每条再查 `INVALID_WEIGHT`（`<poolId>.entries[i].weight`）、物品 `INVALID_ITEM_ID`（同上 `.itemId`）或引用 `INVALID_REFERENCE_ID`（同上 `.poolId`）。超池数上限的 path 是 `pools`。局部验证全通过后，才按池 ID 排序、条目顺序检查 `MISSING_POOL_REFERENCE`（path `<poolId>.entries[i]`），随后检查引用图。

`CYCLIC_POOL_REFERENCE` 拒绝任意自环、双向环或更长有向环，path 为回到当前访问栈的池 ID，诊断 detail 示例 `reference cycle rims:a -> rims:b -> rims:c -> rims:a`。合法共享子图（菱形/DAG）允许；`NESTING_TOO_DEEP` 在某个池的最长引用高度超过 64 条边时拒绝，path 为该池 ID。高度按每条入边与子节点高度计算并记忆化，共享子节点不能掩盖另一条更长路径。64 条边合法，65 条非法。

只有 `code()` / `error()` 与 `path()` 是稳定程序契约；异常 detail 文本、枚举排列不是。`DataValidationError` 的 13 个 Loot 码为：`TOO_MANY_POOLS`、`NULL_POOL`、`INVALID_POOL_ID`、`DUPLICATE_POOL`、`EMPTY_POOL`、`TOO_MANY_ENTRIES`、`TOO_MANY_TOTAL_ENTRIES`、`INVALID_WEIGHT`、`INVALID_ITEM_ID`、`INVALID_REFERENCE_ID`、`MISSING_POOL_REFERENCE`、`CYCLIC_POOL_REFERENCE`、`NESTING_TOO_DEEP`。配置侧 5 码见 §2.1，共 18 个枚举值；枚举是闭集，新增码属于 API 演进需评审。

### 3.3 规范字节与身份

`contentHash()` 同样是小写十六进制 SHA-256，写入规范字节如下：

```text
US-ASCII  'rims.loot-catalog.v1'               // 原始域串，无终止符
int32     池数 P
重复 P 次，按池 ID 的 Java 自然升序：
  string  池 ID                       // int32 UTF-8 字节长度 + 字节
  int32   条目数 E
  重复 E 次，保留条目顺序和重复项：
    uint8  类型标签：1=ItemEntry(物品)，2=PoolReference(嵌套池引用)
    string 物品 ID 或目标池 ID        // 同样是长度前缀 UTF-8
    int32  条目权重（有符号大端）
```

标签使同名的物品与池引用产生不同字节；权重、条目顺序、重复次数、池 ID、引用目标变化都会改变身份。池输入顺序只是规范化前的排列，不改变哈希。

### 3.4 冻结金向量（`RuntimeDataGoldenTest`）

三个合法池（源文件输入顺序 root、rewards、gems；规范化后按 ID 为 gems、rewards、root）：

| 池 ID | 有序条目 |
|---|---|
| `rims:root` | `PoolReference(rims:rewards, 5)`，`ItemEntry(rims:coin, 10)` |
| `rims:rewards` | `ItemEntry(rims:coin, 3)`，`PoolReference(rims:gems, 2)`，`ItemEntry(rims:coin, 3)`（重复条目保留） |
| `rims:gems` | `ItemEntry(rims:gem, 1)` |

| 输入 | SHA-256 `contentHash()` |
|---|---|
| 上述 3 个池 | `d37e7a0edd31073094ce9c1bb309811853acb6fd2b8b354f983b4a2e80b5cb4d` |
| 空目录 | `4901664274d6243868b63b3131e26d1d8d2799ffab43874216af5b54157ad3b3` |

## 4. DefinitionBundle 与发布固定

### 4.1 定义束身份

`DefinitionBundle.compose(config, loot)` 原子组合两个不可变分量；`definitionHash()` 对下面 UTF-8 文本（两处换行，**无尾随换行**）做 SHA-256 并取小写十六进制：

```text
rims.definition-bundle.v1
<config.contentHash()>
<loot.contentHash()>
```

它绑定恰好两个分量；`generation`、`label`、输入顺序、文件名或加载时间均不参与。金向量使用 §2.3 非空配置与 §3.4 三池目录：`a43a58f1227e62486e8bd6463730a1d4acaa385fc58f0904511b7872e2f63353`。

### 4.2 DefinitionRegistry 语义

- 新 registry 没有 active publication；`current()` 与 `pinForNewInstance()` 在任何成功 `install` 之前抛 `IllegalStateException`。
- `install(label, config, loot)` 在发布前完成校验与 bundle 构造。`label` 是诊断标签：null 抛 `NullPointerException`；空白（`isBlank`）、长度超过 128 UTF-16 码元、含孤立代理项抛 `IllegalArgumentException`；合法标签原样保留，不去空白。config/loot null 由 compose 抛 `NullPointerException`。失败调用不改 active，也不消耗 generation。
- 每次成功的 `install` 得到一个从 1 开始、加一的 registry 本地 `generation` 和一个新的不可变 `Publication(generation, label, bundle)`，并原子替换 active 指向。即使内容完全相同、bundle 哈希相同，重装也是新的 generation。内部用尽正 long 时抛 `IllegalStateException`，不发布。
- `current()` 返回当前不可变 Publication（非拷贝的活引用，但对象本身永不改写）；`pinForNewInstance()` 只读取一次 active，把同一代的 generation、label、bundle 固定到独立不可变 `PinnedDefinitions`。后续 reload 只影响之后的新 pin，旧 Publication/PinnedDefinitions 的定义、generation、label、哈希都不变；一次 pin 不可能拿到一半旧 config 与一半新 loot。
- `install` 与本机并发 pin 的互斥/可见性已由 JVM 并发测试验证；这只提供**发布边界**，不提供游戏调度。未来 Core 必须让实际 reload 在服务端线程按自身规则执行，并在它希望新实例观察的重载之后创建实例；v1 不接入 Minecraft 命令、文件监听或实例生命周期。

## 5. RuntimeDataVersion 与实例随机状态

### 5.1 RuntimeDataVersion：只冻结载体，不伪造完整版本

签名为 `record RuntimeDataVersion(String configHash, String lootCatalogHash, String itemCatalogHash, String mapCatalogHash)`。四个字段均须非 null 且匹配 `[0-9a-f]{64}`；null 为 `NullPointerException`，格式非法为 `IllegalArgumentException`。它是规范实施文件中实例携带的版本标识形状，不过滤相等性以外的语义，也不验证四槽是否彼此匹配或来自实际目录。

**v1 只定义了配置（`rims.config-snapshot.v1`）与 Loot（`rims.loot-catalog.v1`）派生；物品目录与地图配置的 schema/派生算法未定义。** `DefinitionBundle.definitionHash()` 是部分定义束身份，registry 的 Publication/PinnedDefinitions 配对的是该 bundle；二者都不得被宣称为完整 RuntimeDataVersion 的 item/map 哈希，也不得用占位假哈希冒充。v1 尚无 `DefineRuntimeDataVersion` 或等价生产工厂；未来由对应契约负责人定义派生并接入实例。

### 5.2 InstanceRandom：隔离的实例本地可变状态

`InstanceRandom(long seed)` 持有一个新的 `java.util.SplittableRandom`。`nextInt(bound)` 返回 `[0,bound)` 的 int，`bound <= 0` 由底层抛 `IllegalArgumentException`；`nextLong()` 返回下一个 long。没有 static/shared generator，必须持有实例才可推进；两个同种子实例复现同一序列，不同实例的交错抽取互不影响（测试用独立参照序列校验）。

该类**可变且非线程安全**，由所属游戏实例在允许的执行上下文独占；不可当作跨线程共享池。相同 seed 的确定性只针对本实现/运行时；跨 JDK 版本/厂商算法序列不作为 v1 稳定契约，身份哈希也不应依赖抽取值。它不定义 seed 来源/持久化/日志策略，不是密码学安全随机源，v1 未接入任何掉落抽取、概率或奖励发放。

## 6. 冻结、兼容与变更政策

- v1 冻结的是 §1 公共类型与语义、§2/§3/§4 二进制编码/域串/排序/标签、限制常量、校验码及路径语法、不可变/发布固定行为、§5 非目标。金向量是回归锚点：编码或语义变化导致向量漂移必须视为不兼容，而不是更新期望值掩盖。
- 哈希是规范、已验证领域内容的完整性指纹，用于确定性版本标识，不是签名/MAC；不提供来源认证，也不覆盖未进入规范字节的原始文件格式/注释/空白。安全抗碰撞性依赖 SHA-256。
- 生产包名 `io.github.shir0tak1na.rims.api.runtime` 才是正式契约；`io.github.shir0tak1na.rims.spike.pinning` 原型独立保留历史证据，不成为依赖。生产提升包括公共数据校验枚举/路径、Unicode 错误、共享 DAG 深度记忆化的修正与正式金向量测试。
- 不兼容演进必须显式引入新契约版本（新域/类型或文档化迁移方案）并保留旧 v1 解码/身份验证路径，不能悄悄改 v1 字节、限制或金向量。修复不得改变已验证输入的身份。

## 7. 非目标与风险状态

v1 **没有**实现也不隐含：JSON/TOML/YAML 或文件 IO、资源重载/数据包生成、Minecraft 注册表适配、配置命令、实际游戏实例/持久化、线程调度或热重载接入、Loot 加权抽取/嵌套展开/概率分布/重复条目抽取策略/奖励发放、LootService、物品/地图目录、完整 RuntimeDataVersion 派生、存档迁移或生产服务器部署。当前 `RimsCore` 只组合手写物品 v1 的启动与命令，未调用本页任何 runtime 契约；v1 类被打包不等于被生命周期调用。

RFM-013 只能标为“**已验证子集已提升为正式契约**”；本契约不关闭 RFM-013 的其余生产集成验证，也不关闭 RFM-026 或 Phase 2 的 RFM-007..012、014。Phase 3（RFM-015+）继续禁止，直到 RFM-007..014 全部经独立复核达到 Gate；报告自评或分支已 push 不构成通过。上述“全部工作本地完成，未 push/建远端 tag”描述的是本次冻结时状态，其后为远程审查已推送既有分支（无远端 tag）。

## 8. 可复现验证

运行时契约的 JVM 测试 43 项：`RuntimeDataGoldenTest` 9（冻结哈希、类型/条目/两输入敏感性）、`ConfigSnapshotContractTest` 8、`LootCatalogContractTest` 14（合法/非法、权重/上限、环、共享 DAG、深度、错误路径、不可变性）、`DefinitionPinningContractTest` 6（重载只影响未来 pin、两输入身份、标签/未初始化、200 次重载 + 4 读者 × 2000 次 pin 并发一致）、`RuntimeDataVersionTest` 3、`InstanceRandomIsolationTest` 3。加既有 `rims-api`/核心 4 项，生产测试共 47 项；独立原型另有 18 项不计入本生产分支。

在仓库根 `_rims_repo` 使用 JDK 25（本机为 VS Code 附带 Temurin 25.0.5.1）：

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:/c/Users/30904/AppData/Local/Programs/Python/Python312:$PATH"
export RIMS_PYTHON='C:/Users/30904/AppData/Local/Programs/Python/Python312/python.exe' # 仅门禁脚本，非 Mod 依赖
./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain
```

本次冻结构建 JAR `rims-0.1.0-m0.jar` 为 33,176 bytes、SHA-256 `c555af6d5b75458275129ccca36b75084176672a92607f7f6ef19d46f758e54d`，含 26 个自有 class（20 个新 runtime class，含嵌套/辅助类）与唯一 `fabric.mod.json`，无嵌套 JAR；打包门禁 37 项通过、模块边界 6 条合法。正式产物以 `fabric/rewrite` 集成分支的干净重建与证据摘要为准：见 [冻结证据摘要](evidence/runtime-data-v1-evidence.txt)、[打包报告](evidence/runtime-data-v1-packaging-report.json)。当时那次 Dedicated Server 烟雾验证的是契约 v1 JAR 可被 Fabric 加载且启动/停止正常，不是游戏内契约功能验收；后续手写物品 v1 的独立验证记录见 [物品证据摘要](evidence/item-authoring-v1-evidence.txt)。
