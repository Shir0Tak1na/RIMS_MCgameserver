# RFM-012 原版载体物品身份试验报告

> 状态：**限定的工程验证已通过（2026-12-30）**。这是独立本地分支 `spike/rfm-012-item-identity` 上的诊断试验，不是正式物品契约、生产物品服务、资源包或完整游戏玩法。正式判据以路线图/实现规范为准；本报告不开放 Phase 3。

## 1. 要回答的问题

RIMS 面向原版客户端提供大量自定义物品。ADR-002 要求身份来自**原版载体 + 目标版本支持的数据组件**，而不是显示名、材质、CustomModelData 或资源包。RFM-012 首先验证以下最小假设是否可行：

1. 服务端能否只使用原版物品作为载体，把有版本的结构化身份写入单个 `ItemStack` 的持久数据，而不修改纸、金粒等原版全局原型？
2. 同一逻辑物品能否合法存在多个实例、按原版规则堆叠/拆分/复制，同时普通同类原版物品仍是独立的 `NotRimsItem`？
3. 结构被改坏、ID 伪造、载体或数量不符合声明时，能否得到明确的 `Invalid` 而不是崩溃或误识别？
4. 没有安装 RIMS 客户端模组的真实 26.4.1 客户端能否加入并操作这些服务端物品，让服务端继续正确识别？

## 2. 试验范围与实现位置

- 独立 Gradle 工程 `spikes/rfm-012`，Mod id `rims-rfm012-spike`，`environment=server`；**无生产模块依赖、无生产代码修改、不进入 `rims-0.1.0-m0.jar`**。
- Java 包 `io.github.shir0tak1na.rims.spike.items`。仅作诊断的等级/业务名 `behavior` 不执行任何玩法。
- 不注册新的 `DataComponentType`、原版物品、方块、实体、配方或网络通道；只使用原版 `minecraft:custom_data`（`DataComponents.CUSTOM_DATA`）和 `minecraft:max_stack_size`（`DataComponents.MAX_STACK_SIZE`）。
- 试验分支的入口仅在隔离测试服提供演示命令；不是给物品作者的正式加载入口。

## 3. 候选身份封装 schema 1

身份存储在原版 CustomData 的 `rims:item` 键下。其他模组/原版在 `custom_data` 下的其他键不被视为本模组身份字段，解码时只读取并校验 `rims:item`。

```nbt
custom_data: {
  "rims:item": {
    "id": "rims:pubb/emt_launcher",          // 必填 string，稳定逻辑物品 ID
    "schema": 1,                            // 必填 int，身份封装版本
    "attributes": { "charge": "3", "cooldown": "20" } // 可省略；若存在须为 string -> string
  }
}
```

- `id`：命名空间 `[a-z0-9_.-]+`，路径 `[a-z0-9_./-]+`，恰有一个冒号，总长上限 256。冒号前的命名空间不等于原版注册表命名空间；逻辑 ID 不注册到原版注册表。
- `attributes`：当前是**字符串属性包**，不是通用 NBT、不是脚本、不是类型化配置的替代品。键 `[a-z][a-z0-9_.-]*` 最长 64；值最长 256 UTF-16 码元且必须是合法 Unicode 文本；最多 32 项。写入时按键排序、不可变，空表可省略。数字/布尔解释若有需要由更高层定义，此层不猜类型。
- 写入器只写 schema 1，不写未识别字段。`CUSTOM_NAME` 等展示字段独立于身份；演示给物品改名后识别不变。

### 3.1 三态读取

`RimsItemService.identify(ItemStack)` 返回密封接口 `RimsItemIdentification`：

| 观察 | 状态 | 语义 |
| --- | --- | --- |
| 没有 `custom_data`，或其中没有 `rims:item` | `NotRimsItem` | 普通原版/其他模组物品，不属于 RIMS |
| 封装语法、schema、属性合法；ID 已声明；载体、堆叠策略、允许属性、数量都符合声明 | `Valid(RimsItemView(definition, data))` | 服务端可依据稳定逻辑 ID 和属性继续工作 |
| 存在 `rims:item` 却不能证明它是受支持的 RIMS 物品 | `Invalid(Optional<claimedId>, InvalidReason)` | 不静默退回普通原版；不猜测旧版本；可诊断 |

已实现 12 个无效原因：`MALFORMED_IDENTITY_ROOT`、`MISSING_FIELD`、`UNEXPECTED_FIELD`、`WRONG_FIELD_TYPE`、`INVALID_ITEM_ID`、`UNSUPPORTED_SCHEMA`、`INVALID_ATTRIBUTES`、`UNKNOWN_ITEM`、`CARRIER_MISMATCH`、`ATTRIBUTE_NOT_ALLOWED`、`COUNT_OUT_OF_RANGE`、`STACK_POLICY_MISMATCH`。只有能安全提取出合法 ID 时 `claimedId` 才存在；`rims:item` 根存在但类型错误归 `MALFORMED_IDENTITY_ROOT`；其他 payload 键一律 `UNEXPECTED_FIELD`。旧 schema 2 等目前明确拒绝，不会迁移或假装有效。

### 3.2 定义、工厂与校验边界

`RimsItemDefinition` 包含逻辑 ID、一个原版物品载体、schema、最大堆叠 1..99、诊断用 `behavior`、允许的属性键集合。`RimsItemRegistry.compile` 拒绝重复 ID、空值、未知载体与高于原版上限的堆叠策略。**堆叠策略只允许收紧**（原版上限为 64 时声明 16/1 合法，声明 65/99 非法）；这里使用原版 `MAX_STACK_SIZE` 组件，并且只设置在新栈上，不修改原版静态原型。

`RimsItemSpikeService.create(...)` 验证已知 ID、允许属性和数量，再构造实际原版 `ItemStack` 并附加身份；每个调用产生独立类型实例。分堆/复制后仍是合法类型实例。若把身份搬到错误原版物品、改成未知 ID、或不满足声明数量和堆叠上限，读取拒绝。

**这里只有结构性类型身份，没有实例唯一性、所有权或防伪签名。** 能编辑 NBT 的创造模式/指令或其他模组可以复制有效字节；`rims:general/coin` 被复制出的两份都是该逻辑物品。需要唯一归属令牌、随机实例 ID、反作弊或交易账本时，必须在后续受信服务端流程中另行设计，不能宣称本试验已防止复制。也没有 RNG/抽取/数值业务。

## 4. 可复现验证

环境：Minecraft Java 26.4.1、Fabric Loader 0.20.1、Fabric API 0.170.1+26.4.1、Java 25、Windows 本地，无 push/远端 CI。工具链及隔离构建见 [本地说明](../operations/LOCAL_BUILD_AND_SERVER.md)。

### 4.1 JUnit：8/8，重复 3 次通过

命令：`./gradlew :spikes:rfm-012:test --rerun-tasks --no-daemon --console=plain`。三次 exit 0（24s、17s、15s；含 Gradle 配置）。最后一次 XML：8 tests，0 failures，0 errors，0 skipped。覆盖：工厂与合法多实例；普通原版/无关 CustomData；复制分堆/组件补丁与原型不变；逐栈堆叠策略与篡改；伪造 ID/错载体/改 ID；属性类型、界限与声明检查；NBT 写入/读回；注册表与非法 ID 拒绝。见 [测试摘要](evidence/rfm012-junit-summary.txt)。

限制：为让独立 JUnit 在无 MinecraftServer 时运行，测试在 `SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();` 后手动给 paper/gold_nugget/stick/diamond_sword **最小本地原型**绑定最大堆叠组件。它证明该组件逻辑与内存栈行为，不等价于独立世界存档集成；实际游戏环境结论由下节 Dedicated Server 实测补足。

### 4.2 真实 Dedicated Server：运行时自检 12/12 通过

独立目录 `_rfm012_spike_server_20261230`（与已验收 M0 服务器分开）。安装三个 JAR：

| JAR | bytes | SHA-256 |
| --- | ---: | --- |
| fabric-api-0.170.1+26.4.1.jar | 1846734 | `f12968c58ba86ada3840f3cab59db7e695974498b7aa85f7b8c759201a1f977b` |
| rims-0.1.0-m0.jar（已接受生产基线） | 33176 | `c555af6d5b75458275129ccca36b75084176672a92607f7f6ef19d46f758e54d` |
| rims-rfm012-spike-0.1.0-m0.jar | 35144 | `eea8e90af751a93731d84f935b7b7282c92cff7a6cf8aeb4eb6de406d90f1985` |

在 Java 25 执行 `python tools/ci/run_dedicated_smoke.py --server-dir ../_rfm012_spike_server_20261230 --port 25579 --ready-timeout 180 --stop-timeout 90`，exit 0：11/11 烟雾检查 PASS，ready 12.329s，status 26.4.1，无致命启动标记，正常 stop 退码 0。见 [烟雾报告](evidence/rfm012-dedicated-smoke-report.json)、[控制台](evidence/rfm012-dedicated-console.log)。

服务器启动完成回调中，对已绑定真实原版原型的服务运行 12 项无漂移断言，日志：

```text
RFM012 server self-check PASS checks=12 carrier=vanilla-custom-data schema=1 launcherMax=1 coinCount=7+5 ticketMax=16
```

包括：真实 paper 承载 launcher 时该栈 maxStack=1 而新造普通纸仍为64；第二把 launcher 独立有效；12 个 coin 拆出 5 后两份数量和身份合法；复制有效；普通纸/金粒是 `NotRimsItem`；改成 `rims:ghost` 得到 `Invalid UNKNOWN_ITEM`；launcher 身份移到木棍得到 `Invalid CARRIER_MISMATCH`；paper ticket 上限16有效；数量17得到 `Invalid COUNT_OUT_OF_RANGE`。自检位于真实服务端生命周期，不代替下面的客户端观察。

调试记录（已修正于最终 JAR）：首次把注册表构造放在 `onInitialize`，因 `Item.getDefaultMaxStackSize` 抛出 `NullPointerException: Components not bound yet` 启动失败；改为 `SERVER_STARTED` 时构造后解决。第二次命令参数用 Brigadier 通用 `StringArgumentType.string()` 被此版本 Fabric 命令校验拒绝：`UnsupportedOperationException: Invalid argument type: string()`；改用原版可序列化的 `IdentifierArgument.id()` 后启动与执行通过。失败发生在诊断入口/接线层，暴露的是目标版本真实 API 约束，最终产物已实测，不将失败日志充当成功证据。

### 4.3 真实客户端：无 RIMS 客户端模组，观察成功（限定）

负责人用现有 26.4.1 客户端实际加入新隔离服。关键交叉证据：

- **客户端**：独立目录 `26.4.1-Fabric 0.20.1-NoMod`，`mods` 只有 Fabric API；客户端日志声明 `Loading Minecraft 26.4.1 with Fabric Loader 0.20.1`，加载列表只有 `fabric-api 0.170.1+26.4.1`（其内部模块）和 `fabricloader 0.20.1`，**没有 RIMS 或 RFM-012 客户端 JAR**。19:35:27 连接 `127.0.0.1:25579`，19:35:30 起收到并回显演示包与检查结果。见 [客户端日志](evidence/rfm012-client-nomod-latest.log) 的加载列表与末尾 19:35–19:36 会话；文件前段另有更早连接其他服务器的记录，不属于本次证据。
- **服务端**：19:35:29 `Sh1noMio[...logged in with entity id 99 ...]` 与 `joined the game`；同一秒演示包发放日志；随后 19:35:49–19:36:21 服务端记录 7 次 `RFM012 INSPECT VALID` 与 1 次 `NOT_RIMS ... item=minecraft:air`，玩家均为 Sh1noMio。见 [实机服务端日志](evidence/rfm012-live-server-console.log) 第74–84行。19:37:36 由控制台正常 `stop`，服务端退码0、端口不再监听，玩家断开。

客户端实际执行了三次物品的检查，其中前三次连续 VALID 后改测其他物品；含重复核对。最关键的返回样例：

```text
RFM012 INSPECT VALID id=rims:misc/stacked_ticket schema=1 attrs={tier=gold} carrier=minecraft:paper count=5 maxStack=16
RFM012 INSPECT VALID id=rims:general/coin schema=1 attrs={value=7} carrier=minecraft:gold_nugget count=3 maxStack=64
RFM012 INSPECT VALID id=rims:pubb/emt_launcher schema=1 attrs={charge=3, cooldown=20} carrier=minecraft:paper count=1 maxStack=1
RFM012 INSPECT NOT_RIMS ordinary vanilla or empty item=minecraft:air
```

因此可复现地确认：一个没有 RIMS 客户端组件的 26.4.1 Fabric 客户端能加入、收到服务器发放的带自定义身份的纸/金粒、发送检查命令，显示名与属性/载体/堆叠策略在服务端正确保留。**没有测纯 Mojang 无 Fabric Loader 的客户端**（此客户端有 Fabric API）；`NOT_RIMS` 那次观察到的是空手，不是泥土，不能据此声称测试了普通泥土。聊天日志能证明客户端收到了消息和命令往返，不等价于已逐像素验收自定义外观或资源包拒绝；本次没有要求安装资源包，也没有修改本机原客户端目录做无模组对照。

## 5. 结论、限制与下一步

**限定的 RFM-012 假设已验证：** 在目标版本上，以原版物品为载体，用原版 CustomData 封装稳定命名空间 ID、schema 和受校验字符串属性，并逐栈使用原版最大堆叠组件收紧上限，配合三态读取，可作为后续自定义物品原型的候选身份底座；现有真实 26.4.1 Dedicated Server、单元测试及无 RIMS 客户端实测支持这一点。

**未验证，不得冒充已完成：**

- 未提升为正式生产契约/生产物品服务，未合并生产分支；实验 NBT 布局、错误枚举、诊断命令都不应被物品作者当成冻结格式。
- 没有正式手写定义格式/语法、运行时加载器、热重载、内容校验器或可发布演示包；这些是继续推进时要单独设计并验证的工程。
- 没有真实容器互移/槽位堆叠合并/死亡掉落/丢弃拾取/跨维度或跨存档重载的世界级验收；分堆/复制测试及 NBT 往返是受限的栈级测试，真实客户端只观察了三件演示包的识别。
- 没有旧 schema 数据迁移器；当前明确拒绝非1。没有 `Invalid` 的修复/洗白流程、审计日志留存策略或 UI 反馈规范。
- 没有资源包拒绝/缺失对照、专有模型或材质；没有反伪造/唯一实例令牌；没有掉落表抽取、战斗/技能效果、装备槽、GUI 或 Phase 3 玩法。
- 不声称完成了 RFM-007..011、014 或整个 Phase 2；其余风险仍按路线图推进，Phase 3 维持关闭。
