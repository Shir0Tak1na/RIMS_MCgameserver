# RFM-010 — Minimal Event-Guard Spike（实验层，2026-12-31）

- 分支 `spike/rfm-010-arena-ownership`，基于 `3bd9372` 的本地事件守卫诊断提交。仅隔离实验，不合并、不 push、不改正式 JAR。
- **结论：整体 RFM-010 仍 `Inconclusive`。** 最小守卫验证了部分机制可行：tick 级探针越界回收/拉回；`ServerLivingEntityEvents.ALLOW_DAMAGE` 可取消普通生物的跨界 TNT 伤害。但 ArmorStand 绕过该 damage 事件（TNT 两轮测试仍杀死它），方块爆炸破坏也未受保护；策略目前仅覆盖带 `rims_probe` 标签的诊断实体，不能当生产隔离。

## 1. 调试产物与策略

- 首轮守卫实验 JAR：SHA-256 `f021c51759f96299c6261b70aefd7875e079512f7473d314f8447cbfac1d6ef8`；日志 [rfm010-guard-first-run.log](evidence/rfm010-guard-first-run.log)，120行，10427 bytes，SHA-256 `2e746912ad0be1c071e38272b294191c26050098ea9518409dd1d5b376faa8bc`。
- 加入 `damage_seen` 诊断后的最终未合并实验 JAR：`rims-rfm010-spike-0.1.0-m0.jar`，SHA-256 `cbec7349b2cf7567fdb10869a3fac025aeda5bd71e92d4e83117189633046b6c`；最终原始日志 [rfm010-guard-live.log](evidence/rfm010-guard-live.log)，125行，11169 bytes，SHA-256 `0cc16b5dca48c8ab99b11bbf5f8edcefd4fb43398964135b1cd38b21e3359ea0`。
- 命令 `/rimsarena guard on|off`（op2）启用诊断；默认关闭。最终实验用正确 JDK25，隔离服 `_rfm010_spike_server_20261230`，玩家 `Sh1noMio` Spectator 在 Arena A `(1620.5,100,1608.5)` 提供实体 tick；Acquire A 半径5，owner instance-alpha，footprint25/25。
- 实机覆盖：存活探针越界拉回、非存活探针越界移除在首轮 `f021` 构建上验证；最终 `cbec` 只增加 `damage_seen` 诊断日志并重新验证 Cow 伤害，未再次实机重跑前两项。
- 策略只对带 `rims_probe` tag 实体追踪：owned 存活实体越界拉回最后安全位置；owned 非存活实体越界 `discard()`；`ALLOW_DAMAGE` 中若伤害 actor（direct entity，退而 sourcePos）属于 Arena A，而 victim 不属于同一 Arena，则返回 false 取消。未拥有 actor 不限；不做方块/爆炸范围/所有实体通用拦截。

## 2. 实测通过：探针越界拉回与移除

- 首轮 f021：13:19:01 在 A 内 `(1645.5,100,1600)` 召唤 Invulnerable、NoGravity、tag `rims_probe/rims_guard_move` 的 Armor Stand id35 UUID `2dd01403-2be0-4133-ac17-3d988c0a5910`，health20 owner alpha。13:19:03 `tp` 到界外 `(1652.5,100,1600)`；下一 tick WARN `RIMS_GUARD living_reverted id=35 type=entity.minecraft.armor_stand owner=rims-spike:arena_a attempted=(1645.5,100.0,1600.0) currentOwner=unowned restored=(1645.5,100.0,1600.0)`，13:19:05 scan实体坐标回到 `(1645.5,100,1600)`、health20、owner alpha、removedfalse。
  - 日志字段 `attempted` 因代码在 `teleportTo` 之后读取实体坐标，实际重复 restored 值，并非原始越界位置；越界由 `currentOwner=unowned` 与后续 scan/回拉位置证明。这是实验日志缺陷，不是行为失败。
- 首轮 f021：13:19:11 从 A 内 `(1620,100,1612)` 召唤雪球 id36 UUID `0d026fb5-4b25-49e4-a52d-df0608b6548c`，Motion[0.8,0,0]、NoGravity、tag `rims_probe/rims_guard_projectile`。13:19:12 x1634.4218 owner alpha removedfalse；13:19:13 x1646.2174 owner alpha；13:19:14 到 `x=1648.3052` 越界时 WARN `RIMS_GUARD nonliving_removed id=36 type=entity.minecraft.snowball owner=rims-spike:arena_a attempted=(1648.3051668094176,100.0,1612.0) currentOwner=unowned`，随后扫描无雪球。对照守卫前 commit `3bd9372` 日志雪球继续至x1660.7887、unowned、removedfalse，说明此路线可回收跨出 owned 的普通非存活投射物。

## 3. TNT 爆炸：ArmorStand 绕过，但普通 Cow 事件可取消

### 3.1 首轮 ArmorStand 失败发现

- 首轮 f021 13:19:21 在 A 内 x1647 召唤 Primed TNT，脆弱 ArmorStand 在 x1644.5（alpha）与 x1651.5（unowned）均health20。爆炸后两实体与TNT均消失、无任何 `damage_cancelled` 日志。
- 加入诊断的 cbec 构建再次测试同布局仍消失且无 `damage_seen`。对单独 ArmorStand 执行 `/damage ... 1 minecraft:magic` 报 invulnerable；`player_attack` 虽报 Applied1，health仍20且无 `damage_seen`。改对普通 Cow `/damage ... 1 player_attack`，立刻出现 `RIMS_GUARD damage_seen victim=entity.minecraft.cow#39 victimOwner=instance-alpha direct=null sourceEntity=null damageType=minecraft:player_attack amount=1.0 sourcePos=null`，Cow health 10→9。证明 `ServerLivingEntityEvents.ALLOW_DAMAGE` 对普通生物有效，但 **ArmorStand 的伤害路径绕过该事件**；生产不可假设所有 LivingEntity（尤其特殊实体）都触发。

### 3.2 cbec 最终构建：TNT 对 Cow 的守卫成功

- 13:22:07 清残留后召唤：inside Cow id42 UUID `605b0b25-8d91-4cf3-9448-f077f597fd31` x1644.5,100,1600 Tags `rims_probe/rims_cow_in`, NoGravity,NoAI,Silent, health10 owner alpha；outside Cow id43 UUID `27c90619-8c31-4c48-8dd3-4b212fa2b681` x1651.5,100,1600同为 unowned health10；Primed TNT id44 UUID `c2278efa-c70b-45ea-a80e-fd5730fd5b90` x1647,100,1600 owner alpha、Tags `rims_probe/rims_tnt_guard`、NoGravity。
- 13:22:11 默认引信结束后日志 `damage_seen victim=cow#42 victimOwner=instance-alpha direct=entity.minecraft.tnt#44 sourceEntity=null damageType=minecraft:explosion amount=33.478138 sourcePos=(1647.0,100.0,1600.0)`；随后 `damage_seen victim=cow#43 victimOwner=unowned direct=tnt#44 ... amount=18.60664 ...`。
- 对 outside Cow 立即 WARN `RIMS_GUARD damage_cancelled actor=entity.minecraft.tnt#44 actorOwner=instance-alpha victim=27c9…#43 victimType=cow victimPos=(1651.5,100.0,1600.0) victimOwner=unowned amount=18.60664 damageType=minecraft:explosion`。13:22:24 scan：仅 outside Cow id43 仍在 `(1651.5,100,1600)`、health10、owner unowned、removedfalse；inside Cow id42 与 TNT id44 已不在实体列表。
- 结论：普通 LivingEntity 伤害事件层可区分 actorOwner 与 victimOwner，允许同 Arena 内伤害，取消 TNT 对界外 unowned Cow 的致命伤害；该攻击者被吞伤害后仍继续其他原版行为。此证明“定向 damage guard”可行但有限：alpha Cow 的致命伤害未被取消，之后的扫描仅剩界外 unowned Cow，说明同 Arena 内伤害未被阻断；ArmorStand 等绕过事件的实体仍受害；TNT 方块破坏与其他非生物/特殊伤害路径未保护；无通用生产事件注册或持久化。

## 4. 状态、限制与后续

- 本轮成功：1）首轮 `f021`：owned Armor Stand 越界回拉；2）首轮 `f021`：owned Snowball 越界移除；3）最终 `cbec`：Cow 的跨边界 TNT 伤害取消，界外 victim 保留 health10；4）最终 `cbec`：获得 actor/victim owner 与 damageType/sourcePos 可审计日志。
- 未解决：ArmorStand 特殊伤害路径需专门处理/混合注入/黑名单或排除；仅有伤害取消不能阻止 TNT 爆炸破坏方块、火、击退/物理移动/未拥有实体；当前仅 `rims_probe` tagged诊断实体，未通用覆盖所有玩家/生物/投射物；无跨两个真实 Arena 的攻击者/受害者测试；无持久/硬杀票、RFM-011 reset、性能/高并发。
- 生产建议：将逻辑 ownership 作为查询层，事件守卫作为强制层但必须覆盖特殊实体与方块/爆炸范围；对无法安全拦截的物理交互采用足够 padding/隔离世界或禁止并发；不把本实验守卫代码/日志当生产。整体 RFM-010 保持 Inconclusive，不合入/push，不解锁 RFM-011。
