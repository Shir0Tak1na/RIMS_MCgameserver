# PUBB 对局状态机 v1（A 切片：flow 看门狗；B 切片：HUD）

> 更新日期：2027-01-01（Asia/Shanghai）　分支：`feat/pubb-migration`
> 范围：旧数据包 `pubb:game/flow` 的看门狗语义（A），加上 `pubb:hud/tick` 展示层（B，见 §6）。
> 开场/空投保险、存活胜负判定仍不在本切片。

## 1. 状态码（旧 `rims_game` objective）

| code | 枚举 | 含义 |
|---:|---|---|
| 0 | `IDLE` | 空闲 |
| 1 | `CLEARING` | 清场 |
| 2 | `BUILDING` | 建图 |
| 3 | `AIRDROP` | 空投 |
| 4 | `RUNNING` | 对局 |
| 5 | `FINAL` | 终局 |
| 6 | `SETTLE` | 结算 |
| 7 | `DEATHMATCH` | 死斗 |

`MatchState.fromCode(int)` 只接受 0..7，其它值返回 `Optional.empty()`。

## 2. tick 语义（逐条对齐 `flow.mcfunction`）

`MatchFlow.tick()` 每服务器 tick 调用一次，内部三步：

1. `state != last` → `timer = 0`，然后 `last = state`；
2. `timer += 1`；
3. 当前状态的 `timer` 恰好等于阈值时返回一条 `MatchAlert`（一般 0 或 1 条）。

状态迁移只经 `setState(MatchState)`：

- 目标状态与当前相同 → **什么都不做**（对齐 `state != last`），timer 继续累加；
- 目标状态不同 → `timer = 0`，并清掉该状态的「已提醒」标记（离开再回来可再次提醒）；
- `null` → `NullPointerException`。

因此「进入状态那 tick」timer 读 0，下一个 tick 才变 1；这也是单测锁定的边界。

## 3. 四条看门狗

| state | timer 阈值 | key | 文案 |
|---|---:|---|---|
| 1 `CLEARING` | 200 | `clearing-stuck` | 清场超过 10 秒 |
| 2 `BUILDING` | 1800 | `building-stuck` | 建图超过 90 秒，可能卡住 |
| 3 `AIRDROP` | 4800 | `airdrop-stuck` | 空投超过 4 分钟 |
| 4 `RUNNING` | 12000 | `running-stuck` | 对局超过 10 分钟 |

同一状态在一次停留内只提醒一次；其余状态（0/5/6/7）没有看门狗。

## 4. 接线与会话通道（rims-core）

- `RimsTickHost` 把 `pubb:game/flow` 这条链的任务体从「只计数」换成 `MatchFlow.tick()`，其余链不变。
- 收到 `MatchAlert` 时打 `WARN`：`[RIMS] match flow alert: key=… state=… timer=…`，并把最近一条存进 host 供命令查看。
- `/pubbflow`：打印 `state=名字(code) timer=… lastState=…` 与最近一条 alert（没有则 `none`）。
- `/pubbflow set <code>`：参数是原版 `IntegerArgument.integer(0, 7)`，handler 内检查 `Permissions.COMMANDS_GAMEMASTER`；成功回显新状态，真实迁移时附「timer 已重置」，同状态则说明不重置。

## 5. 线程约定

`MatchFlow` **非线程安全**，只允许在 **服务器线程** 上使用：tick 由 `ServerTickEvents.END_SERVER_TICK` 驱动，命令在服务器线程执行。不要在其它线程读写状态机，也不要缓存它的引用到异步任务里。类内无静态可变状态，测试和未来的每局实例可以共存。

## 6. HUD（B 切片 v1）

- 服务端 BossBar（`ServerBossEvent`）由 `rims-core` 的 `RimsHudHost` 持有；标题为
  `R.I.M.S. | <状态中文名> | <timer/20 保留 1 位>s`，`IDLE` 没有计时段，只有 `R.I.M.S. | 空闲`。
- 颜色：清场/建图 黄、空投 蓝、对局 绿、终局/死斗 红、结算 白（`IDLE` 用白，但此时隐藏）。
  进度条固定 `1.0`，本版不显示血量/圈。
- 可见性：`IDLE` → `setVisible(false)` 且清空成员；非 `IDLE` → 对所有在线玩家 `addPlayer`
  并 `setVisible(true)`。成员在**每次刷新时**按 `PlayerList#getPlayers()` 重新收敛，不挂
  JOIN/DISCONNECT 监听：刷新本身每 10 tick 跑一次，join/leave/kick 共用同一条幂等路径，不会
  残留监听器或已下线玩家，代价是最多 0.5 秒延迟。
- 节奏：`pubb:hud/tick` 由 interval 1 改为 `interval=10, phase=0`（旧 HUD 就是每 10 tick），
  其余 15 条链保持 interval 1。调度器按 `(phase, id)` 排序，`pubb:game/flow` 先于
  `pubb:hud/tick` 执行，所以 HUD 读到的是本 tick 自增后的 timer。
- 生命周期：`SERVER_STARTED` 创建并 `mountHud`；`SERVER_STOPPING` `removeAllPlayers()` +
  `setVisible(false)` 并卸载，重载不残留。
- `/pubbhud`：无参数节点，打印 `title=… color=… visible=… members=… lastRefreshTick=…`
  （未刷新过打印 `never`）。

## 7. 未做（诚实记录）

- `check.mcfunction` 的开场判定、空投保险、存活胜负判定；
- 状态机的持久化（服务器重启后从 `IDLE` 重新开始）；
- 实机验证：只跑过单元测试与打包门禁，尚未在隔离服里用 `/pubbflow set` 走一遍四条看门狗，
  也没有在真客户端上观察 BossBar 的颜色/计时刷新与玩家上下线同步。

## 8. 测试锚点

- `rims-api`: `MatchStateTest`（编码表、`fromCode` 越界）、`MatchFlowTest`（初始值、连续 tick、迁移重置、同状态不重置、四条阈值、去重与再进入、无看门狗状态、`null`）。
- `rims-core`: `RimsFlowFormatTest`（`/pubbflow` 文案）、`RimsTickHostTest`（链体每 tick 推进状态机、
  阈值告警被记住、`pubb:hud/tick` 注册为 interval 10/phase 0 且每 10 tick 才刷新 HUD）、
  `RimsHudFormatTest`（标题/中文名/秒数/颜色/可见性/成员/`/pubbhud` 文案）、`RimsHudHostTest`
  （隐藏起步、IDLE 与对局刷新、进度固定 1.0、shutdown）。
