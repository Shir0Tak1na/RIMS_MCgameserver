# RFM-014 — Mapping / Threading / Incremental Preparation Spike（实验层，2026-12-31）

- 分支 `spike/rfm-014-mapping-threading`，基于 `fabric/rewrite` @ `c967ad26`；仅隔离实验，不合并、不改变生产代码、不开放 Phase 3。
- **报告自评：Scoped Validated（限定实验范围，待独立复核）。** 在真实 MC 26.4.1 / Java 25 Dedicated Server 上，工作线程完成模板文件读取与校验、结果经 `server.execute` 回到 Server thread、世界写入按每 tick 预算推进，取消、注入失败与停服清理均有证据。此报告不代替独立复核或 GitHub Issue 关闭；生产生命周期接线、性能基准与故障矩阵仍是后续生产条件。

## 1. 目标与实验范围

对应 [v3.2 状态矩阵](../governance/RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md) RFM-014 清单：mappings 一致、世界对象仅服务器线程修改、I/O 与纯计算/世界线程分离、异步 callback 回主线程、PreparationTask 可取消、停服终止清理、按 tick 预算推进、取消/失败清理、Dedicated Server 可复现。

- 新增独立模块 `spikes/rfm-014`，不依赖任何生产项目；无生产 lifecycle API、无 GameInstance、无自动开始游戏。
- 纯 Java：`TickBudgetPreparation`（READY/RUNNING/COMPLETED/CANCELLED/FAILED 状态机、`advanceOneTick` 至多应用预算、注入失败在应用该单元前停止、终态幂等）与 `ThreadAffinityGuard`（记录检查/违规次数，非所有者线程抛 `THREAD_AFFINITY_VIOLATION`）。
- Fabric 适配：`RimsPreparationSpikeMod`。Server thread 捕获 `ThreadAffinityGuard` 并建立单线程 `RIMS014-Worker-1`。命令只创建不可变 `List<String>` 方块 ID 计划；worker 读取模板、校验格式并计算 SHA-256，不注册方块、不访问世界；完成结果只通过 `server.execute` 投递。Server thread 的结束 tick 回调分批解析已注册方块并 `ServerLevel.setBlock`，写入前验证 `getChunkNow(x>>4,z>>4) != null`。回调、tick、写块均要求 owner thread。
- 固定测试区域：Overworld chunk `(0,0)` 的 `x=0..15,z=0..3,y=100`（256 单元上限时 z=0..15）；模板 `world/rims-rfm014-template.txt` 256 行、5,408 bytes、SHA-256 `343427a74e816840224755cf432ed57e480c2756c3ba99afaf21edf49ba35966`。模板是普通 UTF-8 方块 ID 文本，不含世界对象。

## 2. 实验产物与环境

- 实验 JAR `rims-rfm014-spike-0.1.0-m0.jar`：**19,809 bytes，SHA-256 `7f4911aa03819d6d78501697705676cf699b0086db940207bdf0e781dd0dbb73`**；全量 clean build 重构建摘要一致。
- 隔离服 `_rfm014_spike_server_final_20261231`，Fabric API `0.170.1+26.4.1`，Loader `0.20.1`，MC `26.4.1`，Java `25.0.5.1+2-LTS`，绑定 `127.0.0.1:25581`，`pause-when-empty-seconds=0`，无玩家；先发原版 `forceload add 0 0`（日志 `Marked chunk [0, 0] ... force loaded`），确认 `fill ... air` 返回 `No blocks were filled` 后运行。
- 原始控制台：[rfm014-live-console.log](evidence/rfm014-live-console.log)，**268 行，31,928 bytes，SHA-256 `8085f864ca31d26b9b1b456fcea3a151912707472473cd3a78c8291243bc03ac`**（含启动/停止及测试控制噪声）。机器可读事件子集：[rfm014-events.log](evidence/rfm014-events.log)，仅保留含 `RIMS014` 的164行，25,338 bytes，SHA-256 `51abce55db6c8986234426a8db2d096afc18939f7876a9142c36f6d51772df31`；报告如下。
- 启动日志：`RIMS014 runtime_started thread=Server thread java=25.0.5.1+2-LTS mappingNamespace=official mcClass=net.minecraft.resources.Identifier stoneId=minecraft:stone executorThread=RIMS014-Worker-1`。

## 3. 实机结果

| 场景 | 关键日志/结果 | 判定 |
|---|---|---|
| 正常异步 + 预算3 | run=1 `units=64 budget=3`：worker `io_complete thread=RIMS014-Worker-1 serverThread=false bytes=5408 lines=64 checksum=3434…5966` → `callback_posted` → Server thread `callback_on_server ... serverThread=true guardChecks=3`；随后 `run_completed state=COMPLETED applied=64/64 ticks=22 maxAppliedPerTick=3 changedCalls=64 guardChecks=89 guardViolations=0`。原版 `execute if block` 对 `(0,100,0)=stone`、`(1,100,0)=bricks`、`(15,100,3)=iron_block` 均 `Test passed`。 | 通过 |
| 注入失败 + 部分真实写入 | 清空64格后 run=3 `fail 32 4 10`：tick1应用4、tick2应用4、tick3应用2后 `run_failed state=FAILED applied=10/32 ticks=3 code=INJECTED_FAILURE_AT_UNIT_10 changedCalls=10`；`cleanup reason=injected_failure ... futureDone=true pendingRefs=0 released=activeReference,plan,futureHandle`。原版检查 `(9,100,0)=bricks` 通过，而本应下一格的 `(10,100,0)=glass` 未写入（失败测试输出 Test failed），随后 `status active=none`。 | 通过 |
| tick 中取消 | run=4 `start 128 1` 后发 `cancel`：`cancel_requested run=4 accepted=true state=CANCELLED applied=44/128 planReady=true workerDone=true`，`cleanup reason=cancelled ... applied=44/128 ticks=44 maxAppliedPerTick=1 changedCalls=44 futureDone=true pendingRefs=0`。之后两次 `status active=none`，日志不再出现 run4 tick。 | 通过 |
| worker I/O 中取消 | run=5 `slow 32 2 1500` 后取消：`cancel_requested run=5 ... state=CANCELLED applied=0/32 planReady=false workerDone=true`，`cleanup ... ticks=0 changedCalls=0 futureDone=true pendingRefs=0`；随后 worker `worker_interrupted run=5 thread=RIMS014-Worker-1 cancelled=true`。没有 callback_on_server、没有 tick_progress、没有世界写入，后续 status `active=none`。 | 通过 |
| 停服取消与 executor 清理 | run=6 `start 256 1` 推进到 tick28 时发送原版 `stop`：先 `server_stopping run=6 state=CANCELLED applied=28/256 planReady=true`，再 `cleanup run=6 reason=server_stopping ... ticks=28 ... pendingRefs=0`，`executor_stopped terminated=true active=false thread=Server thread guardChecks=280 guardViolations=0`；服务端保存世界后 exit0，端口无监听，ops `[]`。 | 通过 |

- 备注：原始日志 run=2 是首次失败演示前未清空而所有 setBlock 返回 false 的预备运行（changedCalls=0），随后 run=3 在清空后复测真实部分写入；原始日志末尾控制文件字符损坏产生的少量原版 `Unknown or incomplete command` 回复属于测试驱动噪声，已修复控制流，不涉及模组命令或状态。RIMS014 事件子集不含这些非 RIMS 行。

## 4. 自动测试与构建

- `TickBudgetPreparationTest` **7/7 通过**：构造参数拒绝；预算3推进10单元为3+3+3+1且终态幂等；READY/中途取消立即停止；注入失败在单元前停止并保留已应用计数；失败恰在预算边界时下一 tick 0 应用转 FAILED；外部失败无进展；预算大于总数；`ThreadAffinityGuard` 所有者通过、后台线程调用抛违规且 checks/violations 计数正确。
- 全量命令 `./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain`：exit 0，`BUILD SUCCESSFUL in 40s`；生产92项 + RFM-014纯 Java 7项全部通过，0失败/错误；RFM-006 OK 7条声明边；打包门禁通过。生产 JAR 仍 108,854 bytes、SHA-256 `22c39528781070731de0d835c8c21708c2da2f93e88240c40d8a64db1ce75285`；实验 JAR 重构建同摘要。

## 5. 限制、结论与生产条件

- **mappings：限定成立。** 生产 rims-api/services/core 与隔离 spike 在同一 Loom official namespace/JDK25 构建并运行；运行日志实际加载 `net.minecraft.resources.Identifier` 与 `minecraft:stone`。未做其他映射集迁移、字节码级 Yarn 残留扫描或第三方模组兼容性。
- **线程：限定于本 Spike 自有路径。** 所有命令入口、异步回调、server tick、实际 setBlock 都由 guard 断言在捕获的 Server thread；纯 Java 负向测试证明 guard 能抓住其他线程。guardChecks280 guardViolations0 是自身插桩记录，不是对原版服务器或任意第三方模组内部线程安全的证明，也没有运行时强制隔离其他调用者。
- **取消/失败/停服：** 已测 tick 中取消、worker 延时中取消、注入失败和停服；未覆盖真实磁盘读进行到一半的取消时序、文件缺失/权限拒绝/损坏模板、worker 异常/OOM/永久挂起、executor 拒绝或 callback 已排队后取消的竞态、同 JVM 重启。`awaitTermination(3s)` 仅验证本次终止成功，不是最坏时限保证。
- **性能未定：** 32/64/256 个固定写块操作极轻，日志仅证明算法每 tick 不超过声明预算及实际批次数；没有测量墙钟耗时、MSPT 尾延迟、I/O 背压、多任务队列、真实地图生成/区块加载卸载或长期运行。worker 是单线程 daemon executor，不是生产线程池或生命周期服务。
- **计划非生产地图准备：** 只读取 5KB 文本并按固定坐标写普通方块；无 chunk ticket、无结构/实体/光照/装备/战利品/回滚集成，也不实现 RFM-015/017/020/023 的生产实现。v3.2 要求的 I/O 与纯计算线程分离以同一 worker 演示，未分别建两个线程池。
- **生产归属建议：** 线程约束与异步边界用于 RFM-017 reload/lifecycle 调度；GameInstance 初始化固定版本与准备编排属于 RFM-016/后续生产；真实数据读取/校验/限额属于 RFM-026；分 tick 预算与取消的长期稳定性纳入生产生命周期基准。独立审查应判定本报告是否已回答 RFM-014 核心架构问题；在此之前不宣称正式通过，Phase 3 继续 CLOSED。
