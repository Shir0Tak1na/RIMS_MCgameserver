# PUBB Runtime Spine（D2 / S2-A · S2-B · S2-C）

> 批次：**D2 — PUBB Runtime Spine**　HEAD：`feat/pubb-migration` @ `5a3434f0` + 本批提交
> 目标：让 `games:pubb` 从「模块标记 + 物品规则」变成 PUBB 运行时的所有者，且不搬迁 `rims-core`、不改玩法规则。

## S2-A 依赖图与生命周期（只读结论）

### 模块依赖方向（`verifyModuleBoundaries` 已通过）

| 边 | 允许？ | 依据 |
|---|---|---|
| `rims-core` → `games:pubb` | **允许** | `build.gradle` 的允许目标里包含 `:modules:games:pubb`；`RimsCore` 只 import 了 `PubbInterferenceRules`、`PubbInterferenceRules$Tool`、`PubbInterferenceAdapter`（现加 `PubbRuntime`） |
| `games:pubb` → `rims-api` | **允许** | `modules/games/pubb/build.gradle` 的 `implementation project(':modules:rims-api')` |
| `games:pubb` → `rims-core` | **禁止且当前不存在** | pubb 模块的 build.gradle 没有 core 依赖，`PubbRuntime` 也不 import 任何 core 类型 |
| 其他 `games:*` → `rims-core` | 禁止 | 同上 |

### 对象：谁创建、谁持有、谁销毁

| 对象 | 创建 | 持有 | 销毁 / 复位 | 事件注册点 |
|---|---|---|---|---|
| `RimsCore` | Fabric（`onInitialize`，每 JVM 一次） | — | 进程结束 | 所有全局监听（死亡、重生、JOIN、断线、tick） |
| `RimsItemHost` / `LootCatalogHost` | `RimsCore.onInitialize` | `RimsCore` | 进程结束 | `SERVER_STARTED` 里 reload |
| `RimsTickHost` | `RimsCore.onInitialize` | `RimsCore` | 进程结束 | `END_SERVER_TICK` → `advance()` |
| `RimsMatchOffice` / `MatchFlow` / `MatchRoster` | `RimsTickHost` 构造 | `RimsTickHost` | `SERVER_STARTED` 调 `reset()`（A-03） | — |
| `RimsHudHost` | `SERVER_STARTED` | `RimsTickHost`（`mountHud`） | `SERVER_STOPPING` → `unmountHud` + `shutdown` | `pubb:hud/tick` 链体 |
| `RimsMapgenService` | 静态 | — | `SERVER_STARTED` → `forgetLastBuild()` | — |
| `RimsArenaService`（含 `SNAPSHOTS`） | 静态 | — | `SERVER_STARTED` 重开档案；`SERVER_STOPPING` 交还 + `closeArchive()` | JOIN/重连、死亡重生 |
| `RimsArenaRestore.IN_FLIGHT` | 静态 | — | `SERVER_STARTED` → `forgetInFlight()`；`finally` 移除 | — |
| `PubbInterferenceAdapter` 的监听 | `RimsCore.onInitialize`，**一次性**（`installed` 守卫） | 静态 | 无法注销（Fabric 不提供），因此用守卫拒绝重复安装 | `AFTER_DAMAGE`、`ENTITY_LOAD`、`ENTITY_UNLOAD` |
| **`PubbRuntime`**（本批新增） | `SERVER_STARTED`（`PubbRuntime.start()`） | `RimsCore` 的静态字段 | `SERVER_STOPPING` → `close()`（幂等）+ 置空 | 无（由适配器通过 `Supplier` 读取） |

### 静态可变状态清单（A-03 之后的现状）

| 静态状态 | 复位点 |
|---|---|
| `RimsArenaService.SNAPSHOTS` / `archive` | `SERVER_STARTED` 重开档案（`load()` 先 `clear()`）；`SERVER_STOPPING` 关闭 |
| `RimsArenaRestore.IN_FLIGHT` | `SERVER_STARTED` + `finally` |
| `RimsMapgenService.lastBuild` / `RimsArenaService.lastReset` | `SERVER_STARTED` |
| `RimsMatchOffice` 的 roster/flow/lastOutcome | `SERVER_STARTED` → `reset()` |
| `PubbInterferenceAdapter.installed` | 只在 JVM 首次安装时置位（Fabric 无法注销，这是正确语义） |
| `RimsCore.LOGIN_RETRIES` | 每 tick 排空 |
| `RimsCore.pubbRuntime` | `SERVER_STARTED` 新建 / `SERVER_STOPPING` 置空 |

## S2-B 最小运行时所有者

新增 `io.github.shir0tak1na.rims.games.pubb.runtime.PubbRuntime`：

- 每个服务器 run 恰好一个实例；`PubbRuntime.start()` 创建，`close()` 幂等销毁。
- 持有当前 `PubbProjectileWeapons`（R-001 的每发记录）——这是目前 PUBB 唯一的运行时状态；
  Session / 毒圈 / 陷阱 / 统计的字段在各自的切片里加进来，现在不建空对象。
- `close()` 先清空记录再置位，关闭后的 `projectiles()` 直接抛 `IllegalStateException`，
  而不是返回一个看似可用的空表。
- `PubbInterferenceAdapter` 不再持有静态 `SHOTS`：三个 Fabric 监听在回调里通过
  `Supplier<PubbRuntime>` 取**当前 run** 的 runtime，为 `null` 或已关闭时直接跳过回调。
- `install(...)` 现在返回 `boolean`，并用静态 `installed` 守卫拒绝第二次安装——Fabric 无法注销监听，
  重复安装会让每一次命中触发两遍效果。

### 兼容层与不改动项

- 命令（`/pubbgame*`）、`RimsMatchOffice`、`RimsHudHost`、`RimsMapgenService` 未改动；
- 没有把任何 `rims-core` 类搬进 `games:pubb`；
- 没有新增玩法规则或数值。

## S2-C 调用合同

| 类型 | 所有者 | 线程 | 创建 | 销毁 | 可变 | 失败行为 | 可空 | 跨 Session |
|---|---|---|---|---|---|---|---|---|
| `PubbRuntime` | 组合根 `RimsCore` | 服务器线程 | `SERVER_STARTED` | `SERVER_STOPPING`（幂等） | 是 | 关闭后 `projectiles()` 抛 ISE | 否 | **禁止** |
| `PubbProjectileWeapons` | `PubbRuntime` | 服务器线程（事件回调） | 随 runtime | 随 runtime | 是（按 UUID 增删） | 过期记录在查询时回收 | 否 | **禁止** |
| `PubbInterferenceAdapter` 监听 | 静态，每 JVM 一次 | 服务器线程 | `onInitialize` | 无（进程结束） | 否 | 重复安装被拒绝并 WARN | 否 | 通过 `Supplier` 读当前 run |
| `PubbInterferenceRules` / `PubbInterferenceTools` | 无状态 | 任意（纯函数） | — | — | 否 | 抛 `IllegalArgumentException`（非法工具） | 否 | 不适用 |

## 验证

- `PubbRuntimeTest`（4 条）：创建、关闭清空、幂等关闭、关闭后拒绝使用、两次 run 不共享记录。
- `PubbProjectileWeaponsTest` / `PubbInterferenceRulesTest` 保持全绿（R-001 行为不变）。
- `verifyModuleBoundaries`、`verifyPackaging` 通过（新类已登记）；命令与 HUD 无改动，因此无回归面。
- 实机：本批**未做**（D2 是接线批，行为不变；`NOT RUN`）。
