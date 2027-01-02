# PUBB 对局状态机旧版规格（D4 前置 · 只读抽取）

> 批次：**D4 前置 — 对局生命周期规则抽取**（只读）
> 来源：`main` @ `4985a3e1` 的 `data/pubb/function/game/*`、`plan/*`、`drop/*`、`zone/*`
> 目的：把旧版 `state` 的每一条迁移、计时、副作用与清理抽成表，供 D4 逐条对齐。

## 1. 状态与计时

| code | 名称（本仓库 `MatchState`） | 旧版含义 |
|---:|---|---|
| 0 | `IDLE` | 空闲 / 已结算 |
| 1 | `CLEARING` | 清场、准备大厅（`plan/admit` 受理报名后） |
| 2 | `BUILDING` | 建图中（`plan/build` → `mapgen/all`） |
| 3 | `AIRDROP` | 空投/跳伞阶段（`game/lobby_go` → `zone/start`） |
| 4 | `RUNNING` | 正式对局（`drop/end` 或 `zone/start/begin` 且关空投） |
| 5 | `FINAL` | 终局缩圈（`zone/phase_end`） |
| 6 | `SETTLE` | 结算展示（`win`/`draw` 进入，200 tick 后 `settle` 归 0） |
| 7 | `DEATHMATCH` | 死斗（`zone/deathmatch`） |

**计时**：`timer` 每 tick +1；`flow` 发现 `state != last` 时把 `timer` 清零并把 `state` 记入 `last`。
看门狗只在越过阈值的那一 tick 播一次提醒（见 §4）。

## 2. 状态迁移表

| from | 触发 | to | timer | 主要副作用 |
|---|---|---|---|---|
| 0 | `plan/admit` / `plan/admit_signup` | 1 | 清零（状态变化） | 先 `game/stop` 清场；重置 killfeed（`kf_*`）与 `trace:reset`；`lobby/tp`；`setworldspawn -361 92 -307`；`hud/acquire`；`#map_ready=0` |
| 1 | `plan/build` | 2 | 清零 | `mapgen/all`（整图重建，见 D3 规格） |
| 2 | `game/lobby_go`（要求 `#map_ready=1` 且无计划抢跑且 `lobby_time<=0`） | 3 | 清零 | `zone/start`（空投/区域初始化） |
| 2 | `game/force_start` | 2 → 3 | — | `plan/release`、`#map_ready=1`，再调 `lobby_go` |
| 3 | `drop/end`（`drop_active==1`） | 4 | 清零 | 删掉剩余鞘翅掉落物、`drop_active=0`、清 `saturation`、`zone/phase_pre` 1t、`loot/glow_end` |
| 3 | `zone/start/begin` 且 `cfg_drop=0` | 4 | 清零 | 无空投模式：直接开赛（同一函数里清背包/末影箱/进度） |
| 3 | 保险：`timer==100 && cfg_drop==1 && drop_active==0` | 3 | — | 重排 `drop/start` 并提示 |
| 4 | `zone/phase_end` | 5 | 清零 | HUD 切到 `phase_bare`；bossbar 时长 `cfg_s4 * 20` |
| 5 | `zone/deathmatch` | 7 | 清零 | bossbar 1200 tick「DEATHMATCH」；`final/start`；`zone/shrink/start`；title |
| 4..7 | `game/win`（`#match_players>=2 && alive==1`） | 6 | 清零 | 停音乐、`stop_zone`、`drop/stop`、VICTORY/GAME OVER title、广播冠军、`schedule settle 200t` |
| 4..7 | `game/draw`（`timer>=200 && alive==0`） | 6 | 清零 | 停音乐、`stop_zone`、`drop/stop`、DRAW title、`schedule settle 200t` |
| 6 | `game/settle`（200t 后） | 0 | 清零 | 清 `skydiving`/鞘翅/烟花/`slow_falling`/`saturation`；`zone/reset`；`alive`/`eliminated` 统一成 `pubb_participant` |
| 任意 | `game/stop` | 0 | 清零 | 先拒绝（小游戏在跑时）；`schedule clear` 全部异步链（mapgen/drop/loot/zone/final/settle）；送回准备区 |

## 3. 胜负与存活

- `alive` 每次 `game/check` 重算：数 `@a[tag=alive]`。
- **VICTORY**：`#match_players >= 2` 且 `alive == 1`，且 `state` 属于 4..7（`state 3` 空投阶段不算）。
  单人开局不会立刻判胜——这是旧版为单测/单人调试专门加的护栏。
- **DRAW**：`timer >= 200` 且 `alive == 0`（不看开局人数）。
- `game/eliminate`：清死亡标记、`alive` 摘除、加 `eliminated`、清 `mushroom_scale` 等属性修饰、
  传送到观看位 `-0.5 170 -0.5` 并 `spawnpoint`、切旁观、重算 `alive`、给被害人 title。
- `game/join_match`（对局中途补登记）：`#match_players+1`、加 `alive` 与 `pubb_participant`；
  只对 `pubb:arena` 里的 survival/adventure 且未 `alive`/未 `eliminated` 的玩家触发（防止主世界新玩家被算进存活）。
- **DEATHMATCH 虚空淘汰**：`state 7` 且 `y <= -69` 的存活者立刻 `eliminate`（不经过尸箱）。

## 4. 看门狗与保险

| 条件 | 行为 |
|---|---|
| `state 1` 且 `timer==200` | 提示「清场超过 10 秒」 |
| `state 2` 且 `timer==1800` | 提示「建图超过 90 秒，可能卡住」 |
| `state 3` 且 `timer==4800` | 提示「空投超过 4 分钟」 |
| `state 4` 且 `timer==12000` | 提示「对局超过 10 分钟，schedule 链可能丢了」 |
| `state 2` 且 `#map_ready==1` 且无计划在跑且 `lobby_time<=0` | 直接 `lobby_go`（开场保险） |
| `state 3` 且 `cfg_drop==1` 且 `drop_active==0` 且 `timer==100` | 重排空投（空投保险） |

## 5. 与当前实现的差距

| 项 | 旧版 | 当前（`MatchFlow`/`RimsMatchOffice`） |
|---|---|---|
| 状态码与看门狗 | 0..7 + 四档阈值 | ✅ 已实现（`MatchFlow` + `MatchAlert`） |
| 胜负规则 | `match_players>=2 && alive==1`；`timer>=200 && alive==0` | ✅ `MatchRoster.evaluate` 一致 |
| 淘汰链 | 死亡/命令/断线 | ✅ `RimsEliminationChain`（含断线 D-03） |
| 开局就绪 | 计划管理器（`rims:plan`） | ✅ `RimsMatchReadiness`（PREPARE→COMMIT/ABORT + 回滚） |
| `CLEARING`(1) | `plan/admit` 清场 + 大厅传送 + `map_ready=0` | ❌ 没有：`/pubbgame` 只有 IDLE→AIRDROP |
| `BUILDING`(2) | `plan/build` → `mapgen/all` | ⚠️ 有 `mapgen v0` 与 D3 建图，但**状态机不驱动建图** |
| `AIRDROP`(3) | `zone/start`、`drop/*`、鞘翅/烟花、保险重排 | ❌ 没有空投玩法（只有状态位） |
| `RUNNING`(4) | `drop/end` 或 `zone/start/begin` | ⚠️ `go` 直接 AIRDROP→RUNNING，无 drop 收尾 |
| `FINAL`(5)/`DEATHMATCH`(7) | `zone/phase_end`、`zone/deathmatch`、final 空投 | ❌ 毒圈/死斗未迁移（D6） |
| `SETTLE`(6) 的 200t 延迟 | `schedule settle 200t` | ⚠️ `stop` 直接清名单，无 200t 展示期 |
| 中途补登记 | `game/join_match`（arena 内 survival 自动登记） | ❌ 没有 |
| 结算清理 | `settle` 清 tag/鞘翅/效果 + `zone/reset` | ⚠️ `stop` 只恢复玩家与重置平台 |

## 6. D4 的可实现输入与 NEEDS SPEC

**已确定，可直接实现**：状态表与迁移清单（§2）、胜负规则（§3，已实现）、看门狗阈值（§4）、
`SETTLE` 的 200t 展示期、`CLEARING → BUILDING → AIRDROP` 的三段式、`#match_players>=2` 护栏。

**NEEDS SPEC（旧版有但未抽取）**：

1. `cfg_*` 计分板里的配置项（`cfg_drop`、`cfg_s4` 等）的完整清单与默认值。
2. `zone/start` 与空投参数（起飞高度、下落时间、鞘翅/烟花发放规则）。
3. `settle` 之后回到哪个位置（`lobby/tp` 的目标坐标 `-361 92 -307` 是硬编码世界坐标）。
4. killfeed 与 `trace` 的数据来源（64 个 killfeed 函数 + 54 个 advancement）。
5. `plan/*` 计划管理器（`rims:plan/open|release|enter|ready`）的完整语义——D4 只能接它的一小部分。
## 7. D4-b 已实现（2027-01-02）

| 迁移 | 实现 |
|---|---|
| `IDLE → CLEARING` | `RimsMatchOffice.admit()`（旧版 `plan/admit`） |
| `CLEARING → BUILDING` | `RimsMatchOffice.beginBuild()`（旧版 `plan/build`） |
| `BUILDING → AIRDROP` | `RimsMatchOffice.lobbyGo()`（旧版 `game/lobby_go`），由 tick 钩子在**建图完成**时调用 |
| 建图失败/取消 | `RimsMatchOffice.abort(reason)` → `IDLE`，避免卡在 `BUILDING` |
| `SETTLE` 展示期 | `RimsMatchOffice.settleIfDue()`：`SETTLE` 满 **200 tick** 后清名单回 `IDLE`（旧版 `schedule settle 200t`） |
| 中途补登记 | `RimsMatchOffice.admitMidRound(id)`：仅 4..7 状态、非名单成员；`RimsCore` 每 tick 扫 `rims:arena` 内非旁观/非创造的玩家（旧版 `game/join_match`） |

`/pubbgame start` 现在是 `admit → beginBuild → 启动建图` 三步合一：`IDLE(0) → BUILDING(2)` 并回报 seed；
`go` 仍是 `AIRDROP → RUNNING`（readiness 门禁不变）；`mapcancel` 取消建图并把回合退回 `IDLE`。

### 7.1 实机（2027-01-02，26.4.1，jar `29606302…`）

```
[RIMS] 对局准备：IDLE(0) -> BUILDING(2)
[RIMS] 建图开始：seed=664800（清空 225 柱 → 25 格放置 → 挖空，按 tick 推进）
[RIMS] map build finished: seed=664800 phase=DONE tick=541 clear=225/225 placed=25/25 retried=0 failed=0
[RIMS] map build done: the round moves to AIRDROP
状态：state=AIRDROP(3)
pubbgame go（0 名参赛者）→ 开局就绪检查未通过：none（按设计拒绝）
pubbgame mapcancel → 建图取消：BUILDING(2) -> IDLE(0)
```

### 7.2 尚未实现（属 D6）

`AIRDROP → RUNNING` 的**空投收尾**（`drop/end`：清鞘翅掉落、清 `saturation`、`zone/phase_pre`）、
`FINAL`/`DEATHMATCH`、状态驱动毒圈，都还需要 `drop/*` 与 `zone/*` 的规则（见 §6 NEEDS SPEC）。