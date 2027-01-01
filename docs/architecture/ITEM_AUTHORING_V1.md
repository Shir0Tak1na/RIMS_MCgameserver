# RIMS 手写物品定义与身份契约 v1（Item Authoring v1，含 v1.1 增量）

> 状态：2026-12-30 本地实现、自动验证与首轮真实客户端实机演示完成；当时仅本地提交，其后 `fabric/rewrite` 已推送供远程审查，无远端 tag。**2026-12-31 按 [v3.2 状态矩阵](../governance/RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md) §6 与 ADR-REV-001：本项是保留的生产子集，不关闭 RFM-012，也不继续扩张依赖未验证风险的生产功能。**
> 范围：`rims-api` 物品值契约、`rims-data` 严格 JSON 解析与目录读取、`rims-services` Minecraft 物品身份与工厂、`rims-core` 启动/重载与命令。
> v1.1 增量：手写 JSON 增加三个可选字段 `enchantments` / `unbreakable` / `maxDamage`，只在声明时写入对应的原版组件；`schemaVersion` 仍为 `1`，旧文件与旧构造器保持兼容。

## 1. 目标与边界

v1 让服务器负责人用手写 UTF-8 JSON 声明自定义物品：选择原版载体、设置展示名/描述、允许的属性字符串及其默认值、堆叠上限，并在 Dedicated Server 中生成可识别、可校验的物品堆。它是正式生产契约，不是 RFM-012 实验包；实验包仍在独立分支 `spike/rfm-012-item-identity`，其源码未复制进本实现。

v1.1 在此基础上追加三个可选组件（附魔/不可破坏/最大耐久），只做“定义→原版组件”的映射，不改变本文档其余边界。

已完成：每次启动从服务端配置目录读取扁平物品包；首次无目录时落盘三个可编辑示例；全量校验后发布不可变目录；失败重载保留旧目录；`/rimsitem` 提供检查、列表、发放、重载诊断。

明确未完成：行为效果/技能/使用逻辑（仅 `behavior: "none"`）、数值公式、配方/战利品/掉落、事件钩子、持久化实例数据、GUI、自动文件监听、YAML/TOML、客户端资源打包、自定义载体注册、把本目录接入 Runtime Data Contracts 的 `DefinitionRegistry` 或 `LootCatalog`。`itemModel` 只写入原版组件，不生成模型贴图；省略时保留载体原貌。仍不得据此启动 Phase 3 整体运行时实现。

## 2. 模块职责

| 模块 | 本版职责 |
| --- | --- |
| `rims-api` `api.item` | 无 Minecraft 导入的不可变值对象：`RimsItemId`、`RimsItemData`、`RimsItemDefinition`、`RimsItemIdentification`（`Valid`/`Invalid`/`NotRimsItem`）、`RimsItemView`、`InvalidReason`。 |
| `rims-data` `data.item` | 纯 Java：`ItemAuthoringParser` 严格读取一个 JSON 字符串；`ItemPackLoader` 只读目录并聚合诊断；不导入 Minecraft，不写文件。现依赖 `rims-api`，是第 7 条合法项目边。 |
| `rims-services` `services.item` | 依赖 Minecraft 的冻结目录 `RimsItemRegistry`、创建 `ItemStack` 的 `RimsItemFactory`、三态识别 `RimsItemMatcher`、NBT 身份编解码 `RimsItemIdentityCodec`、门面 `RimsItemService`、`ItemDefinitionRejectedException`。 |
| `rims-core` | `RimsCore` 组合入口、`StarterItemPack` 首次落盘、`RimsItemHost` 校准与原子发布、`RimsItemCommands` 命令；仅 `RimsCore` 是 Fabric 入口。 |

依赖方向保持 `core -> api/services/persistence/data`，`data/services -> api`；解析器不读取类路径、网络或注册表。原版 `BuiltInRegistries` 不被写入。

## 3. 文件位置与首次安装

- 目录：`FabricLoader.getInstance().getConfigDir()/rims/items`；专用服务端通常即 `config/rims/items`。
- `onInitialize` 构造 host、尝试 `StarterItemPack.ensureInstalled`，注册命令，并只在 `ServerLifecycleEvents.SERVER_STARTED` 触发首次目录编译；原因是原版物品组件/注册表在 `onInitialize` 时尚未绑定。
- 仅当目标目录**不存在**时安装内置资源 `io/github/shir0tak1na/rims/core/starter-items/{emt_launcher,coin,stacked_ticket}.json`：先读齐全部资源，再建目录并以 `CREATE_NEW` 写三个文件，返回是否安装。目录一旦存在（哪怕为空、是文件或含损坏文件）不覆盖、不合并、不修复；管理员可自由改写/删除。安装异常只记日志，随后仍由正常重载决定是否发布。
- 内置示例：`rims:pubb/emt_launcher`（纸、最大 1，默认 `charge=3`、`cooldown=20`，允许再加 `cooldown`）、`rims:general/coin`（金粒、省略 `maxStackSize` 继承 64，默认 `value=1`）、`rims:misc/stacked_ticket`（纸、最大 16，默认 `tier=silver`）。后两属性/规则只有字符串存储，不产生发射或货币效果。

示例（`emt_launcher.json` 原样）：

```json
{
  "schemaVersion": 1,
  "id": "rims:pubb/emt_launcher",
  "carrier": "minecraft:paper",
  "displayName": "EMT 发射器",
  "lore": ["RIMS 手写物品示例", "charge 与 cooldown 是每个物品堆的属性字符串"],
  "maxStackSize": 1,
  "behavior": "none",
  "allowedAttributes": ["charge", "cooldown"],
  "attributes": {"charge": "3", "cooldown": "20"}
}
```

## 4. 单文件作者格式（`schemaVersion: 1`）

根必须为 JSON 对象。文件由加载器严格 UTF-8 解码后交给解析器；解析器规范化 CRLF/CR、忽略开头一个 UTF-8 BOM。数字/E 记法等按 JSON 语法读取，但带类型字段只接受可精确转为 `long` 的整数。

语法规则：不允许重复对象键（`DUPLICATE_KEY`，即使出现在未使用的属性对象中）；不允许未转义控制字符、未配对 UTF-16 代理项、尾随内容、空文档；嵌套上限 32。任何语法错误立即停止该文件，只返回一个 `INVALID_JSON`（重复键除外）问题，路径为 `$`，位置为出错字符/键的一基行列。语义错误尽量聚合；有问题时 `definition` 为空，只有 `valid()`（有定义且问题为空）才被加载器计为有效声明。

允许的十个字段固定；未知字段 `UNKNOWN_FIELD`，缺少 `schemaVersion`/`id`/`carrier`/`displayName` 为 `MISSING_FIELD`。非对象根为 `INVALID_ROOT`。

| 字段 | 必填 / 默认 | 约束与语义 | 主要诊断码 |
| --- | --- | --- | --- |
| `schemaVersion` | 必填 | 整数，只能为 `1`。 | `INVALID_SCHEMA_VERSION` |
| `id` | 必填 | 逻辑类型 id，非原版注册名。`namespace` 匹配 `[a-z0-9_.-]+`，`path` 匹配 `[a-z0-9_./-]+`，恰有一个冒号，总长 ≤256（含冒号）。 | `INVALID_ITEM_ID` |
| `carrier` | 必填 | 字符串；语法要求 `minecraft:<非 air>` 的命名空间 id；不保证该原版物品真实存在（运行时查注册表）。 | `INVALID_CARRIER_ID`；运行时 `UNKNOWN_CARRIER` |
| `displayName` | 必填 | 非空白纯文本，1..128 个 UTF-16 单元；拒绝控制字符（U+0000..001F、U+007F..009F）、`§`、未配对代理项。作为字面量 `CUSTOM_NAME`，不解析旧式格式码。 | `INVALID_DISPLAY_NAME` |
| `lore` | 可选，默认 `[]` | 字符串数组；最多 24 行，每行非空白纯文本 1..256 UTF-16 单元，规则同上；各行总长 ≤4096。作为字面量 `LORE`，省略/空数组不设置该组件。 | `INVALID_LORE` |
| `itemModel` | 可选，默认不覆盖 | 字符串，名命名空间 id，语法同 `RimsItemId`、总长 ≤256；仅写原版 `ITEM_MODEL` 标识，不打包资源。 | `INVALID_ITEM_MODEL` |
| `maxStackSize` | 可选，省略继承载体默认值 | 整数 1..99 为语法合法；运行时还必须 ≤ 所绑定原版载体的真实 `getDefaultMaxStackSize()`，禁止突破（如一叠钻石剑）。 | `INVALID_MAX_STACK_SIZE`；运行时 `MAX_STACK_EXCEEDS_CARRIER` |
| `behavior` | 可选，默认 `"none"` | 小写 token `[a-z][a-z0-9_.-]*`、长 ≤64；v1 仅接受 `none`，其他词先报不支持。 | `INVALID_BEHAVIOR`、`UNSUPPORTED_BEHAVIOR` |
| `attributes` | 可选，默认 `{}` | 键到字符串值的对象；是默认属性，不是类型化 JSON 数字。键 `[a-z][a-z0-9_.-]*` 长 ≤64；值为配对良好的 JSON 字符串，长 ≤256 UTF-16 单元；最多 32 项。数字/布尔/空值等需加引号，否则 `INVALID_ATTRIBUTES`。 | `INVALID_ATTRIBUTES` |
| `allowedAttributes` | 可选，默认 `[]` | 字符串数组，每项一个合法属性键；与默认属性的键取并集（因此在其中重复列出已有默认键合法且被去重）；显式列出同一键两次仍报重复。最终并集最多 32 个唯一键。 | `INVALID_ALLOWED_ATTRIBUTES` |
| `enchantments` | 可选，默认 `{}`（v1.1 新增） | 对象；键为 `minecraft:<enchantment>` 命名空间 id（`[a-z0-9_.-]+:[a-z0-9_./-]+`），值为整数等级 1..255；最多 16 项；重复键由 JSON 层以 `DUPLICATE_KEY` 拒绝。运行时按 id 查动态附魔注册表，未知 id 报 `UNSUPPORTED_ENCHANTMENT`。 | `INVALID_ENCHANTMENTS`；运行时 `UNSUPPORTED_ENCHANTMENT` |
| `unbreakable` | 可选，默认 `false`（v1.1 新增） | JSON 布尔；`true` 时写原版 `UNBREAKABLE`。字符串 `"true"`、数字 `1` 均被拒绝。 | `INVALID_UNBREAKABLE` |
| `maxDamage` | 可选，默认不覆盖（v1.1 新增） | 整数 1..10000；写原版 `MAX_DAMAGE`。运行时要求载体本身带 `MAX_DAMAGE` 组件（即可耐久物品），且不得超过载体默认最大耐久。 | `INVALID_MAX_DAMAGE`；运行时 `MAX_DAMAGE_NOT_DAMAGEABLE`、`MAX_DAMAGE_EXCEEDS_CARRIER` |

v1.1 是向后兼容的增量：`schemaVersion` 仍为 `1`，三个新字段全部可选，旧文件无需修改即可继续加载；省略时不写入任何新组件。字段顺序无关，未知字段仍按 `UNKNOWN_FIELD` 拒绝。本版只写原版物品组件，不打包附魔/物品的客户端资源、模型或图标，也不新增自定义附魔数据。

解析后构造不可变 `RimsItemDefinition`：洛雷/允许集均复制/排序；默认属性键必须属于允许集（解析器自动合并），否则末级防护返回 `INVALID_DEFINITION`（`$` 1:1）。语义诊断路径为 `$.字段` 或 `$.lore[i]`/`$.allowedAttributes[i]`/`$.attributes.键`。

诊断记录 `AuthoringProblem(file, path, line, column, code, message)`；`format()` 为 `file:line:column path [CODE] message`。加载器传入的 `file` 是目录内文件名；目录级错误用绝对路径作标签。

## 5. 物品包目录与限制（`ItemPackLoader`）

- 只读取目录的直接普通文件，文件名以 `.json` 结尾（区分大小写）；忽略子目录、符号链接、其他扩展名，不递归。按文件名的 `String.compareTo` 排序，结果稳定。
- 目录不存在：返回空定义、无问题、`filesRead=0`、`missingDirectory=true`；**从不创建目录**。路径存在但不是目录：`NOT_A_DIRECTORY`。列举/读取失败：`IO_ERROR`。
- 单文件原始大小上限 `262144` bytes；本次候选文件数上限 `4096`（超出时 `TOO_MANY_FILES`、`filesRead=0`）；全包累计上限 `16*1024*1024` bytes，超限报 `TOO_MANY_BYTES` 并停止继续读；单文件超限报 `FILE_TOO_LARGE`，计入 `filesRead` 后跳过。读后再次检查实际字节数。
- 严格 UTF-8 解码（畸形字节序列 `INVALID_UTF8`，不替换字符）；合法读取但 JSON 无效按解析器诊断聚合。`filesRead` 统计实际进入读取流程的候选文件。
- 跨文件相同 id：排序最前的有效定义计入 `definitions`，后续报 `DUPLICATE_ITEM_ID`（文件、`$.id`、1:1、指出先声明文件）且不加入。
- `LoadResult` 里的定义与问题是**报告**：即使存在其他坏文件，也会保留无问题文档的解析结果用于诊断；只有 `isClean()`（问题为空）的包可交给运行时发布。加载器不写/删除任何文件。

## 6. 运行时编译：从声明到冻结目录

`RimsItemRegistry.compile(Collection<RimsItemDefinition>)` 只能在服务端 `SERVER_STARTED` 后、原版注册表及组件绑定时调用。按 id 字典序冻结，不修改原版注册表/物品默认值。校验顺序（遇到首个运行时拒绝即整包失败并抛 `ItemDefinitionRejectedException(itemId, code, message)`）：

1. `DUPLICATE_ITEM_ID`：重复 id（即使绕过加载器直接传入也防御）。
2. `UNSUPPORTED_BEHAVIOR`：行为非 `none`。
3. `UNKNOWN_CARRIER`：`BuiltInRegistries.ITEM` 找不到载体或为空气。
4. `MAX_STACK_EXCEEDS_CARRIER`：显式上限高于载体真实默认上限（上限本身已受 1..99 防护）。
5. `MAX_DAMAGE_NOT_DAMAGEABLE`：声明了 `maxDamage`，但载体组件中没有 `MAX_DAMAGE`（例如纸之类的不可耐久物品）。
6. `MAX_DAMAGE_EXCEEDS_CARRIER`：`maxDamage` 大于载体组件的 `MAX_DAMAGE` 默认值。
7. `UNSUPPORTED_ENCHANTMENT`：`enchantments` 的 id 不在动态附魔注册表（`Registries.ENCHANTMENT`）中，或编译时没有绑定任何动态注册表。

`compile(Collection)` 在无动态注册表时仍可用（含附魔的定义会按第 7 条拒绝）；`compile(Collection, HolderLookup.Provider)` 由 `RimsItemHost.attachRegistries(server.registryAccess())` 在 `SERVER_STARTED` 注入，`/rimsitem reload` 复用同一份注册表。

有效上限 `effectiveMaxStackSize` = 显式值，或省略时的载体真实默认值，绝不低于/高于声明允许范围。查询 API：`find(id)`、`maxStackSize(id)`（空 id 返回空）、`definitions()` 不可变列表、`size()`。每成功发布创建全新不可变 `RimsItemService`，旧引用保持自洽但不会自动看到新定义。

## 7. 创建物品堆与原版组件

`RimsItemService.create(id)`、`create(id,count)`、`create(id, overrides, count)`；`overrides` 键必须属于允许集，未覆盖键保留手写默认属性，最终仍受类型/长度/数量边界约束。未知 id、禁用属性、越界数量在被调用线程以 `IllegalArgumentException` 拒绝。创建步骤：

- 以解析后的原版载体和数量 `1..effectiveMaxStackSize` 构造新 `ItemStack`，不改写任何全局物品对象。
- 有效上限与载体默认不同时设置 `MAX_STACK_SIZE` 为有效值；相同（如省略且继承）不额外设置，读取到的 `getMaxStackSize()` 仍是该有效值。
- `CUSTOM_NAME` 为字面量显示名；非空 lore 写 `LORE`；有 `itemModel` 写 `ITEM_MODEL`。
- v1.1：只有声明了字段才写组件。非空 `enchantments` 写 `ENCHANTMENTS`（`ItemEnchantments`，按编译期解析出的 `Holder<Enchantment>` 逐项 `set` 后 `toImmutable()`）；`unbreakable: true` 写 `UNBREAKABLE`（`Unit.INSTANCE`）；`maxDamage` 写 `MAX_DAMAGE`。省略时保留载体原值，不写入空 `ENCHANTMENTS`，也不添加属性修饰、配方或自定义耐久逻辑。
- 附魔的实际效果由原版附魔数据驱动；本模组只写组件，不新增附魔定义，也不打包客户端资源、模型或图标。
- 将逻辑身份写入原版 `CUSTOM_DATA` 中的 `rims:item` 根：`id`（精确字符串）、`schema`（仅 1）、`attributes`（字符串映射）。使用 `CustomData.update`，保留同一物品堆其他自定义数据键。

原版复制、拆分、合并等仍由原版组件语义驱动；工厂没有给每堆分配实例 UUID，也没有 owner/绑定玩家等持久字段。

## 8. 三态识别与稳定拒绝原因

`RimsItemService.identify(ItemStack)` / `isValid(stack, expectedId)`：

1. `NotRimsItem`：空堆、无自定义数据、或无 `rims:item` 根键（普通原版物品）。
2. `Invalid(claimedId, reason)`：物品堆**声称** RIMS 身份但被拒绝。`claimedId` 若可在坏数据中读出合法 id 则保留，否则为空。原因依次来自编解码与运行策略：
   - `MALFORMED_IDENTITY_ROOT`、`MISSING_FIELD`、`UNEXPECTED_FIELD`、`WRONG_FIELD_TYPE`、`INVALID_ITEM_ID`、`UNSUPPORTED_SCHEMA`、`INVALID_ATTRIBUTES`：根必须为复合标签，字段种类/数量/类型/schema/属性键值必须精确合法；未知额外字段同样拒绝。
   - `UNKNOWN_ITEM`：id 不在当前冻结目录。
   - `CARRIER_MISMATCH`：物品堆实际原版物品的注册名不等于声明的载体。
   - `ATTRIBUTE_NOT_ALLOWED`：堆上出现当前定义未允许的键。
   - `STACK_POLICY_MISMATCH`：`stack.getMaxStackSize()` 不等于当前定义的有效上限（如移除或改写 `MAX_STACK_SIZE`）。
   - `COUNT_OUT_OF_RANGE`：数量不在 `1..effectiveMaxStackSize`。
3. `Valid(RimsItemView)`：以上全部通过；视图带解析定义与该堆的数据。

展示名、lore、模型只是可改的原版展示组件，**不参与身份真值**；修改它们不使身份失效。属性值只需满足类型/长度约束和允许键，并不等于默认值才算有效。`isValid` 要求结果为 `Valid` 且 id 等于预期。伪造/篡改方仍可能制造其他带 RIMS 根的无效堆；调用方不得只凭 NBT 键判定有效，应使用 matcher/service 的结果。

## 9. Host 发布、代次与手动重载

- `RimsItemHost(Path)` 规范化为绝对路径；状态 `active`（初始为空）与 `generation`（初始 0）；`current()`、`generation()` 查询。方法 `reload()` 由服务端线程调用，且实现 `synchronized` 防止并发重入。
- 每次先完整读取当前目录。缺目录产生诊断 `<绝对目录> [ITEM_DIRECTORY_MISSING] Items directory does not exist; no catalogue was published`；解析问题按 `AuthoringProblem.format()` 追加。只有诊断为空才调用 `RimsItemRegistry.compile`，运行时首个拒绝格式化为 `<runtime> [CODE] item <id>: <message>`。
- 任何问题都只拒绝本次候选：`accepted=false`，旧 `current()` 与 `generation` 原样保留，诊断同时返回并写 warn 日志。全部成功才一次性把新 `RimsItemService` 设为 active、generation 加一，返回 accepted/active 定义数/读取文件数，写 info 日志。首次成功即 generation 1。
- 初始缺目录/坏包不自动重试；编辑后由有权限者手动 `/rimsitem reload`。没有文件 watcher，也不把定义写回磁盘或存档。

## 10. `/rimsitem` 命令（诊断用途，无玩法效果）

| 用法 | 权限/主体 | 行为 |
| --- | --- | --- |
| `/rimsitem` | 任意命令源 | 输出帮助摘要。 |
| `/rimsitem inspect` | 玩家（主手） | 输出 `VALID`（id、显示名、schema、属性映射、载体、数量、有效上限，以及有值时才追加的 v1.1 `enchantments=`/`unbreakable=true`/`maxDamage=`）、`INVALID`（声称 id/原因/数量）或 `NOT A RIMS ITEM`；无活动目录提示检查日志或重载。 |
| `/rimsitem list` | 任意命令源含控制台 | 按冻结顺序列出活动 id、数量与发布 generation；未发布则报无活动目录。 |
| `/rimsitem give <id> [count]` | 玩家自身 | 使用该堆默认属性创建；count 默认 1，参数范围 1..99，再受该物品有效上限约束；未知 id/构造拒绝/背包插入失败给出提示。 |
| `/rimsitem reload` | 任意命令源，但处理函数检查 `Permissions.COMMANDS_GAMEMASTER`（op 等级 2） | 调用 `host.reload()`；成功反馈定义/文件数与 generation 并广播给有权限者；失败列出诊断数量与逐条诊断，返回 0。权限检查刻意放在 handler 内：MC 26.4 的 Fabric 命令元数据不接受此自定义 `.requires(...)` 条件（服务端启动实测会 `Invalid argument type`/序列化失败）。 |

`inspect`/`give` 通过 `ServerPlayer` 交互，自动烟雾只验证服务端控制台的 `list`/`reload`/帮助。随后已用负责人现有 MC 26.4.1 客户端在最终 JAR 上实机登录并领取 `rims:pubb/emt_launcher`：服务端读取在线玩家 Inventory，确认快捷栏槽位 `9b` 的 `minecraft:paper` 堆带有正确中文显示名/lore、`max_stack_size=1`、`rims:item` schema=1 身份及默认 `charge="3"`/`cooldown="20"`；同轮 `stop` 退出码 0。该次实机证据没有捕获聊天栏 `inspect` 文本，也没有逐一实机覆盖 coin、stacked_ticket、越界 give 或重载失败分支，详见 [实机证据](evidence/item-authoring-v1-live-client-evidence.txt)。

## 11. 验证摘要与复现

- 最终生产 JAR：`modules/rims-core/build/libs/rims-0.1.0-m0.jar`，108,854 bytes，SHA-256 `22c39528781070731de0d835c8c21708c2da2f93e88240c40d8a64db1ce75285`，69 个文件条目（不计目录），64 个自有 class（含嵌套/辅助类）+ manifest、唯一 `fabric.mod.json`、三个内置 JSON。版本字符串仍为 `0.1.0-m0`，元数据描述已更新。
- 全量门禁命令（同 shell 设置 JDK25；打包脚本用 `RIMS_PYTHON`）：`./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain`；最终 exit 0，`BUILD SUCCESSFUL in 22s`，RFM-006 OK 7 条声明边，打包 80 项检查全部通过、错误 0。
- 生产 92/92 测试、0 失败/错误/跳过：rims-api 46（既有 3 + 运行时契约 43）；rims-data 30（解析 19 + 目录加载 11）；rims-services 9；rims-core 7（既有 RimsCoreTest 1 + Host 3 + Starter 3）。合计 46+30+9+7=92。测试使用真实映射的 Minecraft 类与小规模 bootstrap，不启动完整服务端替代集成烟雾。
- 最终 JAR 装入隔离 `_rims_fabric_m0_server`，Java25 `run_dedicated_smoke.py` PASS：ready 12.197s、协议 779、MC26.4.1、状态无玩家、11 项检查通过、exit 0；Loader 确认 RIMS，日志首次自动落盘三个示例并发布 `generation=1, definitions=3, filesRead=3`。随后同目录独立控制台驱动执行 `rimsitem list`（3 个 id、generation1）、`rimsitem reload`（generation2、3 定义）、`rimsitem` 帮助，正常 `stop` exit 0。原始摘要与日志见 [证据摘要](evidence/item-authoring-v1-evidence.txt)。
- 同最终 JAR 的真实客户端实机记录：[实机证据](evidence/item-authoring-v1-live-client-evidence.txt)、[原始日志](evidence/item-authoring-v1-live-client-console.log)。测得的是登录/物品送达/关闭流程及生产组件的实际呈现，不替代未覆盖分支的自动测试或控制台回归；早期 `110ee387…` 构建的登录证据仍只作历史。RFM-012 风险是否正式关闭由架构验收决定；其他 Phase 2 风险与 Phase 3 门禁不变。

- v1.1 增量验证（本次，最终工作树）：门禁命令同上，`clean build verifyModuleBoundaries verifyPackaging` exit 0，`BUILD SUCCESSFUL in 20s`，RFM-006 OK 17 条声明边，输出 `Packaging verification PASSED`。生产 JAR `modules/rims-core/build/libs/rims-0.1.0-m0.jar`，145,278 bytes，SHA-256 `f9cb6673ef8aca22cc01ccad26b7d4875a449433dd8d74fa854d447c2093747a`，92 个文件条目。测试 100/100 通过、0 失败/错误/跳过（api 46、data 36（解析 25 + 目录 11）、services 11、core 7）。三个新字段的解析诊断、工厂组件写入、未知附魔/不可耐久载体/超载体耐久的拒绝均由自动测试覆盖；没有新增 class 或资源文件，打包白名单未改动。
