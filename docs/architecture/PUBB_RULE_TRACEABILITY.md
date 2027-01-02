# PUBB 规则可追溯表（D0 基线）

> 目的：让每一条「已迁移」的规则都能指向旧版来源、当前实现、测试与实机证据；
> 任何指不到来源的行一律 `NEEDS SPEC`，不得凭经验补造。
> 基线：`feat/pubb-migration` @ `5a3434f0`；旧版来源：`main` @ `4985a3e1`。

## 0. 状态与证据口径

| 状态 | 含义 |
|---|---|
| `DONE` | 规则有旧版来源、实现接入、自动化测试、实机证据 |
| `PARTIAL` | 已实现但缺一项（多为实机或规则对齐） |
| `MISSING` | 未实现 |
| `NEEDS SPEC` | 旧版存在但规则未抽取成可实现的表 |
| `BLOCKED` | 依赖缺失资料，不能开始 |

证据字段只写 `unit`（JUnit）、`live`（专用服日志日期）、`none`。

## 1. 对局生命周期

| Legacy ID | 旧版行为 | 当前实现 | 入口 | Tests | 证据 | 状态 |
|---|---|---|---|---|---|---|
| `pubb:game/flow` | 状态码 0..7 推进 + watchdog | `MatchFlow`、`MatchAlert`、`RimsTickHost.advanceMatchFlow` | tick 链 `pubb:game/flow` | `MatchFlow` 侧由 office 测试覆盖 | live 2027-01-01（IDLE→AIRDROP→RUNNING→SETTLE） | `PARTIAL`（转换表未逐条抽取，见 §7） |
| `pubb:game/check` | `alive==1` 胜、`timer>=200 && alive==0` 平 | `MatchRoster.evaluate`、`RimsMatchOffice.tick` | 同上链 | `RimsMatchOfficeTest` | live 2027-01-01 `VICTORY winner=` | `DONE` |
| `pubb:game/eliminate` | 淘汰：名单、旁观、广播 | `RimsEliminationChain` + `RimsEliminationService`（death/disconnect/命令） | 死亡事件、`DISCONNECT`、命令 | `RimsEliminationChainTest` | live 2027-01-01/02（破门、断线、SETTLE 离场） | `DONE` |
| `/pubbgame join` 的前置 | 旧版无对应命令（报名由计分板驱动） | `RimsMatchCommands.join` + N-04 门禁（仅 IDLE/AIRDROP、不复活淘汰者、先续做待恢复） | 命令 | `RimsMatchFormatTest` 等 | live 2027-01-01 | `PARTIAL`（旧版报名链未抽取） |
| 开局准备 | 旧版无独立 READY 阶段 | `RimsMatchReadiness`（PREPARE→COMMIT/ABORT）+ `RimsMatchCommands.go` 回滚 | 命令 | `RimsMatchReadinessTest` | live 2027-01-01（ABORT + rollback、COMMIT） | `PARTIAL`（方案 S4 的完整 PREPARE 清单未实现） |
| `/pubbgame stop` | 旧版 `state 0` + 清场 | `RimsMatchCommands.stop` + `RimsArenaService.restoreParticipants` + `resetArena` | 命令 | `RimsArenaRestoreTest` | live 2027-01-01（2/2 恢复 + 平台重置） | `DONE` |

## 2. Arena：快照、隔离、恢复

| Legacy ID | 旧版行为 | 当前实现 | 入口 | Tests | 证据 | 状态 |
|---|---|---|---|---|---|---|
| 进场快照 | 旧版靠计分板记物品（不完整） | `RimsArenaSnapshotStore`（41 槽 + 4 个进度标记 + UUID + 落盘） | `RimsArenaService.sendToArena` | `RimsArenaSnapshotStoreTest`、`RimsArenaSnapshotArchiveTest` | live 2027-01-01 崩溃闭环；2027-01-02 坏记录 | `DONE` |
| 离场恢复 | 旧版无 | `RimsArenaRestore`（POSITION→PURGE→ITEMS→GAME_MODE，可续做、BUSY、DEFERRED） | `stop` / `leave` / 重生 / 重连 | `RimsArenaRestoreTest`、`RimsArenaEntryTest` | live 2027-01-01/02 | `DONE` |
| 完全隔离（D-01） | 旧版赛场物品随人带出 | `RimsArenaRestore` 的 PURGE 步 + `RimsArenaInventory.clear` | 同上 | `RimsArenaInventoryTest`、`RimsArenaRestoreTest` | live 2027-01-01（两人 41 槽全清、战利品不带走） | `DONE` |
| 坏快照（R-002） | 旧版无快照 | `RimsArenaSnapshotArchive$Decoded` + `.rejected-<millis>.nbt` | 服务器启动 | `RimsArenaSnapshotArchiveTest` | live 2027-01-02（`rejected=1` + 原因 + 同档另一条正常） | `DONE` |

## 3. 干扰武器（6 件）

| Legacy ID | 旧版行为 | 当前实现 | 入口 | Tests | 证据 | 状态 |
|---|---|---|---|---|---|---|
| `rims:interfere_pollution` | 给 1 片 `max_stack_size=1` 玻璃板，满包掉落 | `PubbInterferenceRules.onHit` + adapter `POLLUTION_SWORD` | 近战命中 | `PubbInterferenceRulesTest` | live 2027-01-01 | `DONE` |
| `rims:interfere_erosion` | 环形游标销毁首个非空槽 1 个 | 同上 `EROSION_SWORD` | 近战命中 | 同上 | live 2027-01-01 | `DONE` |
| `rims:interfere_shuffler` | 12 次随机两槽交换 | 同上 `TIDY_MASTER` | 近战命中 | 同上 | live 2027-01-01 | `DONE` |
| `rims:interfere_qilin` | 箭矢命中，环形游标销毁首个可缴械整叠 | `PubbInterferenceRules.onArrowHit` + `hitTool` + `PubbProjectileWeapons` | 弹射物命中 | `PubbProjectileWeaponsTest`、`PubbInterferenceRulesTest` | live 2027-01-01（5 次）、2027-01-02（换手后 2 次） | `DONE` |
| `rims:interfere_corruption` | 随机 1 件转灵魂沙/土，每次命中最多 1 件 | 同上 `CORRUPTION_SWORD` | 近战命中 | 同上 | live 2027-01-01 | `DONE` |
| `rims:interfere_disarm` | 销毁目标主手+副手，消耗自身 | 同上 `DISARM_ROD` | 近战命中 | 同上 | live 2027-01-01 | `DONE` |
| 弹射物归属（R-001） | 旧版无此概念 | `PubbProjectileWeapons` + `ServerEntityEvents.ENTITY_LOAD/UNLOAD` + `hitTool` | 弹射物生成/命中 | `PubbProjectileWeaponsTest` | live 2027-01-02 | `DONE` |

## 4. 战利品

| Legacy ID | 旧版行为 | 当前实现 | 入口 | Tests | 证据 | 状态 |
|---|---|---|---|---|---|---|
| `loot_source/pubb/offers`（40 池） | 档位×类别 + 权重缩放 | `tools/loot/convert_legacy_offers.py` → v2 池；`LootPackLoader`/`LootCatalog` | `/rimsloot draw`、服务器加载 | `LootDrawDemoTest` 等 | live 2027-01-02 `pools=40` | `PARTIAL`（未接 PUBB 容器/补给） |
| 转换可复现 | — | `tools/loot/verify_conversion.py`（断言 40/1465/3203/3186/17/0） | 命令行 | 脚本自检 | 本机 PASS | `DONE` |
| `enchant_randomly #rims:fishing_rod` | 旧表引用 | `data/rims/tags/enchantment/fishing_rod.json` | 数据包 | `EnchantmentTagResourceTest` | — | `DONE` |
| `set_attributes`（16） | 神器属性修饰 | 无 | — | — | — | `NEEDS SPEC`（v2 无属性叠加模型） |
| `toggle_tooltips`（1） | 提示开关 | 无 | — | — | — | `NEEDS SPEC` |

## 5. 地图与竞技场

| Legacy ID | 旧版行为 | 当前实现 | 入口 | Tests | 证据 | 状态 |
|---|---|---|---|---|---|---|
| `pubb:mapgen/*`（45 函数） | 25 步地形/结构流程 | `RimsMapgenService` v0：4 个结构 + 重试/`rebuild_required` | `/pubbgame build/rebuild` | `MapgenPassTest`、`RimsMapgenLayoutTest` | live 2027-01-01（degraded 重试） | `PARTIAL`（≠完整地图生成） |
| `rims:arena` 维度 | 冻结 preset | `data/rims/dimension/arena.json` 等 | 启动 | `ArenaDimensionResourceTest` | live（`arena=loaded`） | `DONE` |
| 平台层 | 旧版 spawn 平台 | `RimsArenaPlatform` + `ensurePlatform`/`resetArena` | 启动 / `stop` | `ResetReportTest`、`RimsArenaPlatformTest` | live 2027-01-01（225 格） | `DONE` |

## 6. 未迁移（MISSING，逐项见实施审计 §4/§5）

| Legacy 目录 | 规模 | 状态 |
|---|---:|---|
| `pubb:function/zone` | 80 | `MISSING` / 规则待抽取 |
| `pubb:function/bomb` | 27 | `MISSING` / 规则待抽取 |
| `pubb:function/item/rocket` + `give/ext_rocket_*` | 7 种 | `MISSING` / 规则待抽取 |
| `pubb:function/trap` | 20（4 种） | `MISSING` / 规则待抽取 |
| `pubb:function/projectile` | 37 | `MISSING`（R-001 只做了归属底座） |
| `pubb:function/loot` | 71 | `MISSING`（容器填充流程） |
| `pubb:function/killfeed` + advancement | 64 + 54 | `MISSING` |
| `pubb:function/cfg` | 99 | `MISSING`（配置入口） |
| `pubb:function/infinite` | 21 | `MISSING`（特殊物品防重复触发） |

## 7. 需要补的抽取工作（按优先级）

1. **`pubb:game/flow` 状态转换表**：从 `flow.mcfunction` 抽出 `from/event/to/timer reset/side effects/cleanup`，这是 S4 的前置。
2. **毒圈规则表**：从 80 个 `zone/*` 抽出阶段比例、边界算法（含偶数 `-1`）、伤害公式，和方案确认的 85/65/45/25/5、5×5 对齐；冲突时先出差异报告。
3. **地图生成步骤表**：45 个 `mapgen/*` 的 25 步、尺寸/原点/边界、seed 语义。
4. **火箭筒 7 表 + 陷阱 4 表**：按方案 §11.2/§11.3 的字段逐项填。
5. **killfeed/stats 字段表**：从 64 个 killfeed 函数与 advancement 提取数据来源。

## 8. 复核方式

```bash
# 旧版来源（main）
git ls-tree -r --name-only main | grep '^data/pubb/function'
# 当前实现
find modules/games/pubb/src -name '*.java'
# 测试与门禁
./gradlew clean build verifyModuleBoundaries verifyPackaging --offline
# 战利品可复现
python tools/loot/verify_conversion.py
```

任何一行的 `Status` 只有在四个字段（旧版来源、实现、测试、实机）都指向具体路径/日志时才可写 `DONE`。
