# RIMS Fabric Phase 0–2 Status Matrix v3.2
## Spike 报告自评、独立审查与正式状态分离

- 状态：Review Working Matrix
- 规范：Implementation Specification v2.3 + v3.2
- 路线图：Migration ADR & Roadmap v2.3 + v3.2
- 工程计划：Engineering Plan v1.1
- 日期：2026-12-31

> 本矩阵吸收用户提供的远端仓库核对结果。短 SHA 为定位线索，正式归档前必须补完整 SHA、分支名、报告路径和测试命令。本轮只依据分支、报告和构建脚本信息，不代表重新运行测试或独立认可报告结论。

---

# 1. 状态字段定义

每个 Spike 分开记录四种状态：

| 字段 | 含义 |
|---|---|
| Report self-assessment | 分支报告作者对 Spike 的自评 |
| Evidence scope | 实际验证范围及限制 |
| Independent review | 本轮是否完成独立审查 |
| Formal Issue state | GitHub Issue 是否正式关闭 |

Spike `Validated` 的判定重点是核心架构问题已由可复现证据回答，且剩余生产化条件已分配到具体 RFM Issue。它不要求 Phase 2 提前完成 Phase 3 生产实现。

`Rejected + Alternative` 还要求替代方案完成 Spike 级可行性验证；只写入文档不够。

# 2. Phase 2 总览

| Issue | Commit | 报告自评 / 观察 | 独立复核 | 当前判断 | 正式状态 |
|---|---|---|---|---|---|
| RFM-007 | `23d5a8d0` | 限定范围 `Validated`，带生产化条件 | 待复核 | 条件已归属，待复核确认 | 未关闭 |
| RFM-008 | `7c98331f` | 限定范围 `Validated`；Chat 未测 | 待复核 | 补 Chat 或验证替代 | 未关闭 |
| RFM-009 | `12d03b97` | 全局作用域；per-instance lease 不成立 | 待复核 | 替代方案待验证 | 未关闭 |
| RFM-010 | `af59d2d2` | `Inconclusive` | 待复核 | 未通过 | 未关闭 |
| RFM-011 | `c91c37dd` | `Scoped Validated` | 待复核 | 依赖 010，未通过 | 未关闭 |
| RFM-012 | `635906cf` | 限定假设已验证，未完整结项 | 待复核 | 条件已归属，待复核确认 | 未关闭 |
| RFM-013 | `380e1fd5` | 限定范围 `Validated` | 待复核 | 条件已归属，待复核确认 | 未关闭 |
| RFM-014 | 无 | 未见远端实现 / 报告 | 不适用 | 未开始 | 未关闭 |

Phase 3：**CLOSED**。本表没有任何一项因分支已 push 或报告自评通过而自动变成正式 `Validated`。

# 3. Phase 0 — Legacy Freeze

## RFM-001

已知工作：
- 旧 Datapack 完成 Minecraft 26.4.1 适配并通过实际运行；
- PUBB 毒圈重构完成适配并实时运行通过；
- Loot Table 优化双 Minecraft 实例负荷测试平均加载时间 2.03 秒；
- `docs/legacy/LEGACY_FREEZE.md` 与本地冻结源码基线已建立。

仍需复核：
- 2.03 秒计时起止口径、样本、预热、环境、mean / percentiles；
- “减少约 34 秒”的比较基线；
- 资源许可 / 来源清单；
- 玩家档案字段盘点；
- 远端 Legacy tag / Release 仍按此前决策暂缓，不能写成已完成。

当前：冻结基线已建立，完整归档验收仍有证据待补。

# 4. Phase 1 — Engineering Foundation

## 4.1 已知工程基线

候选 / 验证环境：
- Minecraft 26.4.1；
- Java 25；
- Gradle 9.9.4；
- Loom 1.20.2；
- Fabric Loader 0.20.1；
- Fabric API 0.170.1+26.4.1。

生产 JAR 已知证据：
- `rims-0.1.0-m0.jar`；
- 108,854 bytes；
- SHA-256 `22c39528781070731de0d835c8c21708c2da2f93e88240c40d8a64db1ce75285`；
- 92/92 tests passed；
- 80 项打包检查通过；
- 64 个自有 class；
- 本地 Dedicated Server smoke pass；
- Vanilla 客户端登录，Inventory 确认收到 `rims:pubb/emt_launcher`。

限制：只实测一个物品，不代表所有物品路径均已验证。

## 4.2 RFM-004

Loom multi-project one-JAR 已在 official mappings、无 Mixin / AW 的空骨架范围验证。不得扩大解释为复杂打包场景已全面验证。

## 4.3 RFM-005

本地真实 Dedicated Server MC 26.4.1 / Java 25 smoke 通过，exit 0。GitHub Actions 远端 CI 是否已运行需查最新状态。

## 4.4 RFM-006

构建脚本 / README 当前记录 **7 条**模块依赖边通过。`MODULE_DEPENDENCY_RULES.md` 仍写 6 条，必须更新并核对实际方向。

# 5. Phase 2 — Spike 详细状态

## RFM-007 — Player Recovery Snapshot

- Commit：`23d5a8d0`
- 报告自评：限定范围 `Validated`，附生产化条件
- 独立审查：Pending

检查清单：
- [ ] 服务器线程采集；
- [ ] 不可变 DTO；
- [ ] 记录持久化成功后才允许修改玩家；
- [ ] I/O 期间断线；
- [ ] 恢复标记与玩家数据保存一致性；
- [ ] 重复恢复；
- [ ] 部分恢复；
- [ ] 目标维度不可用；
- [ ] 强制崩溃后登录恢复；
- [ ] 无物品复制 / 丢失；
- [ ] 降级策略。

判定原则：如果报告已回答核心快照 / 恢复架构问题，剩余生产化条件明确分配给 RFM-043 / RFM-018 等具体 Issue，则可通过 Spike Gate；不要求在 RFM-007 中完成后续生产系统。

## RFM-008 — Multi-instance UI / Scoreboard / Chat / Tab

- Commit：`7c98331f`
- 报告自评：限定范围 `Validated`
- 已知缺口：Chat 未测试
- 独立审查：Incomplete

必须补充：
- [ ] Chat 的作用域和隔离方式；
- [ ] Chat 无法隔离时的替代方案及可行性；
- [ ] Sidebar；
- [ ] BossBar；
- [ ] Actionbar；
- [ ] Team；
- [ ] Tab；
- [ ] 玩家离开 / 断线恢复；
- [ ] 多实例冲突仲裁。

不能因其他 UI 类型通过而推断 Chat 通过。生产化工作归属 RFM-030。

## RFM-009 — Gamerule Scope and Lease

- Commit：`12d03b97`
- 报告观察：目标 Gamerule 为全局共享作用域；per-instance lease 无法提供实例隔离
- 原方案：Rejected
- 替代方案：Global Gamerule Arbitration and Restoration
- 独立审查：Pending

替代方案按优先顺序为实例内行为实现、全局仲裁、单实例限制（《实施规格 v3.2》3.2 节）。

Spike 级验证清单：
- [ ] 两个实例对同一行为取不同结果，全局 Gamerule 值不变；
- [ ] 冲突值请求被拒绝；
- [ ] 相同值共享，最后持有者释放后才恢复；
- [ ] 持有期间强杀，重启后恢复原值；
- [ ] 管理员中途改值时只报告，不覆盖；
- [ ] 用到的规则已逐条分类；
- [ ] 生产化条件分配到 RFM-032。

未全部完成前为 `Inconclusive / Blocked`。

## RFM-010 — Arena Spatial Ownership and Chunk Ticket

- Commit：`af59d2d2`
- 报告结论：`Inconclusive`
- 独立审查：Pending

下一步：先完成物理隔离 ADR，再补实验。验证边界重叠、空间索引、维度归属、Chunk ticket、跨界实体、爆炸、投射物、方块传播、重置范围和负坐标。

当前仍阻塞 RFM-011 的完整验收。

## RFM-011 — Map Reset and Durable Resource Journal

- Commit：`c91c37dd`
- 报告结论：`Scoped Validated`
- 独立审查：Pending
- 依赖：RFM-004、005、010

已验证有限范围：
- 320 cells；
- 方块状态和箱子 NBT baseline；
- SHA-256 manifest；
- diff / restore；
- `changed=0` 复验；
- 重复 reset 幂等；
- 正常停服 / 重启后 baseline persistence。

未验证：
- Durable in-flight Journal；
- 重置中强制崩溃；
- 实体、掉落物、投射物及完整资源清理；
- 流体、计划 tick、全部 Block Entity；
- 多区域 / 跨维度；
- 分 tick 预算 / 性能；
- RFM-010 ownership 整合。

RFM-011 不得因有限范围 `Scoped Validated` 而视为完整 Issue 通过。

## RFM-012 — Custom Item Identity

- Commit：`635906cf`
- 报告结论：限定假设已验证，未完整结项
- 独立审查：Pending

核查：
- [ ] 类型身份；
- [ ] 仅对需要唯一性的物品验证唯一实例身份；
- [ ] schema 版本；
- [ ] 伪造 / 损坏识别；
- [ ] 堆叠拆分；
- [ ] 复制；
- [ ] 死亡掉落；
- [ ] 容器移动；
- [ ] 跨实例转移；
- [ ] 资源包拒绝 / 缺失；
- [ ] Vanilla 客户端行为。

若核心身份假设已验证，剩余生产化条件应分配给 RFM-027，而不是要求 Spike 实现完整物品系统。

## RFM-013 — Loot and Config Version Pinning

- Commit：`380e1fd5`
- 报告自评：限定范围 `Validated`
- 独立审查：Pending

核查：
- [ ] 实例创建时固定 catalog / config hash；
- [ ] reload 只影响新实例；
- [ ] 嵌套池循环；
- [ ] 超大数据；
- [ ] 权重边界；
- [ ] RNG 隔离；
- [ ] 剩余生产化条件分配到 RFM-026 / 027 等适用 Issue。

生产契约子集存在不等于真实 GameInstance pin、LootService 和 reload 生命周期已完整接线。

## RFM-014 — Mapping / Threading / Incremental Preparation

- Commit：无
- 远端分支 / 报告：未见
- 状态：Not evidenced / Not started

应尽早启动，不能继续标成“待复核”。

验证清单：
- [ ] mappings 全项目一致；
- [ ] 世界对象仅在服务器线程修改；
- [ ] I/O / 纯计算线程分离；
- [ ] async callback 安全回主线程；
- [ ] PreparationTask 可取消；
- [ ] 服务器关闭时任务取消与清理；
- [ ] 每 tick 预算；
- [ ] 取消 / 失败后资源清理；
- [ ] Dedicated Server 可复现实测。

# 6. 生产子集与 Spike 的区分

## Item Authoring v1

已存在生产子集：JSON 定义、custom_data 身份、三态识别、原子发布、诊断命令和有限 Vanilla 客户端验证。`behavior=none`，不代表玩法效果已实现。不能自动关闭 RFM-012。

## Runtime Data Contracts v1

已存在纯 Java 契约与 43 项测试；真实 JSON / IO、LootService、GameInstance pin、reload 生命周期接线尚未全部证明。不能自动关闭 RFM-013。

## RFM-043

Phase 3 生产实现，包含 Durable Journal、Player Recovery Store、settlement-intent storage。不是 RFM-007 / RFM-011 Spike 的别名。

# 7. 仓库文档基线与一致性任务

必须提交到仓库：
1. Implementation Specification v2.3 原文；
2. Migration ADR & Roadmap v2.3 原文；
3. Engineering Plan v1.1 原文；
4. Implementation Specification v3.2；
5. Migration ADR & Roadmap v3.2；
6. Phase 0–2 Status Matrix v3.2。

另外更新 `MODULE_DEPENDENCY_RULES.md`：
- README / build gate 记录 7 条；
- 该文件仍记录 6 条；
- 更新条数和每条依赖方向；
- 运行依赖门禁确认文档与构建规则一致。

# 8. 当前行动队列

1. 入库三份 v2.3 基线文件和三份 v3.2 修订文件；
2. 独立复核 RFM-007；
3. 补测 RFM-008 Chat；
4. 验证 RFM-009 全局替代方案；
5. RFM-010 ADR 与 Spike；
6. RFM-010 通过后再推进 RFM-011；
7. 尽早启动 RFM-014；
8. 独立复核 RFM-012 / 013；
9. Phase 2 Gate 总审查。

**Phase 3 继续 CLOSED。**

遗留条件与归属见《实施规格 v3.2》第 10 节。
