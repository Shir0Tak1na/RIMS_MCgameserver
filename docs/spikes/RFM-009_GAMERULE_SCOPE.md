# RFM-009 — Gamerule Scope Spike

- 日期：2026-12-30（Asia/Shanghai）
- 分支：原作用域 Spike 为 `spike/rfm-009-gamerule-scope`，基于本地 `fabric/rewrite` 提交 `30e43c9a`；2026-12-31 替代方案可行性续作位于 `spike/rfm-009-behavior-arbitration`（同一历史 + 新隔离模块与报告 §6）。仅隔离实验，不合并生产。

> **2026-12-31 续作状态更新：** §1–§5 保留原作用域/拒绝 per-instance lease 的实测与历史策略。§6 已按 v3.2 §3 实现并实测两类替代：实例上下文行为控制 fall_damage，以及单全局规则 `keep_inventory` 的持久仲裁/恢复。报告自评更新为 **`Rejected + Alternative`（限定 Spike 级可行性；待 v3.2 独立复核）**；ADR-REV-005 仍待审查，不等于正式 Issue 已关闭或生产 RFM-032 已完成。
- 形式：实际映射 API 审查 + MC26.4.1 Dedicated Server 原生 gamerule 命令/跨维度读写/重启持久化实验；不新增生产代码或 JAR。
- **结论：`Validated（限定为 MC26.4.1 作用域与持久化结论）`。** Gamerule 是服务器/存档级全局规则；不能表达两个并发实例要求不同值的隔离语义。**拒绝把 per-instance gamerule 状态或 gamerule 租约作为多实例隔离基础**；改用实例自有、带显式 Context 的行为实现，或在确实只能全局配置时明确限制为单实例/拒绝冲突并接受外部管理员变更风险。

## 1. 实际 API（MC26.4.1 官方映射）

- `net.minecraft.server.MinecraftServer.getGameRules()` 返回 `net.minecraft.world.level.gamerules.GameRules`（注意包名是 `gamerules`）。`MinecraftServer.overworld()`、`getWorldData()` 同样提供服务器/世界级入口；`ServerLevel.getGameRules()` 也返回规则集。
- `GameRules.get(GameRule<T>)` 读取、`GameRules.set(GameRule<T>, T, MinecraftServer)` 写入；第三个参数是服务器，不是玩家/实例/维度。`copy(FeatureFlagSet)` 是复制规则集，不产生按玩家覆盖。
- `GameRule<T>` 是不可变规则描述：`id()`、`getIdentifier()`、`getIdentifierWithFallback()`、`getDescriptionId()`、`serialize(T)`、`deserialize(String)`、`valueClass()`、`defaultValue()`、`gameRuleType()`、`category()`、`argument()`、`valueCodec()`、`requiredFeatures()`。
- `GameRuleMap extends SavedData`，由 world data 持久化，字段 `CODEC`/`TYPE`，方法 `of/get/set/reset/remove/keySet/size`；存档级数据与服务器级读取一致。未发现 per-player/per-instance 规则 map 参数。
- 典型常量（真实映射）：布尔 `KEEP_INVENTORY`、`PVP`、`FALL_DAMAGE`、`NATURAL_HEALTH_REGENERATION`、`SPAWN_MOBS`、`SPAWN_MONSTERS`、`MOB_GRIEFING`、`TNT_EXPLODES`、`FIRE_DAMAGE`、`DROWNING_DAMAGE`、`IMMEDIATE_RESPAWN`、`COMMAND_BLOCKS_WORK`、`SEND_COMMAND_FEEDBACK` 等；整数 `RANDOM_TICK_SPEED`、`RESPAWN_RADIUS`、`PLAYERS_SLEEPING_PERCENTAGE`、`MAX_ENTITY_CRAMMING` 等。每条规则需要按 id/类型/默认值与作用域登记，不能假定所有 gamerule 都适合实例逻辑。

## 2. 真实服务器命令观察

隔离目录 `_rfm009_spike_server_20261230` 从既有服务端克隆，移除所有 RIMS 模组 JAR，仅保留 Fabric API；online-mode=true、127.0.0.1:25579。原版规则命令与模组读取的是同一套 `GameRules` 状态。客户端 `Sh1noMio` 在两次启动中均正常登录；没有修改该账号物品/位置做游戏行为实验。

### 2.1 命名与默认值

- 21:29:37 `gamerule keepInventory` 与 `gamerule naturalRegeneration` 被原版命令以 `Incorrect argument for command` 拒绝。MC26.4.1 实际命令 ID 是 snake_case：`keep_inventory`、`natural_health_regeneration`、`pvp`、`fall_damage` 等。
- 实测初始 `keep_inventory` 为 `false`，`pvp` 为 `true`。不能把旧版 camelCase 名字写死为正式 ID；应使用映射的 `GameRule.id()`/identifier。

### 2.2 写入与后写覆盖

- 21:29:49 在服务器上下文写 `keep_inventory true`，立即读取为 true；写 `fall_damage false`、`pvp false` 均立即生效。
- 随后 `execute in minecraft:the_nether run gamerule keep_inventory`、`the_end`、`overworld` 三个执行上下文读到同一个 true：规则不是按维度分别存储。
- 再写 `keep_inventory false`，所有上下文同一值变为 false。21:30:00 从 `execute in minecraft:the_nether` 上下文写 `keep_inventory true`，随后普通服务器命令读取为 true；Nether 上下文写入改变整个服务器的值。
- 没有实例/玩家身份参数；两个逻辑实例写同名规则语义上就是同一全局变量上的后写覆盖，不能通过约定命名变成私有状态。

### 2.3 持久化与恢复

- 停止前保存 `keep_inventory=true`、`natural_health_regeneration=false`、`pvp=true`、`fall_damage=false`；`save-all flush` 后正常 stop exit0。磁盘 `world/data/minecraft/game_rules.dat` 为 814 bytes，SHA-256 `d7973eec395c6ec5e762ac18efe2347bcf7cdad4881060301d73d55303712553`。
- 重启同一世界后（21:30:32 Done，Sh1noMio 21:30:38 登录），21:30:43 读取：`keep_inventory=true`、`natural_health_regeneration=false`、`pvp=true`、`fall_damage=false`；在 Nether 上下文读 `keep_inventory=true`，在 End 上下文读 `fall_damage=false`。非默认值跨重启保留，证明规则集是存档级持久状态，不是内存中每实例临时值。
- 随后显式写回服务器选择值：`keep_inventory=false`、`fall_damage=true`、`natural_health_regeneration=true`（pvp 本来就是 true），保存并 stop exit0。最终磁盘 `game_rules.dat` 817 bytes，SHA-256 `1d3009420c11b50b3161793de04deda9c4d87345ad1292666a5d9b08996d4f09`。恢复过程必须由上层记录原值并显式写回；没有每实例自动回滚。

### 2.4 原始日志

- [重启前完整会话](evidence/rfm009-gamerule-before-restart.log)：109 行，7874 bytes，SHA-256 `f312afb15de2f22d8322722b61adad21ba329b69555376c14f255e8374c52c6f`。
- [重启后查询与恢复](evidence/rfm009-gamerule-after-restart.log)：93 行，6431 bytes，SHA-256 `603fada427a075a30b170fefb07f414a2f2276014e8b552fa21efca89ceee08d`。日志末尾 `rimsreload` 是控制台测试键入的无效探测命令，与 RFM-009 或任何模组无关；它不改变规则结果。
- 两次服务器退出码均 0，最后端口无监听。副本只用于实验，未动正式 `_rims_fabric_m0_server` 或生产分支。

## 3. 工程策略

1. **默认禁止把 gamerule 当实例私有状态。** 它没有 player/instance 作用域；实例定义不得声称某个 gamerule 只影响自己。
2. **优先实例自有行为。** 需要每局不同规则时，在 RIMS 受控回调/服务中使用显式 GameContext/InstanceId 判定（如击杀掉落、伤害、生成等事件路径），不要修改全局规则；对应事件行为仍需各自风险 Spike 验证。
3. **只读共享规则安全。** 多个实例可读取全局值作诊断/一致性判断，但外部管理员/其他插件可以改值；若行为正确性依赖它，必须把变化纳入重检或视为环境失效。
4. **若某能力只能由全局 gamerule 控制：** 选择排他全局租约，只有拥有者可修改；其他并发实例必须拒绝启动或明确降级，不能静默覆盖。租约需记录 owner、原值、允许值与恢复责任；启动前若值与基线不一致，拒绝还是接管必须由策略显式决定。
5. **恢复与崩溃不是自动的 per-instance 回滚。** 规则写入会持久化到 world data；单实例结束/断线不会回滚。生产实现需管理员原值快照、显式恢复、冲突/过期租约与重启恢复；外部管理员改值要可观测。本 Spike 只给出策略，不实现全局租约服务。
6. **规则登记。** 未来若需要接入某条规则，按 `GameRule.id()`、类型、默认值、类别、原版命令名、影响范围、是否允许并发建表；未验证条目不得作为实例核心依赖。

## 4. 限制与未测

- 这是作用域/API/持久化风险 Spike，不是生产规则管理实现；没有新增 Fabric 测试模组，也没有编写 gamerule 租约代码或 JUnit。API 签名通过实际映射 JAR 检查，运行时事实通过原版命令在真实 Dedicated Server 观察。
- 未对每一条规则做玩家行为级验证（例如 keepInventory 死亡实测、自然回血、PvP 伤害等）；它们只登记为规则作用域结论，不宣称游戏效果验收。
- 未测旧世界版本迁移、数据包修改默认值/可用规则集、权限绕过、第三方模组直接写 GameRules、多人管理与种族插件交互。
- 未做租约并发/恢复实现与性能测试；第3节是不可绕过的设计和后续验收约束，不表示已经实现。

## 5. 决策

**RFM-009 可本地收口：`Validated（限定作用域/持久化风险结论）`。** 拒绝用全局 gamerule 为并发实例提供独立配置；每局行为优先实例自有代码，全局独占规则只能显式租约/拒绝冲突并记录恢复。该结论来自 MC26.4.1 实际运行与映射 API，其他 Phase2/3 门槛保持原状态。

## 6. 替代方案 Spike 级可行性验证（2026-12-31，`spike/rfm-009-behavior-arbitration`）

### 6.1 新产物与范围

- 新隔离模块 `spikes/rfm-009`：纯 Java `GlobalRuleArbiter` 策略 + Fabric 诊断模组 `RimsRuleSpikeMod`；生产代码与 JAR 未改，不建立生产 API。实验 JAR `rims-rfm009-spike-0.1.0-m0.jar`：**17,590 bytes，SHA-256 `c78a355c3155dbbbcb9af0aabc3673d6f8df56dfb5c7c7cebaf2195ea532e0bd`**。
- 两项独立实验共用同一 MC26.4.1 / Java25 隔离服 `_rfm009_spike_server_20261230`（127.0.0.1:25579，online-mode=true；白名单两份正版测试账号，临时权限未授予玩家，ops 始终 `[]`）：
  1. **实例内行为（首选方案）：** `ServerLivingEntityEvents.ALLOW_DAMAGE` 判定受伤玩家及 `minecraft:fall` 伤害源，按显式实例归属决定是否放行；不修改全局 `fall_damage` gamerule。`instance-alpha` 允许，`instance-beta` 拒绝。
  2. **仅全局规则仲裁：** 对实际 `GameRules.KEEP_INVENTORY` 实现 `/rimsrule acquire <holder> <true|false> | release <holder> | status | ack-drift`。Journal `world/rims-rfm009-arbiter.properties`（version/rule/original/target/state/holders）在写规则前写入临时文件、force、读回、原子替换；写规则后 `saveEverything(false,true,true)`。仲裁记录为单全局所有权/引用计数，不是 per-instance isolation。
- 作用域注意：仲裁实现只针对 `keep_inventory` 这一条布尔规则，代码用 `original/target` 布尔值；没有验证任意类型、任意规则表或所有规则枚举。行为实验只针对玩家 `fall_damage` 事件，是方案可行性的最小代表，不是所有玩法行为的覆盖证明。

### 6.2 实机行为对照：同一摔落伤害，两实例不同结果，全局规则不变

- 原始证据：[重启后的完整控制台](evidence/rfm009-arbiter-after-restart.log)，146行，12,835 bytes，SHA-256 `6dfc7c3c95904ea8b035f56ea11c42042c304dc971dc54309094e7d66aed2787`。
- 两正版账号同时在线。21:17:07 分配：`Sh1noMio UUID 1334961f-2909-4ef9-ae72-260213eccb23 -> instance-alpha policy=allow_fall_damage`；`RyuTak1 UUID 26aab0e7-557f-4eba-8955-65de2216f816 -> instance-beta policy=deny_fall_damage`。21:17:42 难度设 Peaceful，确保无怪物干扰。
- 第一次尝试（21:17:23）中 alpha 测试者刚被原版僵尸击杀（`Sh1noMio was slain by Zombie`，health0），因此 alpha 的 `/damage ... fall` 没有有效生命可扣；只有 beta 事件取消记录。该次无效对照不计入通过证据。
- 21:17:55 干净重测：两玩家 health 均 20.0f。原版控制台分别执行 `damage Sh1noMio 4 minecraft:fall` 与 `damage RyuTak1 4 minecraft:fall`：
  - alpha 日志 `RIMS009 behavior player=Sh1noMio instance=instance-alpha behavior=fall_damage allowed=true amount=4.0 sourceType=minecraft:fall globalFallDamageRule=true ... thread=Server thread`，随后 `Applied 4.0 damage to Sh1noMio`，读取 **health=16.0f**（20→16）。
  - beta 日志 `RIMS009 behavior player=RyuTak1 instance=instance-beta behavior=fall_damage allowed=false amount=4.0 sourceType=minecraft:fall globalFallDamageRule=true ...`，随后 `behavior_cancel ... reason=instance_policy globalGameruleUnchanged=true`，原版 damage 返回 `Target is invulnerable to the given damage type`，读取 **health=20.0f 不变**。
  - 同一时间 `gamerule fall_damage` 仍为 `true`，`RIMS009 status ... globalFallDamageRule=true`；`keep_inventory` 仲裁值保持 `false`。日志字段 `globalRuleStill=false` 是仲裁器 `keep_inventory` 的实际值，不是 fall_damage；后者以 `globalFallDamageRule=true` 及原版 gamerule 输出为准。
- 结论：在服务端真实伤害事件上，同一全局规则开启时两个实例按各自上下文得到不同行为结果，全局 gamerule 未为任何实例改写。该实验使用原版 `/damage` 的 `minecraft:fall` 伤害源，不是自然摔落或 PvP 实测；结合 `ALLOW_DAMAGE` 的其他特殊实体限制（RFM-010 的 ArmorStand 经验），生产必须逐行为验证并补充未覆盖实体路径。

### 6.3 全局仲裁：实机共享、冲突拒绝、最后持有者恢复

- 原始证据（强杀前完整会话）：[rfm009-arbiter-before-kill.log](evidence/rfm009-arbiter-before-kill.log)，128行，12,826 bytes，SHA-256 `5feba17c6e506140c94c015876aca099d71b2468d3aa776e49325e0131f6b710`。
- 初始实际 `keep_inventory=false`。21:02:17 按顺序：`rims:alpha` 申请 `true` → Journal 落盘 `original=false target=true state=ACTIVE holders=[rims:alpha] durableBeforeMutation=true`，随后写规则 `actualAfter=true`；`rims:beta` 同值 `true` → `SHARED`，`holders=[rims:alpha, rims:beta] ruleWrites=0`；`rims:gamma` 申请冲突值 `false` → `CONFLICT_REJECTED actual=true holders` 不变、`ruleWrites=0`。
- `release rims:alpha`：`RELEASED_STILL_HELD`，Journal holders 剩 `[rims:beta]`，仍全局 true、`ruleWrites=0`；`release rims:beta`：最后持有者释放，`RESTORE_ORIGINAL actualBefore=true restoredOriginal=false actualAfter=false holders=[] recordCleared=true ruleWrites=1`，Journal 删除；原版 `gamerule keep_inventory` 确认 false。

### 6.4 管理员中途改值与显式锁定

- `rims:drift` 申请 true 后，真实全局 true；外部管理员执行原版 `gamerule keep_inventory false` 改成 false。`rimsrule status` 立即记录 WARN `drift_reported actual=false original=false target=true preserved=true overwritten=false recordLocked=true`，并把 Journal state 置为 `DRIFTED`。
- 随后 `release rims:drift` 和新申请 `acquire rims:other true` 均得到 `DRIFT_LOCKED`、`ruleWrites=0`；两次原版 gamerule 读取保持管理员值 false，没有盲目恢复 target 或 original。只有显式 `rimsrule ack-drift` 才清除 DRIFTED 记录（`preserved=true overwritten=false ruleWrites=0`），实际仍 false。之后 status `record=null`。
- 含义：系统只对匹配自身事务记录的值恢复；管理员/其他模组越权改值被视为外部漂移，暴露给管理员人工处置，不声称能阻止外部写共享全局 State。

### 6.5 持有期间强制杀进程与重启恢复

- 21:02:39 `rims:kill` 申请 true：Journal 88 bytes 持久为 ACTIVE original=false target=true holders=[rims:kill]；规则真实 true 且 `saveEverything(false,true,true)` 已保存。
- 使用 Windows `taskkill /F /PID 32276` 强制终止 Java 服务端进程：端口无监听，驱动退出记录 1；**Journal 文件仍在**（崩溃中断不是正常 release，没有进入最后持有者恢复流程）。
- 21:03:29 重启同一世界：`runtime_started actual=true` → `recovery_loaded original=false target=true holders=[rims:kill] persistedState=ACTIVE actual=true`（证明实际规则在掉进程后仍为 target true，不是仅内存值）→ `recovery_action=restore_original actualBefore=true restoredValue=false actualAfter=false durable=true recordCleared=true`，Journal 文件删除。21:03:39 原版 `gamerule keep_inventory` 输出 `currently set to false`，`rimsrule status actual=false record=null`。
- 恢复策略：ACTIVE 记录若当前等于 target 则写回 original 并清除；若当前已是 original 则只清记录不写；布尔规则实际非 target 即 original，运行中 drift 检测由 inspect/acquire/release 锁定。真正任意第三值的保留逻辑在纯 Java `recover` 中体现为 DRIFTED 保留，但没有在 MC 实际规则上造出第三值。

### 6.6 自动测试、门禁与证据摘要

- `GlobalRuleArbiterTest` **5/5 通过**：首次获取改变目标、同值共享、幂等与冲突拒绝；非持有者/中途释放/最后持有者恢复；管理员漂移锁定与显式 acknowledgement；恢复 target/已 original；同原值申请无需写规则。
- 全量门禁 `./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain` exit 0，`BUILD SUCCESSFUL in 49s`；生产92项 + RFM-009纯 Java 5项通过，0失败/错误；RFM-006 OK 7条声明边、打包通过；生产 JAR 仍 108,854 bytes SHA-256 `22c39528781070731de0d835c8c21708c2da2f93e88240c40d8a64db1ce75285`，实验 JAR 重构建同摘要。
- 证据摘要：[rfm009-alternative-evidence.txt](evidence/rfm009-alternative-evidence.txt)。服务端最后正常停服 exit0、端口无监听、ops `[]`、Journal 无残留；测试服白名单增加第二账号仅发生在隔离运行目录，不影响生产源码。

### 6.7 自评与剩余生产条件

- **报告自评：`Rejected + Alternative`（限定 Spike 级可行性，待独立复核）。** 原 per-instance gamerule lease 方案已被作用域事实否定；v3.2 §3.2 已记录替代原则，本节用真实 MC 证据验证两种替代路径可行：实例上下文行为对不同实例给出不同 fall_damage 结果而全局规则不变；单全局 keep_inventory 仲裁可共享/拒绝冲突/最后释放恢复/强杀恢复/漂移不覆盖。
- 仍未生产化：仲裁只实现 `keep_inventory` 布尔规则，其他全局规则需逐条分类；没有通用规则注册表、租约超时/所有者存活绑定、管理员查询/批准 UI、并发多线程 API 或性能/高频请求压测。行为只测 `minecraft:fall` on ServerPlayer，未测自然摔落、PvP 实击、其他生物/来源、且 RFM-010 已表明特殊实体可能绕过 damage 事件；生产需逐条行为验证。
- 生产归属按 roadmap：RFM-032 Gamerule Behaviour Isolation, Global Arbitration and Restoration；RFM-017/生命周期交接全局原值持久状态仍需独立审查。未开放 Phase 3，未合并生产，未执行 push（代理不可用）。
