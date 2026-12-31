# RFM-010 — ADR-REV-002 v2 生命周期、Fencing 与恢复协议参考模型

- 日期：2026-12-31（Asia/Shanghai）
- 分支：`spike/rfm-010-lease-model`，基于 `fabric/rewrite` 提交 `7e0e663f`（ADR v2 Request Changes）。
- 性质：**纯 Java 协议参考模型与自动测试，不是 Minecraft 物理隔离 Spike，不是生产实现。** ADR-REV-002 仍为 `Proposed / Request Changes`，未批准；RFM-010 仍 `Inconclusive / Blocked`，RFM-011 不启动完整 Journal，Phase 3 继续 CLOSED。
- 目的：独立审查认为物理隔离方向正确但生命周期状态机、持久租约/fencing、reset/崩溃恢复协议必须先定义并证明。本模型在不接触 Minecraft、世界数据或文件系统的前提下，把这些协议不变量做成可执行、可重复的参考行为，供复审与后续真实 Spike 对照；不将其冒充 S1–S3 实机通过。

## 1. 实现范围

新增隔离纯 Java 子项目 `spikes/rfm-010-model`（`java-library`，不依赖任何生产项目、Fabric 或 Minecraft），主类 `DimensionLeaseProtocol`：

- 状态：`AVAILABLE / RESERVED / ACTIVE / RELEASING / RESETTING / QUARANTINED / RECOVERING`；未注册维度或持久状态非 AVAILABLE 一律不可分配。
- 租约记录：`dimensionKey / state / instanceId / leaseId / generation / createdAt / lastHeartbeat / recoveryPhase / cleanupVerified / activeTasks`。
- Fence：`(dimensionKey, instanceId, leaseId, generation)`；`authorizeMutation` 只对当前 ACTIVE 且四字段全匹配返回 true。释放进入 RELEASING 后新 mutation/新 task 立即被拒；旧 generation/lease 即使在维度重新分配后也永远被拒，task 完成只允许匹配的 ACTIVE/RELEASING 租约排空。
- 写前持久化：每次状态转换构造新 `LeaseRecord`，先 `Journal.append(record)` 成功，才更新内存权威记录并返回 fence。注入 `JOURNAL_COMMIT_FAILED` 时旧状态保持，未返回半成品 fence。`reserve` 从 AVAILABLE 生成递增 generation 与新 leaseId；ACTIVE 失败不会留下错误状态。
- 正常归还：`ACTIVE→RELEASING` 停止接新操作 → 必须完成全部 activeTasks 才可 `RELEASING→RESETTING` → `verifyReset` 写入清理验收 → 只有 `cleanupVerified=true` 且 tasks=0 才可 `completeReset` 提交 AVAILABLE 并清空旧 lease（generation 保留）；下一次分配 generation+1 且 leaseId 不同。
- 失败/崩溃：初始化/异常退出/reset 失败/租约过期转 QUARANTINED；`recoverOnStartup` 将任何非 AVAILABLE 持久记录转为 QUARANTINED（`CRASH_RECOVERY_REQUIRED`）而不是乐观清零；RESETTING 中途崩溃重启不 AVAILABLE。恢复只能 QUARANTINED→RECOVERING→验证→AVAILABLE，重复 begin/verify/complete 幂等，失败保持/回到 QUARANTINED，generation 不回退。

## 2. 自动测试（8/8 通过）

`DimensionLeaseProtocolTest`：

1. `reservationPersistsBeforeFenceAndOnlyAvailableAllocatable`：确认 journal 先记录 AVAILABLE/RESERVED，只有 AVAILABLE 可 reserve，RESERVED 未授权 mutation/release。
2. `persistenceFailureLeavesPreviousStateAndNoFence`：reserve 日志失败后仍 AVAILABLE generation0；activate 失败仍 RESERVED；重试成功。
3. `lifecycleDrainsTasksVerifiesResetAndMonotonicGenerationRejectsOldFence`：完整正常流程；未排空 TASK_DRAIN_PENDING；未 verify 不可 completeReset；重用 generation2 新 lease 生效，旧 lease authorize/heartbeat 被拒 STALE_FENCE。
4. `resetFailureAndCrashStayQuarantinedUntilVerifiedRecoveryAndRecoveryIsIdempotent`：reset 失败 QUARANTINED；从 journal 重启重新 QUARANTINED；旧 fence 不能 beginReset/authorize；重复 begin/verify 幂等，未 verify complete 被拒，complete 后重复返回 false，generation保持。
5. `midResetCrashNeverBecomesAvailableBeforeCleanRecovery`：RESETTING 已 verify 后模拟重启仍 QUARANTINED，不能 reserve；再次恢复加载仍 QUARANTINED。
6. `concurrentReservationsGrantExactlyOneLease`：24 个并发线程同时调用 reserve，恰1成功、23 NOT_AVAILABLE，最终 RESERVED generation1。
7. `leaseExpiryOnlyQuarantinesAndOldTasksCannotMutateAfterReuse`：timeout 只触发 QUARANTINED；恢复重用后新 lease 可写，旧 lease authorize=false、completeTask 被拒。
8. `malformedKeysAndInvalidTransitionsFailClosed`：非法维度 key、未知维度、generation 不符、非法状态转换全部拒绝。

## 3. 构建与边界

- 全量门禁 `./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain`：exit 0，`BUILD SUCCESSFUL in 31s`；生产 92 项测试继续通过，`spikes/rfm-010-model` 8 项通过、0失败/错误；RFM-006 OK 7条声明边；打包门禁通过。生产 JAR 重构建仍 108,854 bytes、SHA-256 `22c39528781070731de0d835c8c21708c2da2f93e88240c40d8a64db1ce75285`。
- 证据摘要：[rfm010-lease-model-evidence.txt](evidence/rfm010-lease-model-evidence.txt)。

## 4. 不能由本模型宣称的结论

- **不是 S1 物理隔离证据**：未启动真实 Minecraft Dedicated Server，未创建/删除/加载/卸载任何维度，未验证 TNT/实体/方块/玩家跨 level 隔离或跨维度传送/命令/传送门。
- **不是 S2/S3 实机证据**：Journal 只是内存接口与注入失败，未实现磁盘 WAL/fsync/原子替换、进程强杀掉电、Minecraft 实体/方块/reset 执行、UI 审计或性能容量。模型只证明参考协议在给定抽象下行为和拒绝路径自洽。
- **不是完整协议证明**：没有形式化模型检查/穷举所有交错；并发测试只覆盖 24 线程 reserve 单一场景；heartbeat/lease expiry 是逻辑时间，未验证真实时钟漂移/网络调度；没有比较多个维度/池耗尽/管理员跨维路由/维度删除。
- **生产与门禁不变**：后续须由独立复审接受协议并批准 ADR（或继续 Request Changes），然后才按 v2 §5 在真实 Dedicated Server 上做 S1–S3 及故障注入；此前 RFM-010 仍 `Inconclusive / Blocked`，RFM-011 不启动完整 Durable Journal，Phase 3 锁定。
