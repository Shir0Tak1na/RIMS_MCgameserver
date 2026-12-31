# RIMS Fabric Migration ADR & Roadmap v3.2
## Spike 结论吸收、依赖治理与执行顺序修订

- 状态：Review Candidate
- 基础路线图：`RIMS_Fabric_Migration_ADR_Roadmap_v2.3.md`
- 配套规格：`RIMS_Fabric_Implementation_Specification_v3.2.md`
- 状态矩阵：`RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md`
- 日期：2026-12-31

> v2.3 的 Issue 编号和依赖关系继续有效。本文件修订 Spike 验收解释、吸收已提供的远端报告结论，并记录待批准 ADR。完整依赖图以 v2.3 为准。

---

# 1. Spike 验收判定规则

Spike 旨在回答架构风险问题，不要求在 Phase 2 完成后续生产 Issue。

通过门槛须经独立复核确认（见《实施规格 v3.2》1.5 节）。

`Validated` 的必要条件：
1. 核心架构问题已由可复现证据回答；
2. 实验范围、假设、环境和排除项清楚；
3. 剩余生产化条件已分配到具体 RFM Issue；
4. 相关依赖和验收责任明确。

`Rejected + Alternative` 的必要条件：
1. 原方案被证据否定；
2. 替代方案已写入 ADR 和规格；
3. 替代方案的关键可行性完成 Spike 级验证；
4. 剩余生产化条件已分配到具体 RFM Issue。

替代方案只写进文档但没有 Spike 级可行性证据，仍然是 `Inconclusive / Blocked`。

报告自评、独立审查和 GitHub Issue 状态必须分开记录。报告自评为限定 `Validated`，不等于独立审查已经通过。

# 2. 已提供的分支 / 报告结论

| Issue | 提交（短 SHA） | 报告自评 / 观察结论 | 独立审查状态 |
|---|---|---|---|
| RFM-007 | `23d5a8d0` | 限定范围 `Validated`，附生产化条件 | Pending |
| RFM-008 | `7c98331f` | 限定范围 `Validated`，但 Chat 未测试 | Incomplete / Pending |
| RFM-009 | `12d03b97` | Gamerule 作用域为全局；原 per-instance lease 方案不成立 | Alternative feasibility pending |
| RFM-010 | `af59d2d2` | `Inconclusive` | Pending |
| RFM-011 | `c91c37dd` | `Scoped Validated` | Pending; blocked by RFM-010 |
| RFM-012 | `635906cf` | 限定假设已验证，未完整结项 | Pending |
| RFM-013 | `380e1fd5` | 限定范围 `Validated` | Pending |
| RFM-014 | 无 | 未见远端实现 / 报告 | Not started / Not evidenced |

短 SHA 只用于定位线索；正式审查记录必须补全完整 SHA、分支名、报告路径和测试命令。

# 3. ADR 修订

## ADR-REV-001 — 生产子集保留，但不继续越级扩张

状态：Accepted

Item Authoring v1 与 Runtime Data Contracts v1 已进入生产分支。保留现有可用代码，但不将其当作 RFM-012 / RFM-013 的完整通过证据，也不继续扩张依赖未验证风险的生产功能。

## ADR-REV-002 — Arena 物理隔离优先

状态：Proposed

RFM-010 当前仍为 `Inconclusive`。优先比较活动实例独立维度和受控专用维度池；事件守卫作为补充。ADR 批准前不推进依赖 RFM-010 的生产实现。

## ADR-REV-003 — Phase 3 继续关闭

状态：Accepted

Phase 3 只有在 RFM-007 至 RFM-014 全部达到 Phase 2 Gate 后才能开放。

## ADR-REV-004 — plugins 工作线冻结扩张

状态：Provisional

不删除、不合并、不继续扩张，等待明确的项目归属决定。

## ADR-REV-005 — Gamerule 是全局共享资源，不提供 per-instance isolation

状态：Proposed; requires Spike-level alternative validation

RFM-009 报告显示目标 Gamerule 作用域为全局共享。原 per-instance lease 设计被拒绝。

替代方向按优先顺序：实例内事件层行为实现；无法实例化的规则使用全局仲裁；仍不足时限制单实例。细则、通过标准与被取代条款见《实施规格 v3.2》第 3 节。

**批准条件：** 通过《实施规格 v3.2》3.4 节全部验证。生产化归属 RFM-032（Gamerule Behaviour Isolation, Global Arbitration and Restoration）。

## ADR-REV-006 — UI 全局资源的仲裁策略

状态：Proposed

RFM-008 已观察到部分 UI 状态存在全局共享限制。Sidebar / Team / Tab 不得假设为多实例独立；Chat 未测试，RFM-008 不能完整结项。

生产化归属 RFM-030：采用全局 UI ownership / arbitration、冲突拒绝或降级，不让实例写入互相覆盖。BossBar、Actionbar、Chat 保留各自独立证据。

---

# 4. Phase 2 Issue 的当前判断

## RFM-007

报告自评限定范围 `Validated`。独立审查重点是确认快照与恢复的核心架构问题已经回答，并把生产化条件分配到 RFM-043 / RFM-018 等后续 Issue。不能要求 Spike 代替生产实现。

## RFM-008

Chat 未测试，因此不能完整结项。补测 Chat，或通过实验确认其共享作用域并验证替代策略。其余 UI 类型按实际证据分类。

## RFM-009

原 per-instance lease 方案被拒绝。需按《实施规格 v3.2》3.4 节验证替代方案；通过后方可 `Rejected + Alternative`。

## RFM-010

当前 `Inconclusive`。先完成空间所有权 ADR，再完成实验验证。RFM-011 依赖 RFM-010。

## RFM-011

当前 `Scoped Validated`，只承认既有快照 / diff / restore / 正常重启 baseline persistence 范围。Journal、崩溃中断恢复、完整资源清理和预算路径仍未完成。不得越过 RFM-010。

## RFM-012

报告验证了限定假设，但未完整结项。独立审查需判断其架构问题是否已回答，并将生产化条件分配到 RFM-027；不要把完整物品系统要求全部压给 Spike。

## RFM-013

报告自评限定范围 `Validated`。独立审查需确认版本 pin 的核心架构问题是否回答，并将生产 Loot / reload / lifecycle 接线分配到 RFM-026 / RFM-027 等适用 Issue。

## RFM-014

未见远端分支或报告。尽早启动；重点覆盖 mappings、服务器线程、I/O、异步回调、任务取消、关服、分 tick 预算和失败清理。

# 5. 下一步执行顺序

1. **补齐 v2.3 基线文档入库**：Implementation Specification v2.3、Roadmap v2.3、Engineering Plan v1.1 与 v3.2 修订文件一起提交。
2. **独立复核 RFM-007**：检查 `23d5a8d0` 对应完整 commit、报告、源码和日志；明确生产化条件归属。
3. **补齐 RFM-008 Chat**：在 Chat 结论未确定前不关闭完整 Issue。
4. **验证 RFM-009 替代方案**：实例内行为实现优先，其次全局仲裁（《实施规格 v3.2》3.4 节）。
5. **RFM-010 ADR 与 Spike**：空间隔离决策先行。
6. **RFM-011**：等待 RFM-010 通过后，补 Durable Journal、故障注入、崩溃恢复和资源清理。
7. **尽早启动 RFM-014**：当前未见实现，不应继续停留在“待复核”。
8. 复核 RFM-012 / 013 的报告自评和剩余工作分配。
9. Phase 2 Gate 总审查；全部通过后才开放 RFM-015。

# 6. 模块依赖文档修正

构建脚本 / README 已记录 7 条模块依赖边，而 `MODULE_DEPENDENCY_RULES.md` 仍记录 6 条。必须更新文档并核对每条边的方向；仅把数字 6 改成 7 不足以完成修订。

# 7. Phase 3 Gate

Phase 3 继续关闭。只有 RFM-007 至 RFM-014 全部为 `Validated` 或 `Rejected + Alternative`，且每项满足本文件第 1 节的判定规则，才可开放 RFM-015。

RFM-043 仍是 Phase 3 生产实现，包含 Durable Journal、Player Recovery Store 和 settlement-intent storage；它不等同于 RFM-007 或 RFM-011。

---

# 8. 仓库文件基线

v3.2 需要与以下原始文件一起提交：
- `RIMS_Fabric_Implementation_Specification_v2.3.md`
- `RIMS_Fabric_Migration_ADR_Roadmap_v2.3.md`
- `RIMS_Fabric_Engineering_Plan_v1.1.md`

不要用增补文件替代原始规范。

---

# 9. 目标 Issue 追加验收条款

条件编号见《实施规格 v3.2》第 10 节。下列条款追加到对应 Issue 的原验收要求。

| Issue | 追加验收 |
|---|---|
| RFM-016 | 实例创建时固定数据版本，reload 后运行中实例不变（C-013-1） |
| RFM-017 | reload 经服务器线程调度，关服与失败路径有测试（C-013-2） |
| RFM-018 | 真实断线与重连测试通过；登录恢复不在主线程同步读盘；重连和死亡的恢复时机明确；目标缺失时安全返回（C-007-1、3、4） |
| RFM-019 | 动态维度卸载与数据包变更下的安全返回和补偿有集成测试（C-007-3） |
| RFM-026 | 真实数据读取、校验与大小限制；带权抽取与嵌套解析测试；性能基准（C-013-3、4） |
| RFM-027 | 世界级物品流转验收；schema 迁移与 `Invalid` 处置；资源包缺失对照；唯一实例令牌（C-012-1～3） |
| RFM-030 | 回调线程安全；所有权、清理顺序与限额；不依赖未测通道（C-008-1～3） |
| RFM-032 | 按实施规格第 3 节实现；生产化条件待 009 验证后补充 |
| RFM-043 | 版本化快照与字段白名单；并发、背压、耐久假设与保留期基准（C-007-2、5） |
