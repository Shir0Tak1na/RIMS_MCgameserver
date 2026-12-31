# RFM-010 — 跨边界实体、投射物与爆炸诊断（2026-12-31 补充）

- 分支 `spike/rfm-010-arena-ownership`，基于生产 `fabric/rewrite` @ `30e43c9a`；仅隔离实验，不合并、不 push、不改变正式 JAR。
- **结论：实体位置归属查询正确，但空间所有权不是物理隔离；整体 RFM-010 仍 `Inconclusive`。** 同一玩家实体的半开边界归属可随位置正确切换，移动雪球从 alpha→unowned；但 TNT 在 Arena A 内爆炸会杀死界外 unowned 的盔甲架。生产必须实现事件级守卫/取消或物理隔离，不能只靠 ownership index 与 ChunkTicket。

## 1. 诊断改动（仅实验模块）

- `RimsArenaSpikeMod` 新增 `/rimsarena scan`：遍历 Overworld `getAllEntities()`，仅检查带 `rims_probe` tag 的实体，记录 id/UUID/type/x/y/z/health/owner/removed。映射 API 为 `Entity.entityTags()`（不是 `getTags`）；`health` 对 `LivingEntity` 读取。
- 实验 ticket 半径由 2 扩到 5 形成宽 halo，所有权 footprint 仍是中心 5×5 区块列（A 98..102）；Arena B/C 定义没有改。半径 3 时为让界外区块可 tick 尝试过，最终使用半径 5。
- 最终未合并提交产物：`rims-rfm010-spike-0.1.0-m0.jar`，23,901 bytes，SHA-256 `20a85016ee1627566fe4db3b1519d8e6274a033593d1367d5427c84580228ef2`；前次已提交半径2产物 `11ef4158…9a1d` 见 Layer2 报告。
- 原始完整日志：[rfm010-boundary-halo5.log](evidence/rfm010-boundary-halo5.log)，190行，20,839 bytes，SHA-256 `57cc3e0186c7a5ec2424ed7e927fd468930a68a11cf4d3ea818c5c6dfa502f52`。

## 2. 真实服务端结果

### 2.1 halo 加载与启动注意

- 13:04:24 `RIMS_ARENA RFM-010 initialized ... radius=5`，13:04:26 Done；使用明确 JDK25 启动成功。之前负责人粘贴的 `UnsupportedClassVersionError class file 69.0 vs 61.0` 是启动器用了 Java17；MC26.4.1 必须用 JDK25，正式/实验 JAR 无关。
- 13:04:35 `acquire a`：centerChunk(100,100), radius5, expectedTicketLevel28；13:04:41 status A footprintLoaded25/25、centerOwner instance-alpha、centerDebug level28/full/full/ENTITY_TICKING；B/C仍0/25。

### 2.2 同一实体跨界归属切换

- 13:04:48 带 `rims_probe`、`NoGravity:1b`、`Invulnerable:1b` 的真实 Armor Stand：id44 UUID `f6f33646-c6db-47c3-86fc-0db5464f04f1`，位于 (1645.5,100,1600) → health20，owner=instance-alpha，removed=false；id45 UUID `23e1cc23-1454-4407-92d1-ed0da7f55bf3` 位于 (1652.5,100,1600) → health20，owner=unowned，removed=false。
- `tp @e[tag=rims_boundary] 1647.5 100.0 1600.0`：同一 id45/UUID 到 (1647.5,100,1600) 后 owner=instance-alpha；再 tp 到1652.5后 owner=unowned。归属按半开区间 `[1568,1648)` 正确随坐标切换，不是持久实体字段。

### 2.3 移动投射物跨界

- 无真实玩家附近时，雪球有 `Motion:[0.8d,0.0d,0.0d]`、NoGravity、tag `rims_probe/rims_projectile`，位置连续扫描仍停在初始点；说明仅本实验私人 ticket/区块加载不能保证实体实际 ticking（即使 centerDebug 报 ENTITY_TICKING）。
- 让真实账号 `Sh1noMio` 以 Spectator 登录并位于 (1620.5,100,1608.5) 后，13:06:37 从 (1620,100,1608) 召唤雪球 id242 UUID `bc5e4e7c-51ac-44a6-add7-26050f81fc48`，同 tick x1620 owner=instance-alpha removed=false。随后真实 tick 位置：
  - 13:06:38 x=1631.7645 → owner=instance-alpha；
  - 13:06:39 x=1644.0441 → owner=instance-alpha；
  - 13:06:40 x=1652.2371 → owner=unowned；
  - 13:06:41 x=1660.7887 → owner=unowned，仍 removed=false。
- 结论：移动投射物的连续位置可被索引分类，跨界点从 alpha 变 unowned；但 vanilla 投射物并未因离开 Arena 而停止/销毁，索引本身没有拦阻物理。

### 2.4 边界爆炸实际伤害

- 需要在场玩家后实体 tick：TNT 为原版 `/summon minecraft:tnt ... NoGravity:1b` 生成的 Primed TNT，默认引信约4秒，无脚本直接杀死盔甲架。
- 第一组：13:06:51 召唤脆弱 Armor Stand id243 UUID `874abc26-26e9-433e-b5bb-480886dc74c6` 在 (1644.5,100,1600) health20 owner=instance-alpha；id244 UUID `d53e63d2-f3b8-42f1-92e0-bbfdd5c17259` 在 (1651.5,100,1600) health20 owner=unowned；Primed TNT id245 UUID `5d703d11-d190-4547-b6f2-3fd70e255e12` 在 (1647.0,100,1600) owner=instance-alpha，removed=false。
- 约13:06:56（引信结束后）`/rimsarena scan` 只有 scan complete，无任何 rims_probe 实体；13:07:05 `/execute if entity @e[tag=rims_probe]` 报 Test failed，`/data get entity 244` 报 No entity was found。TNT与两侧受害者全部消失，符合爆炸杀死并移除。
- 第二组更远受害者：13:07:05 id246 UUID `f47e3220-05ab-4af7-a492-d327a7470ba8` x1641.5 inside alpha health20；id247 UUID `0faf285b-43af-4049-9969-482e12577443` x1653.5 OUTSIDE unowned health20；TNT id248 UUID `6dcadb5a-0ae7-49b7-9063-534b415bdd89` x1647.0 inside alpha removed=false。等待约10秒后13:07:15 scan再次无任何实体；因此实际伤害达到至少离爆炸中心6.5格的 unowned 界外实体（该组均为致死，未取得存活减血中间值）。
- 结论：explosion 的物理作用域远大于纯几何所有权；仅知道爆炸中心属于 alpha 不能保护界外 unowned 实体。需要显式事件守卫/取消或限制冲击影响（如取消对其他 Arena/公共区的伤害、实体过滤/传播规则）、足够 padding/隔离，不能宣称当前索引已提供隔离。

## 3. 状态与后续条件

- 本轮证明：owned-field 查询在静态实体、tp跨界、真实移动投射物上一致；宽 halo 是实际边界观察/可能安全边距的必要条件；仅本实验私人 ticket 未能在无玩家时驱动投射物/TNT tick，生产需验证正式 TicketType/模拟标志与玩家在场条件，不能把加载等同实体 ticking。
- 仍未实现或验证：事件级爆炸/弹射物/伤害/生成守卫、跨边界方块影响与回滚（RFM-011）、持久/硬杀票、多 Arena 相邻并发、性能/卸载上界。实验命令扫描与事件日志不是生产实现。**整体 RFM-010 保持 Inconclusive，不合入生产、不 push、不解锁 RFM-011。**
