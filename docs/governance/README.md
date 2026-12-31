# RIMS Fabric 规范与治理文档索引

> 更新日期：2026-12-31（Asia/Shanghai）　状态：**v3.2 Review Candidate 已入库；正式规范归档尚未完成。**

本目录统一存放负责人提供的 Fabric 迁移规范、路线图与状态矩阵。这里只做原文归档与索引，不在实现侧改写规范内容，也不把审阅稿冒充已批准基线。

## 1. 已入库的 v3.2 审查文件（与来源逐字节一致）

| 文档 | 大小 | SHA-256 | 来源 |
|---|---:|---|---|
| [Implementation Specification v3.2](RIMS_Fabric_Implementation_Specification_v3.2.md) | 13,557 bytes | `836f3ae01f86f6fd45519670a84b9a076a3efea1f34317da39c625d0aca524cb` | `C:/Users/30904/Desktop/RIMS_Fabric_Implementation_Specification_v3.2.md` |
| [Migration ADR & Roadmap v3.2](RIMS_Fabric_Migration_ADR_Roadmap_v3.2.md) | 8,849 bytes | `956f12c54e8abdc9200876bab0e08047004d2a54e07ce4c15a2332b44bf7fa7a` | `C:/Users/30904/Desktop/RIMS_Fabric_Migration_ADR_Roadmap_v3.2.md` |
| [Phase 0–2 Status Matrix v3.2](RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md) | 10,734 bytes | `1324973f693e6c7da29a2dbb7ecc5adb4f736f3a23d08af04bdec83e011ab769` | `C:/Users/30904/Desktop/RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md` |

三份文件均为负责人于 2026-12-31 提供的原文件副本，保留其 `Review Candidate` / `Review Working Matrix` 状态、日期与全部原文，包括其中的短 SHA 与待办勾选。摘要和大小由入库后 `ops_stat` 校验。

## 2. 正式归档缺件（阻塞，不伪造）

《实施规格 v3.2》§8 与《路线图 v3.2》§8 要求 v3.2 与以下原始文件一并提交；v3.2 是增量修订，不替代 v2.3 全文：

- [ ] `RIMS_Fabric_Implementation_Specification_v2.3.md`
- [ ] `RIMS_Fabric_Migration_ADR_Roadmap_v2.3.md`
- [ ] `RIMS_Fabric_Engineering_Plan_v1.1.md`

本次请求只提供了三份 v3.2 文件；在 `C:/Users/30904/Desktop`、`Documents`、`Downloads` 的限定检查中未找到上述三份原始文件，仓库此前也没有。**因此当前仓库只是提前纳入 v3.2 审查稿，不满足 v3.2 自己规定的完整基线归档条件；未提供的 v2.3 条款无法在本仓库核对，不能由实现方凭记忆补写。** 请负责人把三份原文放入仓库（本目录）后再将治理归档标记完成。

## 3. 当前采用的 v3.2 审查口径

- 四类状态必须分开：报告自评、证据范围、独立复核、正式 Issue 状态。分支存在、已推送或报告自评通过，都不等于独立复核通过或 Issue 已关闭。
- Phase 3 保持 **CLOSED**；RFM-007..014 全部经独立复核达到 `Validated` 或 `Rejected + Alternative` 前不得开放 RFM-015。RFM-043 的 Durable Journal / Player Recovery Store / settlement-intent storage 是 Phase 3 生产实现，不等同于 RFM-007/011。
- 保留已进入生产分支的 Runtime Data Contracts v1 与 Item Authoring v1；按 ADR-REV-001 不把它们当作 RFM-012/013 完整结项，也不继续扩张依赖未验证风险的生产功能。
- RFM-010 为 `Inconclusive`，ADR-REV-002 “Arena 物理隔离优先”为 `Proposed`；事件守卫仅补充。实现侧已提交深化审查草案 [ADR_RFM-010_PHYSICAL_ISOLATION.md](../architecture/ADR_RFM-010_PHYSICAL_ISOLATION.md)；独立初审认可独占维度方向但结论为 **Request Changes / 暂缓批准**。当前修订稿 v3 仍为 Proposed / Request Changes（第二轮独立审查 Request Changes，待复审、未批准、不改变矩阵状态），已补齐生命周期状态机、租约 fencing、跨维度威胁模型、事务式 reset/崩溃恢复、性能容量规划与可量化 S1–S3 验收，并吸收 DOC-001～003；纯 Java 参考协议模型 v2 修复审查 P0/P1、18/18 测试通过，但仍不是 Minecraft 实机隔离或生产持久化证明；建议 B+D 组合（受控专用维度池为近期目标，D 单活动实例须走同一清理恢复协议且不替代 RFM-011）。RFM-011 仅 `Scoped Validated` 子集，依赖 RFM-010，不能提升为完整通过；先完成物理隔离决策，再补 Durable Journal、故障注入与崩溃恢复。
- RFM-008 因 Chat 缺测不能完整结项；RFM-009 原 per-instance lease 被否定，替代方案尚待规格 §3.4 的 Spike 级验证；RFM-014 为 `Not evidenced / Not started`，应尽早启动。
- ADR-REV-004 对 `plugins` 线为 `Provisional`：不删除、不合并、不继续扩张，等待负责人决定归属。

## 4. 报告定位与复核入口

以下分支已发布于 `origin`，供远程只读复核；提交为当前分支指针（正式复核记录仍须写全 SHA、报告路径、命令、核对日志与未复跑部分）：

| Issue | 分支 | 当前提交 | 报告自评 / 结论 | 独立复核 | 正式状态 |
|---|---|---|---|---|---|
| RFM-007 | `spike/rfm-007-player-recovery` | `23d5a8d093a16814b8a00a0228ac70d68548abee2cb87cd8ea1e35d8a558d137` | 限定范围 `Validated`，附生产化条件 | 待复核 | 未关闭 |
| RFM-008 | `spike/rfm-008-ui-isolation` | `7c98331ffdd7e23b7972428f19d6f4d99a8b3739d31c7f431ce05937f882bf22` | 限定范围自评；Chat 缺测 | Incomplete / Pending | 未关闭 |
| RFM-009 | `spike/rfm-009-gamerule-scope` | `12d03b976acbd56bb0668164821d59d8b62b908189aa7668702d96fd8cd74079` | 原 per-instance lease 不成立；替代待验证 | 待复核 | 未关闭 |
| RFM-010 | `spike/rfm-010-arena-ownership` | `af59d2d2975ebf7ff5566f6ac515d1bd088ca6e38191868e4fdf1716f4f76fba` | `Inconclusive` | 待复核 | 未关闭 |
| RFM-011 | `spike/rfm-011-map-rollback` | `c91c37ddc23c7c6c02683e6a2063073b23dd6ff0dcdc03ad29400a92551ccbd0` | `Scoped Validated`，仅基础子集 | 待复核；依赖 010 | 未关闭 |
| RFM-012 | `spike/rfm-012-item-identity` | `635906cfe8c94389dbbf75b3e8946a049b869798accbd1a9ff8dcbcac6f64396` | 限定假设已验证，未完整结项 | 待复核 | 未关闭 |
| RFM-013 | `spike/rfm-013-version-pinning` | `380e1fd591e8ed1bf896ffb1ba202930b4d5d9a5f16a70fb537338d725ba15aa` | 限定范围 `Validated` | 待复核 | 未关闭 |
| RFM-014 | 无 | — | `Not evidenced / Not started` | 不适用 | 未实现；应尽早启动 |

说明：规格/路线图文本中的 `ADR-REV-001`/`ADR-REV-003` 为 Accepted，其余仍为 Proposed/Provisional；这些治理状态不代替独立技术复核。
