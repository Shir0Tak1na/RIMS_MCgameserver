# RFM-010 — Arena Spatial Ownership Spike（第一层进行中）

- 日期：2026-12-30；分支 `spike/rfm-010-arena-ownership`，基于 `fabric/rewrite` @ `30e43c9a`；仅本地，不 push、不合并。
- 模块 `:spikes:rfm-010` 是纯 Java library + JUnit，无生产依赖、不进入正式 JAR。
- **当前结论：`Inconclusive`（仅第一层纯 Java 空间归属内核已验证；真实 ChunkTicket、实体边界传播、爆炸/弹射物归属、区块卸载与重启尚未验证，因此不关闭 RFM-010，RFM-011 也不因此解锁）。**

## 1. 已实现第一层

| 类 | 职责 |
|---|---|
| `DimensionKey` / `ArenaId` | 不可变命名空间 ID，独立于活 Minecraft 对象 |
| `ArenaBounds` | 带维度的半开区间 `[min,max)`；`ofInclusive` 把包含式最大角加一（溢出拒绝）；精确 `containsBlock/containsPoint/overlaps` |
| `ChunkCoordinate` | block→chunk 使用 `Math.floorDiv(...,16)`：-1/-16→chunk -1，-17→chunk -2 |
| `ArenaClaim` | `ArenaId + ownerInstanceId + bounds` 不可变归属声明；owner 仅是字符串，不是存活实例证明 |
| `ArenaOwnershipIndex` | synchronized 内存空间索引；同维度重叠拒绝、跨维度独立、点/区域查询、幂等 release；尚无持久化/租约/ChunkTicket |
| `ArenaConflictException` | 稳定拒绝码 `DUPLICATE_ARENA_ID`、`ARENA_OVERLAP`、`ARENA_TOO_LARGE`，携带 requested/existing |

边界策略：相邻 `[0,16)` 与 `[16,32)` 合法且点 `15.99`/`16.0` 归属精确切换；同维度对角共享方块 `(15,15,15)` 会重叠；仅 XZ 同区块但 Y 区间不交则不重叠。维度/世界标识必须参与重叠键，不能只按坐标。

原型资源上限：每个 claim 覆盖最多 4096 个区块列（16×16 blocks），防止恶意超大范围注册耗尽内存；这是实验保护值，不是规格冻结常量。注册任一冲突均不改变现有索引；release 返回 false 表示已不存在（幂等）。

## 2. 自动验证（12/12）

`./gradlew :spikes:rfm-010:test --rerun-tasks --no-daemon --console=plain`：`ArenaOwnershipIndexTest` 12 项通过，0 failures/errors。覆盖：包含式转半开与溢出/非法 ID；负坐标 floorDiv；相邻/角落/单轴重叠；维度隔离；边界点/负坐标小数；跨区块重叠拒绝且索引不变；相邻切换；不同维度同坐标；重复 ID 即使空间不交也拒绝；区域查询稳定排序；release 幂等/释放后重新分配；超大 footprint 拒绝。

## 3. 尚未验证（剩余 RFM-010 门槛）

1. 真实 Fabric ChunkTicket API：ticket type、等级、申请/释放、重复释放、服务器停启/区块重载后的残留与实际加载范围。
2. 同维度两个不重叠真实 Arena 的实体/方块隔离；实体、掉落物、弹射物、爆炸、生物跨越边界的归属策略与传播范围。
3. Arena 边界与 Minecraft 世界坐标/世界边界/建筑高度限制映射；原型允许任意 long 坐标，仅 caps footprint，未对齐实际世界高度/边界。
4. 持久租约、owner 存活绑定、实例崩溃/超时 quarantine、回收所有权；当前只是内存 map + 字符串 owner，不能作为生产所有权。
5. 并发压力/性能、锁粒度、索引规模；当前全方法 synchronized，仅保证内存结构原子性。

## 4. 阶段决策

第一层可作为后续实现的候选纯 Java 基础，但不提升为正式 `rims-api` 契约，不合并生产。待第二层真实 Fabric/Server 数据后再决定整体 RFM-010 `Validated` 还是 `Rejected + Alternative`。
