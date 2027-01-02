# 竞技场快照与恢复安全：v3 审查案核对与本轮修复

> 基线：`feat/pubb-migration` @ `252d8b3a`（审查范围 `dc697107..252d8b3a`）  
> 核对方式：对基线代码静态阅读 + `rims-core` 单测；**本轮没有做 Dedicated Server 实机验证**，
> 因此下文把「代码事实」与「实机行为」分开写，未实测的一律标为待实机。

## 1. 逐条核对

审查案（`RIMS_Runtime_Audit_and_Next_Steps_v3_merged.md`）的结论方向正确，但其中若干条的
**严重程度与基线代码不完全一致**。以基线代码为准的核对结果：

| ID | 审查案结论 | 基线代码事实 | 本轮处置 |
|---|---|---|---|
| N-02 | 恢复顺序 `ITEMS→POSITION→GAME_MODE`，溢出物品落在 arena 后被 `resetArena` 删除 | **成立**：`RimsArenaRestore.RESTORE_ORDER = [ITEMS, POSITION, GAME_MODE]`，`restoreItems` 用 `player.drop` 就地掉落，`/pubbgame stop` 随后 `resetArena` 丢弃 arena 内非玩家实体 | 已修：顺序改为 `POSITION→ITEMS→GAME_MODE` |
| C-01 | 单一 `itemsIsolated` 不足以描述部分恢复，重试可能重复发放 | **比审查案更严重**：`restore()` 在第一步之前就 `store.remove(id)`，任何一步失败都同时丢失记录与未恢复部分（原 `Outcome.PARTIAL` 的注释是「快照已删除」） | 已修：三步各自成功后写入进度标记，全部成功才删除记录；重试从断点续做 |
| N-01 | 快照仅内存；`SERVER_STOPPING` 只卸载 HUD | **成立**：`RimsCore` 的 `SERVER_STOPPING` 只 `unmountHud` + `shutdown` | 部分修：停服时交还在线玩家快照（缓解）；**不落盘**仍是已知限制 |
| N-03 | 恢复只判在线、不判存活，死亡界面会把物品写进将被替换的实体 | **成立**：`Effects` 只有 `online(id)` | 已修：新增 `restorable(id)`（`isAlive && !isRemoved && health>0`），否则 `DEFERRED` 保留快照并在 `AFTER_RESPAWN` 重试；实机时序待验证 |
| N-04 | `join` 不看对局状态与名单结果 | **成立**：`join` 无条件 `office.join` + `sendToArena`，已淘汰者会被送回场内并切回 `SURVIVAL` | 已修：淘汰者拒绝；非参赛者在 `RUNNING` 及之后拒绝（仅 `IDLE`/`AIRDROP` 接受报名） |
| N-05 | 缺 `DISCONNECT`/`JOIN` 监听，对局中退出仍计存活 | **成立**（无断线监听） | 未修：断线即淘汰属独立功能（D-03），本轮只补了 JOIN 时的待恢复重试；已记入 `KNOWN_LIMITS.md` |
| N-06 | 离线旧快照污染下一局，可导致重复发放 | **成立**：`capture()` first-wins，`itemsIsolated=true` 时不再清背包 | 已修：`join` 前若存在**部分恢复**记录则先续做，未成功则拒绝加入；半恢复状态下 `RimsArenaEntry` 也拒绝再次隔离 |
| N-07 | `SETTLE` 编号 > `RUNNING`，结算期胜者 `leave`/死亡会走淘汰链 | **成立**：`flow.state().code() >= MatchState.RUNNING.code()`（`SETTLE=6`、`DEATHMATCH=7` 都在内） | 已修：只有 `RUNNING`/`DEATHMATCH` 视为「赛中」，`FINAL`/`SETTLE` 的 `leave` 是普通离场并走恢复 |
| C-09 | 同一玩家恢复可能并发 | **成立**：恢复入口无互斥 | 已修：`RimsArenaRestore` 按 id 的 `IN_FLIGHT` 守卫 + `try/finally`，重复调用返回 `BUSY` |
| C-10 | 目标世界不可用时如何处理 | **成立**：`restorePosition` 返回 false → `PARTIAL` 且记录已删 | 已修：位置步骤失败即停止链路、不碰物品，记录保留在原阶段 |
| A-01/A-02 | 并入 N-01/N-05/N-06 与幂等设计 | 与 C-01 同源 | 已按 C-01 处理 |
| A-03 | 静态 `SNAPSHOTS`/`tickHost` 的 Server 所有权 | 未核对到故障，仍是设计问题 | 未修（PR-4 范围） |
| A-04 | PLACE 失败后普通重试是否安全 | 未验证 | 未修（需要故障注入） |
| A-05 | 开局就绪检查与回滚 | 未验证；`go` 只跳过离线玩家并告警 | 未修（PR-5 范围） |
| D-01 | 场内物品是否允许带出 | **成立**：恢复时不清空当前背包，`RimsArenaInventoryTest` 把「战利品保留在原槽」写成了期望 | **维护者已确认 = 完全隔离**：离场时先清空对局背包（同一 41 槽）再交还原背包 |

补充核对（审查案未列或表述偏差）：

- 审查案称「509 tests / 64 suites」。本轮实测同一基线为 **64 suites / 517 tests**（含本轮新增 9 条），
  与 509 的差异来自新增用例，不是基线不一致。
- `restoreItems` 在基线里恒返回 `true`，即使有堆叠被 `drop`；抛异常会直接穿透到命令层。本轮改为
  `try/catch` 且「放不下 → 落在原点并告警」，不再让异常冒泡。
- 审查案把「停服在线恢复」写作 `SERVER_STOPPING` 缓解措施；基线其实**完全没有**这一步，本轮才补上。

## 2. 本轮修复（Inventory Safety 主干 + 两处生命周期）

1. **恢复顺序**（N-02）：`POSITION → PURGE → ITEMS → GAME_MODE`。位置失败则链路停止，物品一步都不动，
   溢出堆叠落在原点（原世界），不再落进会被 `resetArena` 扫掉的 arena。
1b. **完全隔离**（D-01）：`PURGE` 用与快照相同的 41 槽范围清空对局背包（`RimsArenaInventory.clear`），
   然后才交还原背包，所以场内战利品不会随玩家离场；快照从未被收走的记录（传送被拒）不执行清空，
   避免把玩家自己的背包当成战利品删掉。清空同样记入恢复进度，重试不会二次清空玩家后来在原点捡的东西。
2. **可续做的恢复进度**（C-01/C-10）：`RimsArenaSnapshotStore.Snapshot` 增加
   `positionRestored`/`itemsPurged`/`gameModeRestored`，物品步骤沿用 `itemsIsolated` 的取反；新增
   `Phase{CAPTURED, ISOLATED, RESTORING, RESTORED}`。每步成功即写入标记，**全部成功才 `remove`**，
   失败保留记录 → 重试跳过已完成步骤，不重复发放。
3. **死亡/移除守卫**（N-03）：`Effects.restorable` 判定不可写入时返回 `DEFERRED` 并保留快照；
   `AFTER_RESPAWN` 与登录 `JOIN` 在非战斗阶段重试（`RimsCore.retryPendingRestore`）。
4. **进场门禁**（N-06）：存在 `RESTORING` 记录时 `RimsArenaEntry` 在捕获前就拒绝进场，避免
   「记录只覆盖部分背包却再次清空」造成重复发放；`/pubbgame join` 会先尝试续做并给出失败原因。
5. **并发互斥**（C-09）：同一 id 同一时间只允许一条恢复链路，重复触发返回 `BUSY`。
6. **停服缓解**（N-01）：`SERVER_STOPPING` 交还仍持有的快照，全部失败也会记日志且不阻断停服。
7. **结算离场**（N-07）：`leave` 只在 `RUNNING`/`DEATHMATCH` 视为弃赛，`SETTLE` 后胜者与已淘汰者
   都能安全离场并触发恢复。
8. **报名阶段**（N-04）：仅 `IDLE`/`AIRDROP` 接受新报名；已淘汰者不能重新报名。
9. **快照落盘**（N-01/C-02，A-06）：`RimsArenaSnapshotArchive` 把每条记录写进
   `<world>/rims/arena-snapshots.nbt`（版本 1、UUID 为键、临时文件 + 替换），捕获／每一步进度／
   删除都立即写盘；服务器启动读回，崩溃或强杀后重连即可恢复。不可读或版本不符时改名为 `.corrupt`，
   一条形状不对的记录只跳过自己。
10. **断线即淘汰**（N-05/D-03）：`ServerPlayConnectionEvents.DISCONNECT` → 正在进行的对局里存活参赛者
   断线按淘汰处理（名单变更 + 广播；人已走，走 `ELIMINATED_OFFLINE` 分支）。
11. **开局就绪门禁**（A-05）：`/pubbgame go` 先对每个存活参赛者做 PREPARE（送入 arena），
   `RimsMatchReadiness` 决定 COMMIT/ABORT；任一人失败则把已送入的人恢复原状态、流程保持原阶段并报出名单。
12. **Server 生命周期隔离**（A-03）：`SERVER_STARTED` 重置名单／流程／在飞守卫，并按世界重新打开快照档案，
   静态 map 不再把上一个实例的记录带进新实例。
13. **PLACE 失败语义**（A-04）：PLACE 阶段失败记为 `rebuild_required`（可能已写了一半），普通 `build`
   拒绝重试，只接受 `rebuild`；RESOLVE/LOAD/SIZE 失败仍是 `degraded`，普通 build 只重试这些槽位。

## 3. 未修复（明确保留）

- 对局名单与流程不落盘：重启后回到 `IDLE`、名单为空；只有进场快照会落盘并在重连时交还，重启前正在进行的对局不会续局。
- 「重连接续赛」没有实现（D-03 的默认为断线即淘汰）。
- arena 维度缺失时的恢复失败、`BUSY` 并发互斥仍只有单元测试覆盖。
- 末影箱、经验、合成格与光标物品仍不在隔离/清空范围（D-01 明确要求范围与快照一致，不扩大）。
- 死亡界面、重生时序、停服交还均为**代码与单测**结论，尚缺实机记录。

## 4. 门禁与验证（本轮实测）

```bash
export JAVA_HOME=<JDK 25 toolchain>
./gradlew build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain --offline
```

- 单测：**64 suites / 519 tests / 0 failures**（`modules/*/build/test-results`）。
- `verifyModuleBoundaries`：PASS（依赖方向未变）。
- `verifyPackaging`：PASS（JAR 内容清单需登记新类 `RimsArenaSnapshotStore$Phase`，已加入
  `tools/ci/verify_packaging.py`）。
- 实机：见 4.1（2026-01-01 已跑通 D-01 主用例、停服交还、死亡界面推迟与重生重试、N-04、N-07）。
- 仍未实机：强杀进程后的数据丢失（`KNOWN_LIMITS.md` 已记录的限制）、`BUSY` 互斥、`pendingRestore` 拒绝、
  arena 维度缺失时的恢复失败。

### 4.1 实机（2026-01-01，Dedicated Server 26.4.1 + fabric-api 0.170.1，127.0.0.1:25579）

jar `084089ae…`（D-01 实现），两名 OP 玩家 `Sh1noMio` / `RyuTak1`，命令经 RCON 下发，结果以
`data get entity` 与服务器日志取证。

| 场景 | 操作 | 结果 |
|---|---|---|
| D-01 主用例 | 进场前给区分度装备（钻石剑 / 金苹果×16 / 橡木×64 + 钻石四件套 + 盾）→ `join` → 用 35 组泥土 + 1 组钻石块 + 下界合金四件套 + 不死图腾灌满 41 槽 → `start` → `go` → `stop` | 两人各 `discarded 41 slot(s) of match loot`；`restored=2/2 skipped=none`；`Inventory` 与 `equipment` 逐槽等于进场前（3 + 5 项）；零战利品残留；`arena reset entitiesRemoved=0`，无 `no longer fit` 告警 |
| 41 槽覆盖 equipment | 进场前上护甲/副手，`join` 后 dump | `Inventory=[]` 且 `equipment` 组件消失 → 26.4.1 的护甲与副手确实在 41 槽模型内 |
| N-04 阶段门禁 | `RUNNING` 中让非参赛者 `join` | `对局已经开始（RUNNING(4)），只有 IDLE / AIRDROP 阶段可以报名` |
| N-04 淘汰者重报名 | 淘汰 `RyuTak1` 后再次 `join` | `你已被本局淘汰，不能重新报名：RyuTak1；存活 1 人` |
| N-07 结算离场 | `SETTLE(6)` 后胜者 `leave` | `已退出对局` + 完整恢复（不再走淘汰链，物品逐槽回原样） |
| N-01 停服交还 | 两人 `join` 处于隔离态后 `stop` | `shutdown restore handed back every pre-arena snapshot held at stop: restored=2/2`，随后 `Saving players` |
| N-03 死亡界面推迟 | `join` → 击杀 → 死亡界面停留期立即 `stop` | `cannot restore participant … yet: the player is dead…phase=ISOLATED`（记录保留）；重生后 `restored by the retry after respawn or reconnect`，回到原坐标与原背包 |
| 落盘核对 | 停服后解压 `world/players/data/<uuid>.dat` | 含钻石四件套 + 盾 + 三件物品，**不含** dirt / diamond_block / netherite / totem |

实机还纠正了一处误报：重生重试已把状态还回去之后，`stop` 仍会告警「still in the store」。已改为只对
`RimsArenaService#hasSnapshot` 为真的 id 告警，其余记为「已被重试还回」，两条分支各跑一次复验：

- 记录仍真的被持有：`the pre-arena state of 1 participant(s) is still held: Sh1noMio (a retry runs on respawn and on reconnect, or the next /pubbgame stop)`；
- 记录已被重生重试还回：`every participant the store still knew about is back; the skipped ones had already been restored by an earlier retry (Sh1noMio)`。另：跨维度传送后原版会打印
`moved too quickly!` 告警，位置本身已被服务器接受，属原版反作弊提示，不影响恢复结果。

## 5. 实机验收建议顺序

1. 背包装满战利品后 `/pubbgame stop`：原物品一件不少（回到原槽），**战利品不随玩家带出**
   （日志出现 `discarded N slot(s) of match loot`）。
1b. 传送被拒（arena 维度缺失）的玩家 `stop`：不执行清空，其背包原样保留。
2. 传送失败（去掉 `data/rims/dimension/arena.json`）后 `stop`：位置失败 → 快照保留、物品未动；
   恢复该数据后再次 `stop` → 全部归位，无重复。
3. 停在死亡界面时 `stop`：日志出现 `DEFERRED`；重生后自动恢复。
4. 正常 `stop` 再启动：日志出现 shutdown restore 统计，背包/位置/模式正确。
5. 已淘汰者 `join`：被拒绝并给出阶段提示。
6. 结算阶段胜者 `leave`：不再被淘汰，物品被恢复。

### 4.2 实机（2026-01-01 第二轮：落盘、断线、存档）

| 场景 | 操作 | 结果 |
|---|---|---|
| 断线即淘汰（D-03） | 对局 `RUNNING` 中用 `/kick` 断开 `RyuTak1` | `[PUBB] RyuTak1 被淘汰` 广播、`alive 2 → 1`、下一 tick `match decided: VICTORY winner=Sh1noMio` |
| 离线玩家记录落盘 | 该玩家离线后 `/pubbgame stop` | 记录留在档案里（422 B，含 `player`、`uuid`、41 槽与钻石四件套 + 盾 + 剑/苹果/木头），停服日志只报 1 人已恢复 |
| 正常重启读回 | `stop` 后重启 | `pre-arena snapshot archive … loaded=1 skipped=0 quarantined=false` |
| **强杀后读回**（N-01 根治） | `kill -9` 服务器（无保存、无 `SERVER_STOPPING`）→ 重启 | 进程 `DEAD`/exit 137，档案文件未变；重启仍 `loaded=1`，记录完整 |
| 就绪门禁 COMMIT 分支 | 两名参赛者都在线 | `ready check passed (verdict=COMMIT prepared=2 failed=0 (none))` |

顺带修掉一处日志占位符错位（`disconnected during {} and was eliminated` 传了 4 个参数却只有 3 个 `{}`，SLF4J 打 WARN 且把状态印进了名字位）。

仍需实机：ABORT 分支的**回滚**（需要一名「在名单但离线」的参赛者，即两人上线后踢掉一人再 `go`）、以及崩溃后玩家重连时的交还（档案已 `loaded=1`，等玩家上线）。

实机第二轮又抓到一个真 bug：`ServerPlayConnectionEvents.JOIN` 在玩家被加入 `PlayerList` **之前**触发，
按名字查玩家的恢复因此回答 `OFFLINE`，记录被保留却没有任何后续重试：

```
[00:42:38] [Server thread/WARN] [RIMS] cannot restore participant RyuTak1: the player is offline;
                              the pre-arena snapshot is kept
[00:42:38] [Server thread/INFO] System chat: RyuTak1 joined the game      <- 同一秒，晚于恢复
```

第一次修（`MinecraftServer#execute` 延迟一 tick）**无效**：它在服务端线程上是就地执行的，而 JOIN 就在
服务端线程上，日志显示恢复仍早于 `joined the game`。最终改为把登录的玩家放进并发的 `LOGIN_RETRIES`
队列，在 `ServerTickEvents.END_SERVER_TICK` 排空——那一刻玩家已经注册，传送与发还都能生效；
持有记录的判断也改为按 UUID 兜底。

### 4.3 崩溃闭环（2026-01-02 00:46，修好 JOIN 之后）

| 步骤 | 证据 |
|---|---|
| 玩家 `join`（隔离，背包清空），记录落盘 | 档案 481 B，含 `Sh1noMio` 与 41 槽 |
| `kill -9` 服务器（exit 137，无保存） | 档案字节未变 |
| 重启 | `pre-arena snapshot archive … loaded=1 skipped=0 quarantined=false` |
| 玩家重连 | `pre-arena restore done for participant Sh1noMio: origin minecraft:overworld at -323.56, 69.0, 81.25`；`discarded 41 slot(s) of match loot`；`pre-arena state of Sh1noMio restored by the retry after respawn or reconnect` |
| 结果 | 玩家回到 `minecraft:overworld` 原点，背包为其原始物品；档案缩回 51 B（记录已消费） |

## 6. R-002 快照严格解码（2027-01-02）

**问题**：`RimsArenaSnapshotArchive` 里 `ItemStack.CODEC` 解析失败时回退成 `ItemStack.EMPTY`——一条损坏或不兼容的记录会被伪装成「有效但空背包」，恢复后玩家的物品就静默消失了。

**修复**：

- `PayloadCodec.decode` 改为返回 `Decoded<P>`：要么是完整镜像，要么是拒绝原因（`slot N does not decode: ...`），没有第三种状态。
- 合法空槽仍是空槽（零字段 compound → `ItemStack.EMPTY`）；**非空但读不出来**的槽位让整条记录被拒绝。
- 拒绝的记录写入 `arena-snapshots.rejected-<millis>.nbt`（含原始条目与 `reasons`），文件名带时间戳，重复启动不会覆盖上一次的隔离副本。
- 一条被拒绝的记录不影响其它记录；整档不可读或版本不符时改名为 `.corrupt-<millis>.nbt`。
- 加载器从不碰在线玩家的背包：记录被拒绝时玩家保留当前物品，不存在「越恢复越少」。

**测试**：`RimsArenaSnapshotArchiveTest` 覆盖合法空槽、非空槽解码失败、错误槽位数量、隔离文件内容与理由、一条坏记录不影响其它记录、重复加载不覆盖隔离副本、整档隔离命名唯一。

### 6.1 实机（2027-01-02，26.4.1 专用服）

| 场景 | 操作 | 结果 |
|---|---|---|
| 非空槽位解码失败 | 两名玩家 `join` 后 `kill -9`，把一条记录里的 `minecraft:golden_apple` 换成等长的非法 id `minecraft:golden_apxxy`，重启 | `loaded=1 skipped=0 rejected=1 quarantined=false`；日志 `1 record(s) could not be decoded and were kept in arena-snapshots.rejected-1798873411174.nbt … ([RyuTak1: slot 1 does not decode: {count:15,id:"minecraft:golden_apxxy"}])` |
| 隔离副本内容 | 解压 `.rejected-*.nbt` | 含 `RyuTak1`、坏 id 与 `reasons` 字段 |
| 健康记录不受影响 | 同档另一条记录 | `pre-arena restore done … Sh1noMio` + `restored by the retry after respawn or reconnect`，档案回到 51 B（记录已消费） |
| 整档不可读 | 用改长度的字符串破坏 NBT（长度前缀不匹配） | `quarantined=true (unreadable: ReportedNbtException)`，改名为 `arena-snapshots.corrupt-1798873328976.nbt`，旧副本不被覆盖 |
