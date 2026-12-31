# RFM-011 — Block Snapshot / Map Rollback Spike（实验层，2026-12-31）

- 分支 `spike/rfm-011-map-rollback`，基于生产 `fabric/rewrite` @ `30e43c9a`。仅本地隔离实验，不合并、不 push、不改正式 JAR。
- **结论：限定范围通过（Scoped Validated，仅单区域基础块回滚子集）；整体 RFM-011 风险未关闭。** 在真实 MC 26.4.1 Dedicated Server 中，320 区块单元的快照准确捕获方块状态与箱子物品 NBT；批量替换后只回写差异单元并复验 `changed=0`；重复 reset 幂等；快照跨正常停启从磁盘重载，摘要一致且可作为下一次回滚基线。此结果不覆盖任意区域、完整方块实体集合、流体/爆炸等所有世界副作用、实体/掉落物清理、重置中崩溃或阻塞时长，生产运行时尚不能宣称地图回滚安全。

## 1. 目标、范围与非目标

- 目标：验证“基线快照 → 差异检测 → 写回方块状态与方块实体数据 → 复验 → 幂等重复 → 持盘重启重载”的最小闭环是否在真实服务端成立。
- 实验范围固定：Overworld `[1600,100,1600]` 起，size `8x5x8`，覆盖 `x=1600..1607, y=100..104, z=1600..1607`，共 320 个方块坐标，全部位于 chunk `(100,100)`。
- 非目标：不是生产 `RollbackService`；不提供任意区域命令、不处理其他维度、不冻结世界 tick、不做实体/物品/经验/玩家状态回滚，不做逐 tick 预算调度、并发 Arena、版本迁移、自动备份轮换或重置中 WAL/断点续做。

## 2. 实现

| 组件 | 职责与关键约束 |
|---|---|
| `CellKey`, `RollbackRegion` | 纯 Java 坐标/闭区间区域；排序稳定；拒绝非正尺寸、反向角点、坐标溢出；`MAX_VOLUME=4096`，实验取320。 |
| `RollbackManifest` | 纯 Java：要求区域每个坐标恰有一个非空 payload；按 `TreeMap` 排序防御性复制并冻结；SHA-256 域分离串 `rims-rfm011-manifest-v1` 绑定 label、区域 min/size 与全部坐标+payload；`changedCells` 按坐标顺序返回差异并验证当前视图完整。 |
| `BlockStateCodec`, `CapturedBlock` | 实验专用 MC 绑定编码：状态为 `namespace:path[property=value,...]`（属性名排序），并带 `#be=none` 或方块实体 `saveWithFullMetadata(level.registryAccess())` 的 NBT 二进制 Base64；不可变捕获。非生产持久格式，不承诺跨 MC 版本兼容。 |
| `RollbackSnapshot` | 绑定不可变 manifest 与各坐标的 `BlockState`/块实体 NBT 副本；从磁盘恢复时重算 manifest 摘要，必须与文件摘要相等。 |
| `RollbackWorld` | 仅主线程 Overworld；capture 用 `getChunkNow` 拒绝未加载 chunk，逐格读取 `getBlockState`/`getBlockEntity`。reset 只处理当前差异：先以 flags `UPDATE_CLIENTS|UPDATE_KNOWN_SHAPE|UPDATE_SUPPRESS_DROPS|UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS` 清为 air，再设置基线状态；若有块实体则以 `TagValueInput.create(ProblemReporter.DISCARDING, registryAccess, tag)` 载入 `loadWithComponents`，`setChanged` 并 `sendBlockUpdated`。最后重新捕获，只要还有差异就报 `ROLLBACK_INCOMPLETE`。 |
| `RollbackSnapshotStore` | 文件 `world/rims-rfm011-baseline.nbt`（gzip NBT，version=1）。写临时文件→`FileChannel.force(true)`→用限额 16MiB 重新读取且与内存根标签全等→`ATOMIC_MOVE|REPLACE_EXISTING`。读回验证 version、区域、cell 数、重复坐标、状态与块实体解析，并重算摘要；不一致报错而非半应用。只保存一套基线，无 journal/备份。 |
| `RimsRollbackSpikeMod` | 仅 `/rimsrollback arm|status|diff|verify|reset`（控制台/op；处理函数检查 gamemaster 权限）。`verify` 捕获当前全部坐标重算差异；`reset` 成功后自动复验再记录日志。 |

## 3. 隔离服务端与基线

- 新目录 `_rfm011_spike_server_20261231`，仅 Fabric API `0.170.1+26.4.1` 与实验 JAR；新世界 seed2641/normal，Java25，`127.0.0.1:25580`，无玩家加入；用 `forceload add 1600 1600` 保持目标 chunk 加载。世界/实验 JAR 仅运行于隔离目录。
- 实验 JAR `rims-rfm011-spike-0.1.0-m0.jar`：**31,548 bytes，SHA-256 `a59578093a01b1062c8104dc2e4de63ada9f211c14bb00414b4c4a36e2d7dfb3`**。
- 用原版命令搭建基线：y=100 石头地板；其上包含橡木板、`oak_stairs[facing=east,half=top]`、玻璃、带 `facing=north` 的箱子、`birch_log[axis=x]`、`oak_slab[type=top]`、铁块、书架、白羊毛等，另放置红石灯/楼梯/不同轴原木；最终捕获的 lit/shape 以世界实际稳定状态为准，不假定 setblock 请求值等于最终值。
- 基线箱 `1604,101,1600` 经 `/item replace` 后数据为 `Items: [{count:5, Slot:0b, id:"minecraft:diamond"}]`。
- 区域外对照：`1599,100,1600` 金块、`1608,100,1600` 钻石块、区域上方 `1604,105,1600` 绿宝石块；它们不在快照范围。
- `rimsrollback arm` 输出：`label=arena-a region=[1600,100,1600] size=8x5x8 volume=320 digest=9718b32c62a6345a7425ae7fe176f7afdf102ae129c0a85281bf13de290d7fca persisted=true`；arm 后 `status/verify/diff` 为 `intact=true changed=0`。
- 基线文件 1,445 bytes，SHA-256 `477cfbbaf287752f3218f438440052d1a032f711435f2ba63bdc47156236feb7`；正常停服并第二次停服后均保持该摘要。

## 4. 实机首轮：批量改块、只改容器与幂等 reset

- 原始记录：[rfm011-live-reset.log](evidence/rfm011-live-reset.log)，161 行，12,749 bytes，SHA-256 `c8cacbe16d7c50a14b3e870b630d242a28fb1e87e5edeb6ab0beaa9a199c7753`。
- 第一阶段修改含：三层 `fill`（地板石→下界岩、内部空气洞、顶层加白羊毛）、`setblock` 改楼梯朝向/半砖、移除楼梯/铁块/书架、放玻璃板/红毛线等；箱子仅通过 `/item replace` 改为 slot0 金锭12 + slot1 绿宝石7，**方块状态仍是 chest 不变**。
- 修改后立即 `diff/verify`：`changed=140`（日志列出前12个 key 后 `...+128`），箱 NBT 为上述金锭+绿宝石。随后世界继续运行，约9秒后执行 reset：`changedBefore=118 restored=118 remaining=0 verified=true`。140→118 是两次采样之间世界仍在 tick、差异集合发生变化；本实验未在每次命令间冻结世界，也未插桩归因这22格变化，因此不得把140当作 reset 实际写回数。reset 的正确性断言是它针对执行当时的当前差异全部还原并复验成功。
- 紧接着 `verify/diff` 均为 `intact=true changed=0`；第二次 `reset` 为 `changedBefore=0 restored=0 remaining=0 verified=true`，证明幂等。
- reset 后 `data get block 1604 101 1600` 恢复为仅 diamond count5 slot0。原版 `execute if block` 检查：原点橡木板、`oak_stairs[facing=east,half=top]`、铁块、白羊毛、顶层空气、石头地板均 `Test passed`；区域外金块/钻石块/绿宝石块仍存在。该轮同时覆盖了方块状态变化与同状态箱子的 NBT 回写。

## 5. 正常重启后的持盘基线重载与定量重测

- 首轮后发送 `stop`，出口码 0、端口无监听；原始重启记录：[rfm011-restart-reload-reset.log](evidence/rfm011-restart-reload-reset.log)，108 行，8,501 bytes，SHA-256 `9ff82859b71fe3a4031ebbc660589ebc49cdccdff5887bcdc750c198dd4a7d85`。
- 新服务进程启动后，`status` 初始 `loaded=false persisted=true`（内存未加载但文件存在）；随后 `verify` 触发磁盘读取并按状态字符串重建 `BlockState`、按 NBT 重建块实体，输出原摘要 `9718…7fca intact=true changed=0`；再次 `status` 为 `restoredFromDisk=true`、同 label/region/volume/digest。
- 第二轮只在同一命令段内做可数修改：`1600,100,1600` 石→金块；移除 `1601,101,1600` 楼梯；`1604,103,1600` 白羊毛→红羊毛；在 `1600..1601,104,1600..1601` 加4格白羊毛；`1607,102,1600` 原木→铁块；箱子 slot0→金锭12、slot1→绿宝石7。
- 立即 `diff/verify`：`changed=9`，keys 为 `[1600,100,1600;1600,104,1600;1600,104,1601;1601,101,1600;1601,104,1600;1601,104,1601;1604,101,1600;1604,103,1600;1607,102,1600]`；其中 `1604,101,1600` 只发生箱子物品数据变化。
- `reset`：`changedBefore=9 restored=9 remaining=0 verified=true`；随后 `verify intact=true changed=0`；再次 `reset`：`changedBefore=0 restored=0 remaining=0 verified=true`。
- 回滚后箱数据重新为仅 diamond count5 slot0；`execute if block` 检查恢复石头、楼梯 east/top、白羊毛、顶层空气、桦木原木 axis=z 全部 `Test passed`。第二次停服出口码0、端口无监听、ops 仍 `[]`。

## 6. 自动测试与构建

- `RollbackManifestTest` 6/6 通过：区域边界/容量与溢出拒绝；缺格/越界/空 payload/非法 label 拒绝；防御复制与不可变；插入顺序不影响确定性摘要；label/坐标/payload 变化改变摘要；差异排序、恢复幂等及不完整当前视图拒绝；位置列表有序且不可变。
- 全量命令 `./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain`：exit 0，`BUILD SUCCESSFUL in 33s`；生产 92 项测试继续通过，RFM-011 6 项通过，0 失败/错误/跳过；RFM-006 OK 7 条声明边；打包验证通过。生产 JAR 重构建仍为 108,854 bytes、SHA-256 `22c39528781070731de0d835c8c21708c2da2f93e88240c40d8a64db1ce75285`；实验 JAR 重构建哈希仍为 `a595…dfb3`。
- 证据摘要见 [rfm011-evidence.txt](evidence/rfm011-evidence.txt)。仅本地分支，未推送、未远端 CI、未真实客户端观察视觉一致性。

## 7. 限制与生产条件

- **覆盖窄**：仅固定320格、单个已加载 Overworld chunk 组、命令驱动的有限方块/状态与一个箱子物品列表。未测告示牌、头颅、容器组件/锁、掉落表等待生成、漏斗/熔炉/刷怪笼/命令方块等领域块实体；未测水/岩浆流动、重力方块、火、作物生长、门/床/活塞多格联动、计划 tick、红石/邻居形状再稳定。reset 不主动发邻居更新，可能留下与基线不符的邻居推导状态或后续 tick 再变化。
- **世界仍可变**：首轮采样140与reset时118的差异已说明非冻结；若 reset 写回期间有并发玩家/实体/计划 tick 修改同一区域，本实现无锁、无屏障、无日志重放，不保证原子或线性一致，可能覆盖并发新改动或写到一半失败。
- **崩溃恢复不足**：基线文件写入有强制/读回/原子替换，但只有基线，无“重置进行中”journal、分块进度或幂等事务；reset 中途硬杀/断电可能留下部分已写回、部分未写回；再次 reset 可从文件重新收敛的范围未实机验证。未做掉电、`arm` 覆盖旧基线时崩溃、磁盘满/权限失败、损坏文件恢复或备份轮换。
- **实体不在范围**：爆炸/火等产生的掉落物、被移动或击杀的实体、粒子/光照客户端状态、玩家背包与经验不回收；方块实体仅验证箱 items，不能等同于完整地图回滚。
- **性能未测**：capture/diff 每次全区域读320格，reset 主线程同步清空+重建+全量复验，并带 `saveWithFullMetadata`/sendBlockUpdated。大区域或高并发会阻塞服务器 tick，未测耗时、内存、长期稳定性或分片预算。
- **生产建议**：把这些结论限定为“块状态+箱子 NBT 的基础快照写回可行”。生产实现仍需：任意区域/多维度校验、完整领域对象编解码与版本迁移、严格区域独占/世界静止或事件拦截、可恢复事务日志/幂等重放/备份、实体与掉落物清理策略、分 tick 预算与性能压测、崩溃/磁盘故障注入，以及真实客户端验证。整体 RFM-011 与后续 Phase3 门禁不因本 Spike 自动关闭。
