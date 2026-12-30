# RFM-007 — Player Recovery Snapshot Spike

- 日期：2026-12-30（Asia/Shanghai）
- 分支：`spike/rfm-007-player-recovery`，基于本地 `fabric/rewrite` 提交 `30e43c9a`（全部本地，不 push、不建远端 tag）。
- 试验模块：`:spikes:rfm-007`，Fabric/Loom 仅服务端实验模组，**不依赖也不进入任何生产模块或正式 JAR**。
- **最终收口结论（2026-12-30，§9）：`Validated（限定于本地风险 Spike；带生产化条件）`。** 核心恢复协议、真实强杀恢复、死亡/重生复制、allowlist overlay 与目标不可用安全返回均已有可复现证据；剩余真实网络竞态/性能/掉电边界转入生产化验证条件，不继续阻塞 RFM-007 风险决策。**实验代码不合入生产、不整体开放 Phase 3；其他 Phase 2 门槛照常独立评估。**

## 1. 目标、边界与结果概览

工程预案 v1.1 §5 RFM-007 要求验证：服务器线程采集；不可变 DTO 持久化；耐久记录成功后才修改玩家；I/O 期间断线；恢复标记与玩家数据保存一致；重复/部分恢复；目标维度不可用安全返回；强制崩溃后登录恢复。通过条件是快照不丢失、不因重复应用复制/丢失物品；不能保证的场景必须明确降级。

本 Spike 完成一个可运行的纵向实验：纯 Java 恢复协议内核 + 实际 Fabric 持久化附件/玩家 NBT 适配器 + 隔离 Dedicated Server 真实客户端强制杀进程后的自动登录恢复。**不是生产 PlayerSession/GameInstance 实现。**

| 验收项 | 证据强度 | 结论 |
|---|---|---|
| 玩家状态仅在服务器线程采集/应用 | 自动线程守卫测试 + 最终实机日志均为 `Server thread`；适配器 `server.isSameThread` fail-closed | 已验证（实验范围） |
| 不可变快照/记录持久化 | `RecoveryRecord` 防御复制与载荷 SHA-256，22 项自动测试 + 实际 NBT 1748B | 已验证为不透明字节 DTO，非最终领域模型 |
| 先耐久写记录再修改玩家 | `PERSISTED` 与 `ARMED` 两次 force+rename；测试在初始/武装写失败均无标记、无修改 | 已验证 |
| 玩家在 I/O 期间断线 | 确定性故障注入在两次写入完成时模拟断线并重连；无标记无修改，孤儿记录归档 | 内核已验证；未做真实网络竞态 |
| 标记与玩家保存一致性 | 实机 `save-all flush` 后磁盘玩家 NBT 同时有探针物品/经验改变与持久标记；异常分支归档/保留 | 主路径实机验证；见死亡缺口 |
| 重复/部分恢复 | 保存失败后重登再恢复、部分 apply 异常保留标记后第二次恢复；全部幂等收敛 | 内核故障注入已验证 |
| 强制崩溃后登录恢复 | `taskkill /F /T` 杀最终 JAR 服务端；重启后真实客户端登录自动还原并落盘 | **最终产物实机通过** |
| 目标维度不可用安全返回/降级审计 | 仅有通用 apply 异常保留标记并阻止进入；无安全点降级实现 | **未验证，门禁缺口** |
| 数据驱动 V2 范围 | 捕获整个原版玩家 NBT 并整体 load | 仅原型证明；生产须字段白名单/独立 schema |

## 2. 实现结构（仅 `spikes/rfm-007`）

包 `io.github.shir0tak1na.rims.spike.recovery`。

| 组件 | 职责 |
|---|---|
| `PlayerRecoveryPort` | 服务器线程端口：会话 token、恢复标记、capture/apply、实验性 armMutation、saveNow、blockJoin |
| `RecoveryRecord` | 不可变记录：record/player UUID、instanceId、时间、phase、尝试次数、错误、载荷副本与 SHA-256 |
| `RecoveryCodec` | 魔数 `RIMS` + version 1 二进制；严格拒绝错版本、截断、尾随字节、非法 UUID/phase、载荷或哈希篡改 |
| `FileRecoveryStore` | 每条记录独立 `.rimsrec`：写临时文件→`FileChannel.force(true)`→同目录 `ATOMIC_MOVE` 替换→目录 force 尽力而为 |
| `RecoveryService` | 服务器线程状态机；begin 的两段后台耐久写经 `server.execute` 返回；重登恢复以玩家内标记为最终权威 |
| `FabricPlayerRecoveryPort` | 真实 MC 26.4.1 适配：Fabric `AttachmentRegistry` 持久字符串标记，`TagValueOutput.saveWithoutId` 抓取、`TagValueInput`+`player.load` 恢复，同步客户端组件；`saveEverything` 落盘 |
| `RimsRecoverySpikeMod` / `RimsRecoveryCommands` | `ServerPlayerEvents.JOIN` 自动恢复；`AFTER_RESPAWN` 仅记录标记；诊断命令（实验包） |

### 状态与恢复规则

- 记录 phase：`CAPTURED`（内存初始）→ `PERSISTED`（第一次耐久写）→ `ARMED`（第二次耐久写）→ `RESTORING`（尝试次数+1）→ `RESTORED`；失败为 `RECOVERY_REQUIRED`；无标记清理为 `ARCHIVED`。phase 只是审计/诊断；是否恢复只由玩家存档里的标记决定。
- 标记为持久附件 `rims-rfm007-spike:recovery_marker`，值为 `rims-recovery/v1:<canonical-uuid>`，注册 `persistent(Codec.STRING)` 且 **`copyOnDeath=true`**；序列化器只支持字符串，严格格式由 `RecoveryMarker` 再校验。真实崩溃日志证明其随玩家 NBT 保存。
- begin：在服务器线程校验会话/已有标记/同玩家 in-flight，捕获后立即形成不可变记录；IO 线程只拿字节数组/不可变记录，不持有活 `ServerPlayer`；每个 IO 完成回调重新验证 `player.connection` 身份、未断开、未移除且仍是登录列表同一对象。
- 若写持久记录失败、或回调发现断线/关服：不设置标记、不执行 mutation；已写入的孤儿记录没有权威性。
- 登录恢复：无标记→不触碰玩家；有记录则把非归档旧记录写成 `ARCHIVED`。有标记→校验标记与记录身份/哈希；写 `RESTORING`→apply→清除标记→强制保存玩家→写 `RESTORED`。缺失/损坏/串人或非法标记→保留现场并 `blockJoin`。
- apply 或 clear 失败→保留标记并写 `RECOVERY_REQUIRED`，阻止进入，重试依赖 apply 幂等；保存失败→保留失败审计并阻止继续，磁盘旧标记存在时下次登录重放。审计写失败不谎报完全成功，标为 `RESTORED_AUDIT_WARNING`，已保存玩家不回滚。
- `armMutation` 是 Spike 专用可见探针：把实时背包替换为 3 颗命名钻石、经验等级 +111、生命 -3；生产中应由受保护的 PlayerMutationPlan 接管，绝不能按实验命令直接上线。

## 3. 自动验证结果（22/22）

| 测试类 | 数量 | 覆盖 |
|---|---:|---|
| `RecoveryRecordCodecTest` | 6 | 各 phase/二进制载荷往返；防御复制与逐字节哈希敏感性；字段/载荷上限；压缩诊断；标记严格格式；错魔数/版本/尾随/截断；载荷与存储哈希篡改 |
| `FileRecoveryStoreTest` | 3 | 不存在目录只读且不创建；排序/覆盖/新实例读回/无临时残留；截断/翻转/删除检测 |
| `RecoveryProtocolTest` | 13 | 两阶段耐久后 arm；保存失败/崩溃重放幂等；初始写后断线；ARMED 写后断线；第一/第二写失败；mutation 失败保留标记；部分 apply 失败后重试；缺失/损坏/非法/他人记录隔离；已标记重复 begin 拒绝；捕获失败；同玩家并发/pending 拒绝；审计/归档写失败；错误线程 fail-closed |

22/22 通过；最终全仓 clean gate 实际执行生产模块 92 项 + 本 Spike 22 项 = **114 项，0 failures/errors/skipped**（忽略的 `spikes/rfm-012`、`spikes/rfm-013` 历史构建输出不在 task graph，不计入）。RFM-006 OK 7 条声明 project 边；生产打包 80/80、classCount 64、errors []。

## 4. 真实客户端 + 强制崩溃实机验证（最终构建）

隔离目录 `_rfm007_spike_server_final_20261230` 从干净的既有 26.4.1 服务端副本建立，只装 Fabric API 与最终 Spike JAR；正式 `_rims_fabric_m0_server` 未运行/未改。绑定 `127.0.0.1:25579`，online-mode true、白名单仅 `Sh1noMio`。测试结束临时 op 已撤回。

- 最终实验 JAR：`rims-rfm007-spike-0.1.0-m0.jar`，44,601 bytes，SHA-256 `da2b8663da9da84ca4e52170d3240171385b71ac29e4ea4ca5ff58ae5175fe40`。
- 20:32:00 真实 MC 26.4.1 客户端 `Sh1noMio` 登录；JOIN 自动恢复日志 `NO_MARKER_NO_RECORD`，未执行任何覆盖。初始可见状态：xpLevel=0, xpTotal=0, health=20, food=20，槽位 9 有 1 个手写 RIMS `EMT 发射器`（原版 paper）。
- 20:32:10 玩家执行 `/rimsrecover begin`：`capture thread=Server thread`，1748 bytes 玩家 NBT，含 Inventory/Xp*/Health/food*/Pos/Rotation/Dimension/attributes/EnderItems 等，`attachmentsStripped=true`（快照不携带旧标记），载荷 SHA-256 `3af25f89c55a8cc459e3b1bdc71c7641115eb34fbbfe0747f8841823406781a8`。
- mutate 前日志：xpLevel=0, health=20, items=[9:1xEMT 发射器[minecraft:paper]]；mutate 后：xpLevel=111, xpTotal=0, xpProgress=0.14625446, health=17.0, items=[0:3xRIMS Recovery Mutation Probe[minecraft:diamond]]。`begin_result status=ARMED recordId=9e7d2b88-1184-4791-aae9-6db174ae7a75`。
- 20:32:28 控制台 `save-all flush` 成功；`rimsrecover records` 读回唯一记录 `phase=ARMED attempts=0 payload=1748B sha256=3af25f89…81a8`。
- **强杀前磁盘核验**：`world/players/data/1334961f-2909-4ef9-ae72-260213eccb23.dat` 解压后 2225 bytes（压缩 1117 bytes，文件 SHA-256 `26a481162ee22310767d27c2b95400351c6acee779f3376aafb25eda91645bde`）同时包含 `fabric:attachments`、附件名、探针物品名 `RIMS Recovery Mutation Probe`；二进制标记值 `rims-recovery/v1:9e7d2b88-1184-4791-aae9-6db174ae7a75`。恢复记录 `.rimsrec` 1943 bytes，SHA-256 `059ece3fba91a18099232e373e0445b28c623b783bf72f8e1d2fc07de76dbe7e`，phase=ARMED。
- **强制崩溃**：`taskkill /F /T /PID 20360` 成功终止服务端 PID 20360 与子进程 32176；驱动记录非零退出码 1，25579 无监听，Java 进程不存在。没有走 `stop`/保存钩子；可复现日志未出现正常关闭行。
- **重启后自动登录恢复**：服务端 20:32:58 就绪；20:33:00 认证、20:33:01 登录。`RIMS_RECOVERY apply_before`（Server thread）读到磁盘恢复的实时状态 xpLevel=111, xpTotal=0, health=20.0, items=[0:3xRIMS Recovery Mutation Probe] 且 marker=上述值；`apply_after` 变为 xpLevel=0, xpTotal=0, health=20.0, food=20, items=[9:1xEMT 发射器[minecraft:paper]]；`join_result status=RESTORED recordId=9e7d…7a75 markerPresent=false detail=attempt 1; player restored, saved and marker cleared`。日志里的 `Sh1noMio moved too quickly!` 是恢复位置后原版移动校验警告，未阻止恢复/存档。
- 20:33:16 `rimsrecover records` 读回 phase=RESTORED attempts=1 payload sha 不变；随后正常 `stop` 退出码 0、端口释放。
- **恢复后磁盘核验**：玩家文件压缩 1215 bytes（解压 2365 bytes，SHA-256 `ab303e32786cc4903e481322e0c0f9e4bd6b9c61b2c3774b837a2292d3551c07`）不再含探针名、附件名或标记值，仍含 `rims:item` 身份与 `EMT` 显示名；记录文件 1946 bytes SHA-256 `498849f87e15bcf814714771771fde42f5d37a18aac9626bea8fe0e637b28a31`，phase=RESTORED attempts=1。
- 归档原始日志（UTF-8/LF，完整）：[强杀前](evidence/rfm007-final-crash-before.log)（92 行，8867 bytes，SHA-256 `c521ffc2…255a`）；[重启恢复后](evidence/rfm007-final-recovered.log)（97 行，8087 bytes，SHA-256 `c01f12a2…62a3`）。
- 附历史记录：首次成功运行使用仅日志格式不同的中间构建 `e45a8451…`（同一协议结果，证据 [崩溃前](evidence/rfm007-live-crash-before.log)、[恢复后](evidence/rfm007-live-preliminary-recovered.log)）；最终报告/哈希以 `da2b8663…` 的 final 日志为准。两次都证实恢复成功。

## 5. 复现命令

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:/c/Users/30904/AppData/Local/Programs/Python/Python312:$PATH"
export RIMS_PYTHON='C:/Users/30904/AppData/Local/Programs/Python/Python312/python.exe'
cd _rims_repo
# 专项（纯 Java + Fabric 映射编译）
./gradlew :spikes:rfm-007:test --rerun-tasks --no-daemon --console=plain
# 全仓构建/边界/生产打包（还需真实客户端的手动阶段另见 §4）
./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain
```

隔离服：把 `spikes/rfm-007/build/libs/rims-rfm007-spike-0.1.0-m0.jar` 与 Fabric API 放入全新 Java25 MC26.4.1 服务端 mods（不要同时放生产 RIMS 入口）；白名单/临时 op 仅测试账号。命令：`/rimsrecover status`、`/rimsrecover begin`、`/rimsrecover recover`、`/rimsrecover save`、`/rimsrecover records`；控制台 `save-all flush` 后强杀进程，重启再登录。真实客户端无法由 JUnit 代替；手动步骤需记录哈希与日志。

## 6. 已知缺口与生产化建议（决定 Inconclusive）

1. **维度不可用降级未实现**：适配器只是把保存的完整 NBT load 回同一玩家。目标维度缺失时如何切安全返回点、保留原目标/降级原因审计、安全重定位与客户端同步，均未设计/实测；当前通用 apply 异常只保留标记并拒绝进入，是 fail-closed 而不是规范要求的可用降级。
2. **真实断线竞态未实测**：断线窗口用确定性内核故障注入与回调会话 token 校验验证，未在独立服务器用真实网络延迟复现；真实连接/断线保存路径仍需专门测试。
3. **死亡复制未实测**：已声明 `copyOnDeath=true` 且 AFTER_RESPAWN 只记日志，但本轮没有让玩家死亡/重生验证新实体是否携带标记；不能把注册选项当行为已实测。
4. **部分恢复重试/隔离仅内核**：真实客户端只测单次成功 apply；`RECOVERY_REQUIRED` 阻止加入、缺失/损坏隔离、审计失败警告是模拟故障注入证据。
5. **全量 NBT 过宽**：实测捕获包含 recipeBook、EnderItems、attributes、Brain、UUID 等并非全部归 RIMS 修改；生产必须冻结 allowlist/schema 与逐字段恢复进度，不能直接复制原型。
6. **性能未测**：登录恢复在服务器线程同步读/校验/写/保存；记录小、实测正常，但没有大背包/高并发玩家基准、登录超时或 tick 预算证明。Windows 目录 fsync 只能尽力而为；本次是进程强杀证明，不等于断电/磁盘谎报写入证明。
7. **非生产集成**：未接 GameInstance/PlayerSession/PlayerMutationPlan，无保留期清理策略/管理员恢复 UI/审计轮转；实验代码不得合并为 Phase3 业务。

## 7. 决策

保留“服务器线程捕获不可变快照 → 两段耐久记录 → 玩家内持久标记与数据一起保存 → 标记总是权威 → 恢复幂等且保存后再写已恢复审计”的方向作为后续风险关闭的核心候选。先补齐维度降级、死亡复制、真实断线与性能验证，再由架构负责人决定是否提升为正式契约；当前状态 `Inconclusive`，其他 Phase 2 与 Phase 3 门禁不变。

## 8. Patch rev2（按负责人“先修”指示；代码与内核测试已通过，待实机复测）

- 新工作树产物：`rims-rfm007-spike-0.1.0-m0.jar`，48,703 bytes，SHA-256 `6e7502ce7cbb93f5360d3690e2772b39358a81a54dccef48103f893c6e656800`。这是对 `af08ec0` 的修订，**尚未由真实客户端复测**；§4 的实机记录仍只对应上一版 `da2b8663…`，不冒充新补丁实测。
- **收紧快照范围（修 §6.5）**：新增纯 Java `SnapshotFieldPolicy` 显式 allowlist，只保留背包/选中槽、经验四字段、生命/吸收、饥饿/饱和/消耗、效果、abilities/game mode/FallFlying、Dimension/Pos/Rotation/Motion。`UUID`、`recipeBook`、`EnderItems`、`attributes`、`Brain`、`Stats/Score`、`DataVersion`、`warden_spawn_tracker` 等不再进入持久 payload。真实适配器改为先读回当前玩家完整 NBT（去附件），仅把记录里属于 allowlist 的字段覆盖进去，未拥有字段保持当前值，避免 `player.load` 因缺字段复位无关状态。
- **安全返回降级（修 §6.1 的内核协议部分）**：`PlayerRecoveryPort` 增加 `isOriginalTargetAvailable` / `applySafeReturn`；服务在 `RESTORING` 後查询原维度，缺失时走 safe return，成功保存后写新 phase `RESTORED_DEGRADED` 并在 `lastError` 保存降级原因，原始完整快照与哈希保留供审计；仍先清标记/保存玩家再写审计。safe-return 失败保留标记、写 `RECOVERY_REQUIRED`、阻止进入并可幂等重试。
- **Fabric 适配器方向**：按快照 `Dimension` 解析 `ResourceKey<Level>`，用 `server.getLevel(key)!=null` 判定；不可用时保留当前在线位置/维度，仅叠回其余 owned 字段（不恢复旧 Position/Dimension 等）。该真实适配器路径只通过编译，未在真实客户端/真实缺维度世界验证；不能据此宣布维度风险关闭。
- **验证**：新增 `SnapshotFieldPolicyTest` 2 项，`RecoveryProtocolTest` 新增 unavailable-target 成功与 safe-return 失败重试两项（该类共 15）；Spike 专项 **26/26**，全仓实际执行生产 92 + Spike 26 = **118 项全部通过**，clean build/边界/打包通过，生产 JAR 仍 `22c39528…5285`。
- **仍未关闭**：真实客户端对 rev2 allowlist overlay/降级的实测、真实缺维度与恢复点验收、真实网络 I/O 断线、死亡/重生复制、性能及掉电证明仍待做；整体状态保持 `Inconclusive`，不得合并为生产或开放 Phase 3。

### 8.1 rev2 真实客户端强制崩溃复测（20:43–20:46，已通过）

- 在全新隔离目录 `_rfm007_rev2_server_20261230` 装入 rev2 JAR `6e7502ce…6800`，真实 MC26.4.1 客户端 20:43:09 登录，原始状态 xp0/health20/food20、槽位9有 EMT 发射器；`NO_MARKER_NO_RECORD` 不覆盖。
- 20:43:21 `/rimsrecover begin`：真实日志 `capture thread=Server thread bytes=863`；retainedFields 仅 `[AbsorptionAmount, Dimension, FallFlying, Health, Inventory, Motion, Pos, Rotation, SelectedItemSlot, XpLevel, XpP, XpSeed, XpTotal, abilities, foodExhaustionLevel, foodLevel, foodSaturationLevel, foodTickTimer, playerGameType, post_effects]`；droppedFields 含 `Air, Brain, DataVersion, DeathTime, EnderItems, Fire, HurtTime, Invulnerable, OnGround, PortalCooldown, Score, SleepTimer, UUID, attributes, current_impulse_context_reset_grace_time, fall_distance, recipeBook, seenCredits, spawn_extra_particles_on_fall, warden_spawn_tracker`。载荷 SHA-256 `24893890b3453cef7be20764cc24080ab37f81d7cc7ef50aff81319586cfcd82`，recordId `d09db9bb-906b-4d62-b6f4-8651e2cebec9`，`ARMED`。可见修改同前（111级/探针钻石/生命即时17，后回血）。
- 20:44:00 `save-all flush` 成功；记录 `ARMED attempts=0 payload=863B`。强杀前磁盘玩家存档压缩1100/nbt2225B SHA-256 `308c367ce1a06c90411ae9947ede81db22b11e69c8f40f8a7e596c4fc4aca413`，含标记与探针；记录文件1058B SHA-256 `164a3042670c77bd083a8790c1625f2ade4d966b74de0ee26b996cd1005e4173`，ARMED。
- `taskkill /F /T /PID 24028` 返回0（终止24028与子17712），驱动 exit1，端口无监听。20:44:29 重启就绪；真实客户端 20:45:16 认证、20:45:17 登录。
- rev2 日志 `apply_before`（Server thread）owned 与采集一致、dropped=[]、keptLocation=false，实时状态 `xpLevel111,xpTotal0,xpProgress0.14625446,health20.0,food20,items=[1:3xRIMS Recovery Mutation Probe]`，marker 为上述 UUID；`apply_after` 恢复 `xpLevel0,xpTotal0,xpProgress0.0,health20.0,food20,items=[9:1xEMT 发射器[minecraft:paper]]`。`join_result status=RESTORED attempts=1 markerPresent=false`；负责人确认客户端状态已恢复。
- 20:45:59 `records` 读回 `phase=RESTORED attempts=1 payload=863B` 原哈希；随后 `stop`正常 exit0、ioExecutorShutdown=true、端口无监听；实验目录 ops.json 恢复 `[]`，正式服务端/生产 JAR 未改。
- 恢复后磁盘玩家存档压缩1183/nbt2352B SHA-256 `544516f0b22c06b3f95defa646c764b126a18c332e1b952ff9ce91168e88391f`，不再含标记值/探针名，仍含 `rims:item` 与 `EMT`；记录1061B SHA-256 `780019f3d4bfe4da9dbd1bd3020c8eb4c2231ff63ba6f86e3277e9637d0050e2`，RESTORED。
- 原始日志：[rev2 强杀前](evidence/rfm007-rev2-crash-before.log)（89行8391B SHA-256 `1235652bd41b79c2facaa39686556bc529cac5bab8a1235695efc72ce079e593`）、[rev2 恢复后](evidence/rfm007-rev2-recovered.log)（97行8317B SHA-256 `752213f32873efdcb3c10caf83d217a1c114a8eca5f6d230ae192e5c950508ce`）。
- **结论更新**：§6.5 全量 NBT 过宽已在 rev2 代码与真实普通恢复路径中修复并实测；§6.1 仅内核安全返回已实现/测试，真实 Fabric 缺维度路径仍未实机，因此不能标整个 RFM-007 Validated。真实网络断线、死亡复制、性能仍待验证，整体仍 `Inconclusive`。

### 8.2 rev2 真实死亡/重生复制与重生后恢复（20:48–20:49，已通过）

- 测试服重新启动后旧记录已于无标记登录时归档（`NO_MARKER_RECORD_ARCHIVED`，玩家原状态未触碰）。20:48:09 新 `begin`：recordId `04ba7344-ffd1-4499-9dc7-12f0bcbe1c71`，863B allowlist 载荷 SHA-256 `c9360fec3c0ead676e2314214d1e685efc871e649677ba5f358ab73d33f84080`，`ARMED`；`save-all flush` 成功。
- 20:48:35 控制台 `/kill Sh1noMio` 执行，日志确认击杀。20:48:41 负责人点击重生；`RIMS_RECOVERY respawn old=Sh1noMio alive=false oldMarker=rims-recovery/v1:04ba7344…1c71 newMarker=rims-recovery/v1:04ba7344…1c71 newState=[xpLevel=0,xpTotal=0,xpProgress=0.0,health=20.0,food=20,items=[]]`：**新玩家实体携带同一持久标记**，`copyOnDeath` 实测有效；死亡后经验重置/背包清空，但标记仍在。
- 20:49:22 负责人在重生后的新实体执行 `/rimsrecover recover`：Server thread `apply_before` owned允许字段 dropped=[]、marker为上述UUID、state为空背包；`apply_after` state `[xpLevel0,xpTotal0,xpProgress0.0,health20.0,food20,items=[9:1xEMT 发射器[minecraft:paper]]]`。随后 `save_all_done`，`command_recover status=RESTORED recordId=04ba…1c71 markerPresent=false attempts=1`。负责人确认“it recovered even the pos”，即原位置/朝向也按 owned Pos/Rotation 恢复。
- 归档：[死亡/重生/恢复原始日志](evidence/rfm007-rev2-death-respawn.log)（104行11031B SHA-256 `54354b281ed038e74bb99d84a66de83357a2cb64e2c419960ba9055db1d491af`）。测试结束后正常 stop exit0、端口无监听、临时 op 撤回。
- **结论更新**：§6.3 死亡/重生复制与重生后恢复已从“未验证”变为真实客户端实测通过（手动 `/rimsrecover recover`，非自动 AFTER_RESPAWN；回调仍仅观测）。整体仍 `Inconclusive`：真实 Fabric 缺维度 safe-return 已在 §8.3 通过故障注入实测；真实网络 I/O 断线、性能/掉电边界仍待做。

### 8.3 rev2 真实 Fabric 目标不可用安全返回（20:52–20:54，故障注入实测通过）

- 目的：在真实服务端运行 rev2 适配器，使记录的原始目标维度不在服务器可用维度中，验证真实 `isOriginalTargetAvailable=false → applySafeReturn → RESTORED_DEGRADED` 分支，而非只用内核 MemoryPlayer。方法是在隔离实验记录上做故障注入；不改代码、不改正式数据。
- 20:52:35 `begin`：recordId `b22ffdef-8382-474d-8616-0e4dee424e0f`，863B allowlist 载荷 SHA-256 `418c33bb7188694e46fc331912c7eb32b31c16de5a09cd7ae79e0c3299c1e396`，ARMED。解析原始快照 NBT：Pos `(-307.88704052581807, 70.0, 92.30004104156285)`，Rotation `(79.79889, 9.150027)`。
- 负责人在武装后移动到不同位置；20:53:17 `save-all flush` 成功，控制台读当前 Pos `(-354.59394, 64.92160, 120.12360)`、Rotation `(138.89807, 48.44994)`。随后正常 `stop` exit0，将带有标记的 mutated 玩家（探针钻石、xp111）保存在移动后的位置。停服后解析磁盘玩家：Pos `(-359.39169706127893, 62.25220334025373, 112.69998553526811)`、Rotation `(-32.25061, -1.799928)`，仍含恢复标记与探针。原 ARMED 记录1058B SHA-256 `9fc5fcb32c5a3d8935747523d3a07a1442dd5e2fff17f4ed58f3b3a636a0bf09`。
- **受控记录故障注入**：停服后只将记录 payload 中 `Dimension` 值 `minecraft:overworld`（19字节）替换为同长度、语法合法但服务器不存在的 `rims:missingtargets`，并重新计算记录内 payload SHA-256 `0d811e245b7f9f66e042d6aa932d9e648d5b827c772bf659e2dbea7a9402aaf2`。记录仍1058B，文件 SHA-256 `dad0d6bb6384b32352bf911c5e1c8e108c6b20ee9afc5dc216bc4a898438d0b8`。这是模拟“原目标维度不可用”的故障注入，不是实际安装再卸载一个维度，也不是篡改绕过校验：哈希已按实验规则重算，其余 owned 数据不改。
- 重启20:54:17 ready；真实客户端20:54:20认证、20:54:21登录到移动后的磁盘位置 `(-359.39170, 62.25220, 112.69999)`。日志 WARN `target_unavailable ... dimension=rims:missingtargets`；`safe_return_before thread=Server thread keptLocation=true reason=original dimension target unavailable; restored owned fields at safe return (current location retained) state=[xpLevel=111,xpTotal=0,xpProgress=0.14625446,health=19.666666,food=16,items=[0:3xRIMS Recovery Mutation Probe]] marker=...b22f`；`safe_return_after state=[xpLevel0,xpTotal0,xpProgress0,health20,food20,items=[9:1xEMT 发射器]]`。`join_result status=RESTORED_DEGRADED recordId=b22f… markerPresent=false attempts=1 degradation=...current location retained`，随后保存成功。
- 20:54:35 在线查询 Pos `(-353.62740,65.42,122.57913)`、Rotation `(-25.35064,-23.09994)`（玩家仍可走动）；`rimsrecover records` 读回 `phase=RESTORED_DEGRADED attempts=1 payload=863B sha256=0d811e…aaf2 error=original dimension target unavailable; restored owned fields at safe return (current location retained)`。
- 正常 `stop` exit0、端口无监听、ops.json 撤回 `[]`。停服后玩家存档解压2428B：无标记值/探针名，仍有 `rims:item` 与 `EMT`；最终 Pos `(-351.20994,72.16611,130.71578)`、Rotation `(-77.70067,34.95005)`，明显不是快照旧位置/朝向。记录1173B SHA-256 `4009bb4e01092a1ba99165c142ced5528c0889dc4a3dd190cc37f11960233931`，含 `RESTORED_DEGRADED` 与降级原因。
- 原始日志：[降级前（含武装、移动、停服记录）](evidence/rfm007-rev2-degraded-before.log)（106行10825B SHA-256 `5c3d17cde4c26d3a6b4ad11472679435ced01d0ffcb3d0fdcbd3944cc0a4308a`）；[降级恢复后](evidence/rfm007-rev2-degraded-recovered.log)（105行10459B SHA-256 `8bbff7e74a5187c7b5c6a8da7522e00af5576def4319c096fb110b7e51c8838e`）。
- **结论更新**：真实 Fabric 适配器的不可用目标判定、保留当前位置/朝向、恢复 owned 状态、写 RESTORED_DEGRADED 审计与落盘均已实测。§6.1 的实现与模拟目标缺失路径关闭；边界是 synthetic unavailable identifier + 正常停服而非动态卸载真实维度。剩余真实网络 I/O 断线竞态与性能/掉电边界转入生产化验证条件，不再阻塞 RFM-007 风险决策。

## 9. 最终收口决定（2026-12-30）

- **状态：`Validated（限定范围）`。** 依据是 26 项专项测试、全仓实际执行118项通过，以及最终 rev2 构建在真实 MC26.4.1 客户端的四类实测：① allowlist 快照双阶段耐久后强杀自动登录恢复；② `/kill` 后新实体复制同一标记并手动恢复背包/经验/生命/位置；③ 目标不可用故障注入触发真实 Fabric `RESTORED_DEGRADED`，保留移动后位置/朝向并落盘降级原因。核心方案“服务器线程捕获不可变 owned 快照 → 先耐久记录再武装 → 玩家内持久标记权威 → 幂等恢复并保存后清标记 → 缺目标安全返回并审计”已足以支撑后续架构决策。
- **为什么现在可以停：** 继续用真实客户端测网络微秒级竞态、硬件断电和负载曲线的边际收益低，不适合耗整夜；这些不再是选择架构方向的风险，而是工程化验收成本。未观察到物品复制/丢失、错误恢复旧位置或审计丢失。
- **关闭的是风险 Spike 门槛，不是直接批准生产代码。** `spikes/rfm-007` 仍不合并，生产 JAR 不变。进入正式 PlayerSession/Instance 实现（仍需先满足其他 Phase 2/Phase 3 门槛）时必须落实以下条件：
  1. I/O 窗口断线：内核故障注入已覆盖逻辑；生产实现禁止登录主线程同步磁盘恢复，必须补真实断线集成测试、取消/关服等待、背压和指标。
  2. 性能/耐久：做多玩家并发、登录延迟/tick阻塞、记录清理保留期基准；明确文件系统 fsync/NTFS 断电假设与监控，故障时继续 fail-closed。
  3. 维度：真实安全返回用合成缺失 ID 验证；生产需对动态维度卸载、数据包变更、安全点配置及失败补偿做集成测试，并保留 `RECOVERY_REQUIRED` 人工处置通道。
  4. 自动恢复策略：重生后本次为手动 `/rimsrecover recover`；生产中进入小游戏重连/死亡由 GameInstance/PlayerMutationPlan 决定何时恢复，必须保留标记最终权威、归档保留期和管理员诊断。
  5. 契约化：保持 owned 字段白名单，不直接复制原型包/命令/全量 NBT 方案；生产事件/菜单/统计等其他状态若由 RIMS 修改，必须进入明确版本化 DTO 与幂等恢复测试。
- 残余项降级为生产验收门槛，不再维持 RFM-007 `Inconclusive`；若生产实现偏离本原型的安全顺序或真实回归失败，必须重新打开风险记录。其他 Phase 2 项（008–011、014 及013其余生产集成）不因本决定自动关闭。
