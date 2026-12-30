# RFM-009 — Gamerule Scope Spike

- 日期：2026-12-30（Asia/Shanghai）
- 分支：`spike/rfm-009-gamerule-scope`，基于本地 `fabric/rewrite` 提交 `30e43c9a`；仅本地，不 push、不合并。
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
