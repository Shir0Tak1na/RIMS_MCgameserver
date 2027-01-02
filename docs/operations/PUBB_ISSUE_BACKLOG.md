# PUBB 后续 Issue 清单（2027-01-02）

> 依据：`RIMS_MCgameserver_2027-01-02_修复与推进计划.md` 与当天在 `feat/pubb-migration` 上的实测。
> 状态词只用 `PASS` / `FAIL` / `BLOCKED` / `NOT RUN` / `UNVERIFIED`，与计划案 §6.3 一致。

## 已完成（今日）

| 项 | 状态 | 证据 |
|---|---|---|
| R-001 弹射物归属 | 代码 + 单测 PASS；**实机 PASS** | `PubbProjectileWeapons` + `hitTool`，2027-01-02 两发缴械 |
| R-002 快照严格解码 | 代码 + 单测 PASS；**实机 PASS** | `Decoded` + 隔离副本，2027-01-02 `rejected=1` |
| `#rims:fishing_rod` 附魔组 | PASS | 未映射 18 → 17（3202 → 3203 修饰、3184 → 3186 已映射） |
| Loot 转换可复现 | PASS | `tools/loot/verify_conversion.py` 断言 40 池 / 1465 条目 / 3203 修饰 / 17 未映射 / 0 tag 缺失 |
| Loot 生产池实机加载 | PASS | 26.4.1 专用服 `loot catalogue published: pools=40` |

## P0 — 安全基线（剩余）

1. ~~**R-001 实机验证（换手后命中）**~~ — `PASS`（2027-01-02，两发 `qilin_disarm`）。
2. ~~**R-002 实机验证（损坏记录）**~~ — `PASS`（2027-01-02，`rejected=1` + `.rejected-<millis>.nbt` 保留原始条目与原因；同档另一条记录正常恢复）。
3. **`set_attributes`（16 项）的 v2 表达** — `NOT RUN`。需要先定属性叠加规则，再扩 `LootModifier`。
4. **`toggle_tooltips`（1 项）** — `NOT RUN`。先确认 26.4.1 的 tooltip 组件语义。

## P1 — 战利品

5. **概率验收（计划案 §3.3）** — `NOT RUN`。按档位/类别做分布对照，记录 TVD；目前只有计数核对。
6. **生产池入库决策（D-Loot）** — 待决。当前走「外部导入 + 可复现脚本」；若要入库，把 `pubb/` 提交到固定路径并在构建时复制。

## P2 — 玩法

7. **对局生命周期闭环**：报名→准备→部署→淘汰→终局→结算（今日已有 join/readiness/eliminate/stop/settle，缺安全区、轰炸、结算奖励）。`UNVERIFIED`。
8. **地图生成完整迁移**：240×240、模板方向/高度、两张地图连续构建无残留。`NOT RUN`（今日只回归了现有 `build/rebuild` 语义）。
9. **毒圈与轰炸区**：几何与执行分离、负坐标与偶数边界、伤害/提示/计时、落点一致。`NOT RUN`。
10. **七种火箭筒 / 四种陷阱**：行为规格 + 统一弹射物归属 + 爆炸不破坏受保护结构。`NOT RUN`（依赖 R-001 的追踪设施）。
11. **干扰武器边界复核**：背包/快捷栏/护甲范围、主副手重复触发、满包掉落、耐久与触发条件、腐化每次最多 1 件。`UNVERIFIED`（昨日实机覆盖触发，未逐条核对边界）。

## P3 — 架构与治理

12. **PUBB 运行时迁出 `rims-core`**：先定接口边界再搬，避免功能修复与结构调整混提交。`NOT RUN`。
13. **其他游戏模块独立审查记录**：Bridge/ColorParty/SWON/FBO/Duel/Pit/OpenCase/Trace。`NOT RUN`。
14. **事件注册与静态状态审计**：是否有重复注册、跨局残留、无 owner 的临时数据。`UNVERIFIED`（ARENA_RESTORE_SAFETY §2 已处理快照/流程/在飞守卫三类）。

## 今日未做但已记录

- 强杀进程后的数据一致性：已由 2027-01-01 的崩溃闭环验证（`knock` 见 ARENA_RESTORE_SAFETY §4.3）。
- 自动 CI：远端 Actions 无本轮运行记录，不得写成 CI PASS。

## 已完成批次（2027-01-02，全部已推送）

| 批次 | 内容 | 提交 |
|---|---|---|
| D0 | 实施审计 + 规则可追溯表 | `a13f706e` |
| D1 | R-001 弹射物归属、R-002 快照严格解码（前置批次完成） | `483ae5fb`、`ce42291c` 等 |
| D2 | `PubbRuntime` 每 run 所有者 + 依赖图/合同 | `957fedb1`、`2ec1cd8e` |
| D3 前置 | 旧版 mapgen 规格 + 31 个结构入 jar | `db20bf57`、`95892679` |
| D3-a | `PubbMapModules`（31 模块/2477 权重）+ `PubbMapPlan`（seed 决定论） | `49f74a00` |
| D3-b | `PubbIndoorPoints`（45 点）+ `PubbMapBuild`（tick 预算状态机） | `18225506` |
| D3-c | `PubbMapWorldSink` + `RimsMapBuildHost` + `/pubbgame map\|mapstatus\|mapcancel`，实机 540 tick 建完整图 | `fea0cf32` |
| D4 前置 | 旧版对局状态机规格 | `8ede15f2` |
| D4-b | `admit/beginBuild/lobbyGo/abort`、200 tick SETTLE、中途补登记，实机 `IDLE→BUILDING→AIRDROP` | `7d6ebc51` |

当前门禁：**71 suites / 580 tests / 0 failures**，`verifyModuleBoundaries` + `verifyPackaging` PASS。

下一批：**D5（Loot Distribution）**——现有 Loot v2 尚未实机验证，先搭好分发层再统一修改。