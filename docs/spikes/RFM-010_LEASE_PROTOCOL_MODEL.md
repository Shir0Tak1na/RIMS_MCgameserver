# RFM-010 — ADR-REV-002 生命周期、Fencing 与恢复协议参考模型（v2 修订）

- 日期：2026-12-31（Asia/Shanghai）
- 分支：`spike/rfm-010-lease-model`，基于 `fabric/rewrite` 提交 `7e0e663f`（ADR v2）与 `90b7ef21`（模型 v1）。本文件/代码为第二轮独立审查后的 v2 修订。
- 性质：**纯 Java 协议参考模型与自动测试，不是 Minecraft 物理隔离 Spike，不是生产实现。** ADR-REV-002 仍为 `Proposed / Request Changes`（文档修订稿 v3，未批准）；RFM-010 仍 `Inconclusive / Blocked`，RFM-011 不启动完整 Journal，Phase 3 CLOSED。

## 1. 对第二轮审查意见的修复

| 编号 | 修复 |
|---|---|
| MODEL-001 | 删除可单独授权后续操作的 `authorizeMutation`；改为唯一受控入口 `executeMutation(Fence, Mutation<T>)`，验证与操作执行在同一同步线性化边界内。RELEASING 无法与已进入边界的写入交错，之后才到达的旧任务被拒；正常任务完成前保持 activeTasks。真实 MC 适配仍须在 Server thread 的串行邮箱执行写入，不得用 Java synchronized 包住世界 tick。 |
| MODEL-002 | `verifyRecovery` 不再清零 activeTasks；`completeRecovery`、`beginReset` 等要求任务数为0。异常隔离后的旧任务只能由 `acknowledgeTaskTermination(oldFence)` 显式确认终止并递减计数；不可取消/未确认的任务使恢复保持 `TASK_DRAIN_PENDING`，不能完成。 |
| MODEL-003 | leaseId 改为 `UUID.randomUUID()`；协议维护已发出 UUID 集合并拒绝碰撞，commit 失败回滚集合。generation 继续 `Math.addExact` 溢出 fail-closed。 |
| MODEL-004 | 拆分 `lastHeartbeat` 与 `lastTaskActivity`；`beginTask` 只更新任务活动时间，不刷新健康心跳。`completeTask/acknowledgeTaskTermination` 更新任务活动时间。 |
| MODEL-005 | 时间为非负单调纳秒逻辑值（真实实现应取 `System.nanoTime` 域，墙上时间仅审计）；拒绝负时间、回退、负 timeout，用安全差值检测过期。 |
| MODEL-006 | `LeaseRecord` 增加 formatVersion；`recoverOnStartup` 先完整校验到独立表：格式版本、字段、时间、AVAILABLE 必须无 lease/无任务、非 AVAILABLE 必须有实例/lease/generation≥1、重复 dimensionKey/重复 leaseId 拒绝；任何校验失败毒化整个池（RECOVERY_SNAPSHOT_INVALID），不再后写覆盖。 |
| MODEL-007 | Journal 文档明确 durable append/fsync/尾部完整性契约，仅内存测试替身；新增 `LeaseJournalCodec` 做 magic/version/长度上限/CRC32/尾随字节完整性帧校验；仍不宣称真实文件持久化或断电安全。 |
| MODEL-008 | 原过期测试更名 `oldFenceIsRejectedAfterLeaseReuse`，并新增真实线程竞态/队列/T09–T18证据；文档明确模型只证明 fence 拒绝与同步边界，不证明真实旧世界对象已停止（生产还需 server-thread mailbox/取消确认）。 |

## 2. 自动测试（18/18 通过）

原 8 项继续覆盖：journal 写前顺序/仅 AVAILABLE 可分配、失败注入旧状态保持、完整生命周期与任务排空/代际拒绝、reset 失败/崩溃恢复幂等、RESETTING 中途崩溃不提前可用、**24 线程并发预约恰一成功并逐个 Future.get 检查异常**、过期旧 fence 重用被拒、非法 key/转换拒绝。

新增第二轮审查要求：

- `T09_mutationAuthorizationRaceWithRelease`：写入回调进入后阻塞；释放线程在另一个线程调用 beginRelease，因同一同步边界被阻塞直到 mutation 完成；随后新 mutation / 已过时 mutation 被拒且操作体不执行。
- `T10_recoveryCannotClearUndrainedTasks`：异常隔离保留 activeTasks=1；恢复 verify 返回 TASK_DRAIN_PENDING，complete 不通过，计数仍1；只有旧任务显式 acknowledge 后才归零、verify 并可完成恢复。
- `T11_leaseIdIsUniqueAcrossRetries`：同实例、同逻辑输入经过32次分配/归还复用，全部 leaseId 不同；写盘失败后无半成品。
- `T12_heartbeatDoesNotChangeOnTaskStart`：心跳更新到10后，任务在50启动不刷新 lastHeartbeat；基于心跳的过期在61触发 quarantine，任务时间单独保留，activeTasks仍1。
- `T13_clockRegressionAndOverflowFailClosed`：负时间、回退、负 timeout 拒绝；非负单调时间差无溢出；generation=Long.MAX_VALUE 恢复为 AVAILABLE 后 reserve 抛 ArithmeticException 且状态/代数不变。
- `T14_duplicateDimensionRecordsAreRejected`：重复维度毒化池并拒绝分配；未知 formatVersion2、带 lease 的脏 AVAILABLE 均 fail-closed。
- `T15_malformedJournalTailFailsClosed`：合法帧 roundtrip；截断尾、payload位翻转CRC失败、未知版本、短帧分别报稳定错误码；只证明帧校验不证明磁盘fsync。
- `T16_staleQueuedMutationRejectedAfterRelease`：任务已排队但尚未调用 write 时维度 RELEASING，队列执行时拒绝 NOT_ACTIVE，操作体未运行。
- `T17_concurrentRecoveryAndTaskCompletion`：恢复中并发确认旧任务终止与 verifyRecovery；verify 只能在计数归零后成功，竞争后清理验收/完成均一致。
- `T18_crashAfterJournalAppendBeforeMemoryCommit`：模拟 Journal 已写成功而进程在内存提交前崩溃；旧内存仍 AVAILABLE，重启从 journal 读到 RESERVED 并强制 quarantine，不自动分配。

## 3. 构建与边界

- `./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain` 本轮最终结果见下方证据摘要；生产模块与生产 JAR 不改。
- 证据摘要：[rfm010-lease-model-evidence.txt](evidence/rfm010-lease-model-evidence.txt)。

## 4. 仍不能由模型宣称的结论

- **不是 S1–S3 Minecraft 实机证据**：未启动 Dedicated Server、未创建/加载/卸载真实维度、未验证实体/爆炸/方块/传送/命令/传送门跨界。
- **不是生产持久化证明**：Journal 只是契约与内存替身；CRC 帧 codec 只证明单帧损坏检测，没有真实 file append/fsync/torn-tail 恢复/掉电/文件系统测试，无生产 FileJournal。
- **同步模型不是 MC 调度器**：executeMutation 在同一锁内调用短操作；真实世界修改必须投递到 Server thread 并协调 tick/取消/对象引用，不能把模型成功当实际旧任务已停。
- **不是完整形式化验证**：并发只测指定场景；未验证管理员跨维、真实心跳时钟漂移、多维度池耗尽、真实 reset/性能容量。
- ADR 仍 Request Changes；独立复审通过前 RFM-010 `Inconclusive / Blocked`，RFM-011/Phase3 保持冻结。后续须由独立审查确认本轮 P0/P1/DOC 修复，再批准真实 Dedicated Server Spike。
