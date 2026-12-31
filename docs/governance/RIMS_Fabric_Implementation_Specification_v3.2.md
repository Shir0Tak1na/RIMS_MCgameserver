# RIMS Fabric Implementation Specification v3.2
## v2.3 规范基线 + Spike 结果吸收修订

- 状态：Review Candidate（待独立技术复核）
- 基础规范：`RIMS_Fabric_Implementation_Specification_v2.3.md`
- 基础路线图：`RIMS_Fabric_Migration_ADR_Roadmap_v2.3.md`
- 工程预案：`RIMS_Fabric_Engineering_Plan_v1.1.md`
- 配套路线图修订：`RIMS_Fabric_Migration_ADR_Roadmap_v3.2.md`
- 配套状态矩阵：`RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md`
- 日期：2026-12-31

> 本文是 v2.3 的增量修订，不替代 v2.3 全文。除本文件明确修改的内容外，v2.3 的接口、状态协议、领域模型、技术约束和其余条款继续有效。正式归档时，v2.3 原文、Engineering Plan v1.1、v3.2 修订文件必须一并纳入仓库，不能只提交增补文件。

---

# 1. Spike 的验收语义（新增，适用于 RFM-007 至 RFM-014）

## 1.1 Spike 验证的是架构风险，不是生产完备性

Phase 2 Spike 的目标是回答架构决策问题，避免 Phase 3 在关键平台限制尚不清楚时开始生产实现。Spike 不要求提前实现后续生产 Issue 的全部功能。

因此必须区分：

- **Spike conclusion**：本 Spike 的架构问题是否已经由证据回答；
- **Production readiness**：后续生产功能是否已经完成；
- **Independent review**：当前报告是否已由独立审查确认；
- **Issue state**：GitHub Issue 是否正式关闭。

这四者不得合并为一个模糊的“完成”状态。

## 1.2 Spike 通过条件

一个 Spike 可以在有限、明确的实验范围内达到 `Validated`，即使仍有生产化工作，前提是全部满足：

1. Issue 所提出的核心架构问题已由可复现证据回答；
2. 实验范围、环境、假设和排除项明确；
3. 结论在该范围内稳定，不依赖未说明的假设；
4. 剩余生产化条件已分配到具体后续 RFM Issue，或已建立明确的新 ADR / 规格任务；
5. 后续 Issue 的依赖关系和验收责任明确；
6. 没有将未验证的生产能力描述为已经实现。

若核心问题没有回答，或剩余条件没有明确归属，则为 `Inconclusive / Blocked`。

## 1.3 `Rejected + Alternative` 通过条件

该状态不能仅表示“原方案不行”。必须同时满足：

1. 原方案被实验或平台证据否定；
2. 替代方案已写入 ADR 和实施规格；
3. 替代方案的关键可行性已通过 Spike 级验证；若尚未验证，仍为 `Inconclusive / Blocked`；
4. 剩余生产化条件已分配到具体 RFM Issue；
5. 相关后续 Issue 已更新依赖和验收条款。

**统一规则：替代方案必须写入文档并完成 Spike 级可行性验证。** 仅写入文档不足以通过 Phase 2 Gate；但不要求在 Phase 2 就完成替代方案的生产实现。

## 1.4 Phase 2 Gate 的正确解释

RFM-007 至 RFM-014 全部**经独立复核确认**达到以下之一，才可开放 Phase 3：

- `Validated`：核心架构问题已回答，生产化条件有明确归属；
- `Rejected + Alternative`：原方案被否定，替代方案已记录并完成 Spike 级可行性验证，剩余生产化条件有明确归属。

`Inconclusive / Blocked` 不通过。

Spike 的 `Validated` 不代表其后续生产 Issue 已完成。例如 RFM-007 通过不代表 RFM-043、RFM-018 已完成；RFM-013 通过不代表 RFM-026、RFM-027 已完成。

## 1.5 独立复核

- 复核者是未执行该 Spike、也未撰写其报告的人或模型。
- 复核记录包含：复核者、被审提交的完整 SHA、报告路径、核对过的测试与日志、未复跑的部分、结论和日期。
- 结论为 `通过`、`不通过` 或 `需补证`。只有 `通过` 计入门槛。
- 复核后若结论所依据的代码或报告发生变化，须复核差异。

# 2. RFM-008 — Multi-instance UI / Scoreboard / Chat / Tab

## 2.1 范围修正

RFM-008 的原始范围明确包括 Sidebar、BossBar、Actionbar、Team、Tab 和 Chat。报告未测试 Chat，因此 RFM-008 不得按完整 Issue 关闭。

状态记录必须区分：

- 报告已验证的 UI 类型；
- 已确认是全局或非实例隔离的 UI 类型；
- 未验证的 UI 类型；
- 需要后续生产化处理的 UI 类型。

## 2.2 已知平台约束的规格要求

若 Sidebar 或 Team/Tab 的底层状态为全局共享，不能承诺同一玩家或同一服务器内可以同时维持多个互相独立的实例视图。

后续实现必须采用明确的仲裁策略，例如：
- 对共享 UI 资源建立单一所有权；
- 由 Presentation / UI service 做统一仲裁；
- 冲突时拒绝、排队或降级，而不是由后写入覆盖先前实例；
- 玩家离开实例或实例结束时恢复原有显示状态；
- 只有 Spike 已验证可按玩家定向控制的 UI 类型，才允许声明 per-player isolation。

BossBar、Actionbar、Chat 的隔离结论不得从 Sidebar / Team 结果推断，必须按实际测试记录。

## 2.3 当前验收状态

RFM-008 报告自评为限定范围 `Validated`，但 Chat 未测试，因此完整 RFM-008 仍未通过。应补测 Chat 或明确验证其不可隔离并提交替代方案。剩余生产化任务可分配到 RFM-030。

# 3. RFM-009 — Gamerule Scope and Lease

## 3.1 架构结论修订

RFM-009 报告确认目标 Gamerule 的作用域为全局共享，不能依赖 per-instance lease 实现真正的实例隔离。

因此，原先“每个实例独立持有 Gamerule Lease”的设计必须从规格中移除，不能继续要求每个实例独立修改共享 Gamerule。

## 3.2 替代方案（按优先顺序）

1. **实例内行为实现（首选）。** 由实例自有代码在事件层实现行为，判定时显式取得实例上下文，全局 Gamerule 保持固定值。逐条规则评估可行性。
2. **全局仲裁（仅限无法实例化的规则）。** 由单一全局协调器持有该规则；需要相同值的实例可共享，需要冲突值的请求被拒绝或排队。
3. **单实例限制。** 仲裁仍不足时，依赖该规则的玩法同一时间只允许一个实例。

约束：

- 不允许后写入覆盖先前持有者；
- 修改前持久化原始值、目标值、持有者和恢复状态；
- 最后一个持有者释放后才恢复原值；
- 发现当前值与记录不符（如管理员中途修改）时只报告并保留现值，不盲目覆盖；
- 全局仲裁不是 per-instance isolation，不得如此描述。

每条用到的规则须在分类表中记录：规则 ID、所用方案、理由、验证证据。

## 3.3 后续服务影响

RFM-032 标题改为 **Gamerule Behaviour Isolation, Global Arbitration and Restoration**。生产职责为：实例内行为实现所需的公共支持、无法实例化规则的全局仲裁、冲突拒绝与恢复。

## 3.4 验收状态与 Spike 通过标准

替代方案通过下列全部验证后，RFM-009 可记为 `Rejected + Alternative`；否则记为 `Inconclusive / Blocked`：

1. 同一服务器上两个实例对同一行为（建议 PvP 或摔落伤害）取不同结果，全局 Gamerule 值不变；
2. 冲突的全局值请求被拒绝，现值不变；
3. 相同值可共享，只有最后一个持有者释放后才恢复原值；
4. 持有期间强制结束进程，重启后恢复原值；
5. 管理员中途改值时只报告，不覆盖。

第 1 项在 Dedicated Server 上验证；第 2、3 项可用单元测试；第 4、5 项须在 Dedicated Server 上验证。

## 3.5 被取代的旧条款

| 文档与位置 | 原内容 | 现行内容 |
|---|---|---|
| 规格 v2.3 §4.4 | `GameRuleLeaseService` | 本文 3.2 的行为实现与全局仲裁服务 |
| 规格 v2.3 §7.5.1 恢复表 | Gamerule lease 行 | 仅记录全局持有；含持有者集合与原值，按 3.2 恢复 |
| 规格 v2.3 §9.3 | Gamerule lease、原值登记 | 仅方案 2、3 需要登记 |
| 规格 v2.3 §12（全部） | GameRuleLease 模型与冲突策略 | 本文第 3 节 |
| 规格 v2.3 §16.5 | Gamerule 租约持久化 | 全局持有记录持久化 |
| 规格 v2.3 §21.1 | Gamerule lease 冲突测试 | 本文 3.4 |
| 路线图 v2.3 ADR-006 | `GameRuleLease` | 本文第 3 节 |
| 路线图 v2.3 RFM-032 | Gamerule Lease and Restoration | 本文 3.3 的新标题与职责 |
| 工程预案 v1.1 §5 RFM-009 | 冲突配置拒绝 | 保留，并补充 3.2 的优先顺序与 3.4 的通过标准 |

# 4. RFM-007 / 012 / 013 的限定范围结论

报告自评状态必须保留，不能在矩阵中被压扁为单纯 `Inconclusive`：

- RFM-007：报告自评限定范围 `Validated`，带生产化条件；
- RFM-012：报告自评限定假设已验证，但未完整结项；
- RFM-013：报告自评限定范围 `Validated`。

独立复核时应检查核心架构问题是否回答、限制是否完整、剩余工作是否分配到具体生产 Issue。不得要求 Spike 提前完成后续生产 Issue 的全部工作，也不得将 Spike 结果等同于生产实现。

# 5. RFM-014 — 未见远端实现

截至本修订所依据的仓库核对结果，未发现 RFM-014 对应远端实现分支或报告。

状态应记为 `Not evidenced / Not started`，而不是“远端分支待复核”。

RFM-014 应尽早启动，验证：
- mappings 全项目一致；
- 世界对象只在服务器线程修改；
- I/O 与纯计算线程分离；
- async callback 安全回到服务器线程；
- PreparationTask 可取消；
- 服务器关闭时任务终止与清理；
- 地图准备按 tick 预算推进；
- 取消和失败后的资源清理；
- Dedicated Server 可复现实测。

RFM-014 阻塞 RFM-015、017、020、023，未通过前不得开始依赖它的 Phase 3 实施。

# 6. RFM-010 / RFM-011 继续有效的边界

- RFM-010 当前报告结论为 `Inconclusive`；空间隔离 ADR 尚未批准。
- RFM-011 当前仅为 `Scoped Validated`；依赖 RFM-010，不能提升为完整通过。
- RFM-011 的既有 320-cell 实验不能替代 Durable Journal、故障注入和崩溃恢复。
- 先完成 RFM-010 的物理隔离决策，再继续 RFM-011 的 Journal / crash recovery 验证。

# 7. 工程依赖门禁的文档一致性

当前构建脚本 / README 记录 7 条依赖边，而 `MODULE_DEPENDENCY_RULES.md` 仍记录 6 条。后者必须更新为与实际构建门禁一致，并明确 7 条边的方向。

在该文档修订并由构建验证后，才可称模块依赖文档与门禁一致。不得只修改数字而遗漏实际依赖方向。

# 8. 仓库基线文件要求

v3.2 不得作为孤立增补文件提交。仓库必须包含：

1. `RIMS_Fabric_Implementation_Specification_v2.3.md`
2. `RIMS_Fabric_Migration_ADR_Roadmap_v2.3.md`
3. `RIMS_Fabric_Engineering_Plan_v1.1.md`
4. `RIMS_Fabric_Implementation_Specification_v3.2.md`
5. `RIMS_Fabric_Migration_ADR_Roadmap_v3.2.md`
6. `RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md`

如果仓库采用 `docs/architecture/` 或其他目录，应统一存放并在 README / docs index 中建立入口。v2.3 原文不得被 v3.2 覆盖或删除。

---

# 9. 不变的治理结论

- Phase 3 继续关闭，直到 Phase 2 Gate 全部通过。
- RFM-011 依赖 RFM-010。
- RFM-043 是 Phase 3 生产实现，不等同于 RFM-007 / RFM-011。
- 分支存在、提交已 push、报告自评通过，都不等于独立审查或正式 Issue 关闭。
- RFM-008 因 Chat 缺测不能完整结项。
- RFM-009 必须采用全局共享状态仲裁替代 per-instance isolation。
- RFM-014 当前没有远端实现证据，应尽早启动。

---

# 10. 遗留条件与归属

Spike 报告的遗留条件按下表归属。目标 Issue 的验收条款见《路线图 v3.2》第 9 节。独立复核时须补充表中遗漏的条件。

| 编号 | 来源 | 遗留条件 | 归属 |
|---|---|---|---|
| C-007-1 | RFM-007 | 真实断线集成测试；禁止登录时主线程同步磁盘恢复；取消与关服等待 | RFM-018 |
| C-007-2 | RFM-007 | 并发性能、背压与指标、fsync / 掉电假设、记录保留期 | RFM-043 |
| C-007-3 | RFM-007 | 动态维度卸载、数据包变更、安全返回点与失败补偿、人工处置通道 | RFM-018、019 |
| C-007-4 | RFM-007 | 重连与死亡后的自动恢复时机 | RFM-018 |
| C-007-5 | RFM-007 | 版本化快照 DTO 与字段白名单；新增被修改状态须有恢复测试 | RFM-043 |
| C-008-1 | RFM-008 | 断线回调调度到服务器线程；重连与停服竞态测试 | RFM-030 |
| C-008-2 | RFM-008 | 所有权与租约、清理顺序、唯一命名、限额与性能预算 | RFM-030 |
| C-008-3 | RFM-008 | 未测通道不得作为实例核心依赖 | RFM-030 |
| C-012-1 | RFM-012 | 容器移动、堆叠合并、死亡掉落、丢弃拾取、跨维度与重载的世界级验收 | RFM-027 |
| C-012-2 | RFM-012 | schema 迁移、`Invalid` 处置与审计、资源包缺失或拒绝对照 | RFM-027 |
| C-012-3 | RFM-012 | 需要唯一性的物品的唯一实例令牌 | RFM-027 |
| C-013-1 | RFM-013 | 版本固定接入真实 `GameInstance` | RFM-016 |
| C-013-2 | RFM-013 | reload 与服务器生命周期、线程调度接线 | RFM-017 |
| C-013-3 | RFM-013 | 真实数据读取与 schema 校验、大小限制、错误聚合 | RFM-026 |
| C-013-4 | RFM-013 | 带权抽取、嵌套解析、抽取次数与性能基准 | RFM-026 |

RFM-009 的生产化条件归属 RFM-032，在替代方案验证后补充。RFM-010、011、014 尚未得出可通过的结论，暂不列归属。C-012 中的定义格式与加载器已由 Item Authoring v1 部分实现，复核时确认剩余范围。
