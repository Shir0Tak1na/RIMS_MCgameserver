# PUBB 实施审计（D0 / 只读基线）

> 日期：2027-01-02　执行批次：**D0 — Baseline & Spec Audit**（只读，不改玩法代码）
> 目标分支：`feat/pubb-migration`　方案审查基线：`c5cc35b8`　**本次实测 HEAD：`5a3434f0`**
> 证据口径：代码事实 = 本机读取当前 HEAD；测试 = 本机实跑；实机 = 2027-01-01/02 专用服日志。

## 1. 基线（实测）

| 项 | 实测值 |
|---|---|
| 分支 / HEAD | `feat/pubb-migration` @ `5a3434f0` |
| 工作树 | 干净（`git status --short --branch` 只有分支行） |
| 远端 | `origin/feat/pubb-migration` = `5a3434f0`（已同步） |
| 相对 `fabric/rewrite`（`7e0e663f`） | **ahead 41 / behind 0** |
| `main`（旧 Datapack） | `4985a3e1` |
| Minecraft / Loader / Fabric API / Loom | 26.4.1 / 0.20.1 / 0.170.1+26.4.1 / 1.20.2 |
| Java / Gradle / JUnit | 25（Temurin 25.0.5.1）/ 9.9.4 / 5.11.4 |
| 构建门禁 | `clean build verifyModuleBoundaries verifyPackaging --offline` → **PASS** |
| 测试 | **67 suites / 551 tests / 0 failures / 0 errors / 0 skipped** |
| 产物 | `rims-0.1.0-m0.jar`，SHA-256 `925a93fd4513ccad3910fef7a9097bf0bf2c7c3dae816cb56d98c40a6ef33b68` |
| 远端 CI | `feat/pubb-migration` 分支 **0 次 workflow 运行** → 本轮不得写 CI PASS |

### 1.1 与方案基线的差异（必须先说明）

方案把 `c5cc35b8` 作为审查基线，并要求「D0 → 审查 → D1（R-001/R-002）」。
**实测当前 HEAD 已是 `5a3434f0`，比方案基线多 5 个提交，且这 5 个提交正是 D1**：

| 提交 | 内容 | 实机证据 |
|---|---|---|
| `483ae5fb` | R-001 弹射物武器归属 | 2027-01-02 两发 `tool=QILIN_BOW … effect=qilin_disarm`（换手后仍缴械） |
| `ce42291c` | R-002 快照严格解码 + 隔离保留 | 2027-01-02 `rejected=1` + `.rejected-*.nbt`，同档另一条正常恢复 |
| `74a2ed59` | Loot 转换可复现 + `#rims:fishing_rod` | 专用服 `pools=40` |
| `807b2973` / `5a3434f0` | 上述证据与文档 | — |

**结论：D1 已经完成并实机验证，不需要重做。** 下一切片应按方案从 **D2（PUBB Runtime Spine）** 开始，
但 D2 的第一步（S2-A 依赖图）仍应是只读的。

## 2. 现状：各子系统实测状态

| 子系统 | 代码事实（当前 HEAD） | 测试 | 实机 | 状态 |
|---|---|---|---|---|
| `games:pubb` 模块 | 6 个主类：`PubbGameModule`（仅 id 标记）、`PubbInterferenceRules/Tools/Inventory/PlayerInventory/ProjectileWeapons`、`runtime/PubbInterferenceAdapter` | 5 个测试类 | — | **PARTIAL**（还只是物品与适配器，不是运行时入口） |
| Tick 调度 | `RimsTickHost` 16 条链；**只有 `pubb:game/flow`（状态机 + 名单判定）与 `pubb:hud/tick`（BossBar）有实体逻辑**，其余 14 条只计数 | `RimsTickHostTest` | 心跳 16/16 执行、0 失败 | **PARTIAL** |
| 对局状态机 | `MatchFlow`（0..7 状态码 + watchdog）、`RimsMatchOffice`（join/leave/start/go/stop/eliminate/tick）、`RimsMatchReadiness`（PREPARE→COMMIT/ABORT） | `RimsMatchOfficeTest`、`RimsMatchReadinessTest`、`RimsFlowFormatTest` | 2027-01-01 readiness COMMIT/ABORT + rollback；SETTLE 离场；断线淘汰 | **PARTIAL**（命令驱动，自动生命周期未做） |
| 玩家淘汰 | `RimsEliminationChain`/`RimsEliminationService`（death / disconnect / 命令三条入口，统一链） | `RimsEliminationChainTest`、`RimsRespawnRecoveryTest` | 2027-01-01 破门淘汰、断线淘汰、SETTLE 离场 | **DONE（本切片意义内）** |
| Arena 快照 / 隔离 / 恢复 | `RimsArenaSnapshotStore`（41 槽、进度、UUID、落盘）、`RimsArenaSnapshotArchive`（严格解码 + 隔离）、`RimsArenaRestore`（4 步可续做）、`RimsArenaEntry` | 6 个测试类 | D-01 完全隔离、N-01 崩溃闭环、N-03 死亡界面推迟、R-002 坏记录隔离 | **DONE** |
| HUD | `RimsHudHost`（BossBar，10 tick 刷新）、`RimsHudFormat` | `RimsHudHostTest`、`RimsHudFormatTest` | 实机可见（截图未入库） | **PARTIAL**（无 killfeed / stats / rank） |
| Mapgen | `RimsMapgenService` + `MapgenPass` + `StructurePlacer`：4 个颜色结构、`degraded/rebuild_required` 语义 | `MapgenPassTest`、`RimsMapgenLayoutTest`、`ResetReportTest` | 2027-01-01 `build/rebuild` 跑过；`rebuild_required` 无实机故障注入 | **PARTIAL（v0）** |
| Loot | `LootCatalog`/`LootPackLoader`/`LootCatalogHost`/`LootModifierApplier` + v2 作者格式 + 转换器 | data/services 测试 + `LootDrawDemoTest` 等 | 2027-01-02 导入 40 池 → `catalogue published: pools=40` | **PARTIAL**（能加载能抽，未接 PUBB 容器/补给） |
| 干扰武器（6 件） | `PubbInterferenceRules/Tools` + `PubbInterferenceAdapter` + `PubbProjectileWeapons` | 5 个测试类 | 2027-01-01 六件各触发；2027-01-02 R-001 换手缴械 | **DONE（含 R-001）** |
| 七种火箭筒 | 无实现 | 无 | 无 | **MISSING**（旧版 7 个 `give/ext_rocket_*` + `item/rocket/launch/*`） |
| 四种陷阱 | 无实现 | 无 | 无 | **MISSING**（旧版 `trap/{deploy,apply,tick,cleanup}/*`） |
| 毒圈 | 无实现（`pubb:zone/tick` 只计数） | 无 | 无 | **MISSING** |
| 轰炸区 | 无实现（`pubb:bomb/tick` 只计数） | 无 | 无 | **MISSING** |
| killfeed / stats / rank | 无实现 | 无 | 无 | **MISSING** |
| 其他游戏模块 | 各自 `*GameModule` 标记 + tick 链计数 | 少量 | 无 | **PARTIAL**（仅骨架） |

## 3. 旧版资料（实测存在性）

| 资料 | 位置 | 状态 |
|---|---|---|
| `pubb_legacy_inventory.md`（216 行） | `D:\down.minecraft\versions\26.3-Fabric 0.20.1\_migration_reports\` | **存在，未入库** |
| `pubb_design_requirements.md`（238 行，含 7 火箭 / 4 陷阱 / 6 干扰武器清单） | 同上 | **存在，未入库** |
| `pubb_current_impl.md`（171 行） | 同上 | **存在，未入库** |
| `pubb_live_test_plan.md`、`pubb_loot_weights.csv` | 同上 | 存在，未入库 |
| 旧 Datapack 全量 | `main` 分支 | 1072 个 function，子目录见 §4 |

**注意**：三份报告在工作区、不在仓库里，任何「依据报告」的结论都无法在别的机器上复核。
这正是 `PUBB_RULE_TRACEABILITY.md` 要补的：把结论收敛进仓库，并标明每条结论的证据强度。

## 4. 旧版资源规模（`main`，按目录）

| 目录 | 文件数 | 现状 |
|---|---:|---|
| `function/interference` | 198 | 6 件干扰武器已迁移，规则已对齐（含 R-001） |
| `function/give` | 149 | 只迁移了所需的取物入口；7 火箭 `ext_rocket_*`、4 陷阱取物未迁移 |
| `function/cfg` | 99 | 未迁移（配置入口/按钮） |
| `function/zone` | 80 | 未迁移（`area/`、`damage/`、`deathmatch/`、`border_start`） |
| `function/loot` | 71 | 未迁移（容器填充流程） |
| `function/item` | 65 | 部分迁移（干扰武器所需）；`item/rocket/*` 未迁移 |
| `function/killfeed` | 64（+54 advancement） | 未迁移 |
| `function/mapgen` | 45 | **v0 只覆盖「4 个结构放置」**，不是这 45 个函数的完整地形流程 |
| `function/projectile` | 37 | 未迁移（R-001 只做了归属底座） |
| `function/bomb` | 27 | 未迁移 |
| `function/infinite` | 21 | 未迁移（特殊物品无限/连弩类漏洞防护） |
| `function/trap` | 20 | 未迁移（dread / mine / pitfall / reveal） |

## 5. 缺失资料 / 待补规格（BLOCKED 依据）

以下内容在旧版代码里存在，但**尚未被抽取成可实现的规则表**，因此对应切片只能是 `NEEDS SPEC`：

1. **七种火箭筒**逐项规则（载体、弹药、冷却、命中类型、半径、伤害、击退、药水效果、方块行为、清理）。旧版有 `item/rocket/launch/{cluster,cobweb,emt,impact,purifier,shockwave,warp}_{main,off}` 与 `give/ext_rocket_*`。
2. **四种陷阱**逐项规则（`trap/{deploy,apply,tick,cleanup}`：dread / mine / pitfall / reveal 的触发半径、延迟、存续、一次性/持续性、拆除规则）。
3. **毒圈**：80 个 `zone/*` 函数的阶段表、边界算法、伤害公式、`deathmatch` 分支、`area/apply_border*` 的边界语义；方案给出的 85/65/45/25/5 与 5×5 是已确认设计，但**尚未与旧函数逐条对齐**。
4. **轰炸区**：27 个 `bomb/*` 的落点选择、频率、范围、实体生命周期、方块破坏规则。
5. **完整地图生成**：45 个 `mapgen/*` 的 25 步流程、尺寸/原点/边界、seed 语义、地形与结构顺序。
6. **killfeed / stats / rank**：64 个 killfeed 函数 + 54 个 advancement 的数据字段与计分来源。
7. **`pubb:drop/tick`、`pubb:bomb/tick`、`pubb:zone/tick`、`pubb:death/tick`、`pubb:item/paving_egg/tick`、`rims:signup/heartbeat`、`rims:layout/tick`、`rims:plan/tick`、`trace:tick`、`bridge/colorparty/swon/duel:zzz`** 等 14 条链体的真实逻辑。

## 6. 建议的下一切片

**D2 — PUBB Runtime Spine**，且把 S2-A（依赖图，只读）作为它的第一步：

- 先画出 `RimsCore` / `RimsTickHost` / `RimsMatchOffice` / `RimsHudHost` / `RimsMapgenService` / `PubbInterferenceAdapter` 的创建-持有-销毁关系与事件注册点；
- 再加 `PubbRuntime`（server start 创建、server stop 幂等清理、不继承旧 Session）；
- 不搬迁 `rims-core`，不新增玩法规则。

**不建议现在做 D3/D4**：地图生成规则尚未抽取（§5.5），方案自己的门槛写着「完整地图生成尚未可靠完成前，不允许将玩家自动送入正式 RUNNING」。

## 7. 证据强度声明

- 本文件所有「代码事实」均可由当前 HEAD 复核；「测试」是本机实跑；「实机」引用 2027-01-01/02 的专用服日志。
- `UNVERIFIED`：HUD 实机观感、`rebuild_required` 故障注入、以及三份 `_migration_reports` 的历史结论（工作区文件，未在本轮逐条复核旧函数）。
- `NOT RUN`：本批次不做任何实机（D0 只读）。
