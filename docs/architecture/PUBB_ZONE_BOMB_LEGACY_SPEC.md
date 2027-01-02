# PUBB 毒圈与轰炸区旧版规格（D6 前置 · 只读抽取）

> 批次：**D6 前置 — 毒圈/轰炸规则抽取**（只读）
> 来源：`main` @ `4985a3e1` 的 `data/pubb/function/zone/*`（80 个函数）与 `data/pubb/function/bomb/*`（27 个）
> 目的：把边界算法、档位、伤害与轰炸时序抽成可实现规格。

## 1. 参数与档位

| 项 | 旧版值 | 出处 |
|---|---|---|
| 缩圈时长 `cfg_s0..s4`（秒） | **45 / 45 / 45 / 60 / 60**（×20 = 900/900/900/1200/1200 tick） | `cfg/defaults.mcfunction` |
| 基础伤害 `#z_d0`（档位 1..6） | **10 / 50 / 75 / 100 / 125 / 150** | `zone/damage/set_base` |
| 目标尺寸比例 | **85% / 65% / 45% / 25% / 5%**（基于 240） | `zone/planner/calc_target` |
| 死斗 | 尺寸 0、时长 **1200 tick** | `planner/calculate` / `shrink/start` |

## 2. 几何（×1000 定点）

- 圆心与边长都用 **×1000** 的定点整数（`#z_cx`、`#z_s`），避免小数除法误差。
- **锚点**：`#z_anchor_x/z = random(-120..119)`；圆心 `= (anchor * 2 + 1) * 500`，即**方块中心**（`anchor + 0.5`）。
  这条就是「偶数/奇数边界的统一修正」：圆心永远落在方块中心，边长永远取奇数。
- 边界：`half = s / 2`，`min = c - half`、`max = c + half`（全在 ×1000 域，判定时再换算）。
- **目标边长**：`pt = 240 * pct / 100`；若 `pt` 为偶数则 **-1**（`calc_target` 末两行），所以 85%→204 偶→203，
  65%→156→155，45%→108→107，25%→60→59，5%→12→11。

## 3. 目标圈选址

1. 允许范围：`half = (cur - pt) / 2`，`lo = anchor - half`、`hi = anchor + half`（新圈必须整体落在旧圈内），
   再按场地钳制：`maplo = -120 + (pt-1)/2`、`maphi = 119 - (pt-1)/2`（新圈不得越出 `-120..119`）。
2. 随机采样 10 次：`cand_x/cand_z` 各在 `[lo,hi]` 内取整；`validate`：`|cand - anchor| <= half` 且 `cand` 在 `[maplo,maphi]`。
3. 10 次都不合法 → `fallback`：**圆心不变，只缩边**（`z_plan_fb=1`）。
4. 选中后 `accept` 写入 `#z_plan_bx/bz/s`，`#z_has_plan=1`。

## 4. 缩圈动画

- `shrink/start` 记录起点 `(sx, sz, ss)` 与目标 `(tx, tz, ts)`，时长 `#z_T` 由档位取 `cfg_sN*20`（tier 6 = 1200）。
- `shrink/tick` 每 tick `#z_t++`，把四条边（left/right/bottom/top）从起点值线性插值到目标值；`#z_t >= #z_T` 时 `shrink/finish`。
- 插值在 ×1000 域内做，边界再落回方块坐标；`phase0_time` 与 bossbar 共用 `#z_T`。

## 5. 圈外伤害（2027-01-02 确认模型：时间 + 距离）

百分比单位：**100% = 该档基础伤害**。

| 规则 | 数值 | 上限 |
|---|---|---|
| 时间 | 每 2 秒 +1%（0.5%/秒） | **300%**（400 秒） |
| 距离 | 每 1.0 格 +5%（每 0.5 格 +2.5%） | **300%**（40 格） |
| 合计 | `时间% + 距离% - 100%` | **400%** |

- 与旧版公式等价：`base * (0.01 + 0.0000025 * exposure)`（exposure ≤ 8000）就是 1%..3%，即时间项 100%..300%；
  新增距离项后 `damage = base * min(400, time% + distance% - 100) / 100`。
- 进圈后：时间清零、距离归零（只保留时间项）；距离为负（圈内）时按 0 计。
- 实现：`PubbZoneExposure`（纯 Java，5 条测试覆盖 1%/2s、5%/格、两个 300% 上限与 400% 总上限）。

## 6. 死斗（tier 6）

`planner/calculate` 直接令圆心 = 锚点、尺寸 0、`#z_has_plan=1`；`zone/deathmatch.mcfunction` 把 `state` 置 7、
`final/start`、`zone/shrink/start`，并把 bossbar 设为 1200 tick；`zone/deathmatch/wait|wait_start|shrink` 处理倒计时。
死斗地板被掏空后，`y <= -69` 的存活者直接淘汰（`game/check`，见对局规格 §3）。

## 7. 轰炸区（`bomb/*`）

| 状态 | 含义 | 触发 |
|---|---|---|
| 0 | 空闲 | `bomb/cancel` 或 `bomb/end` |
| 1 | 计划中，倒计时到 `bomb/mark` | `bomb/plan`：**仅当圈边长 > 24**（`#z_s > 24000`）才排程，否则 `cancel` |
| 2 | 即将开始，`cd` 从 60/20 报时，到 0 → `begin` | `bomb/mark` |
| 3 | 投放中，每 `#bomb_dcd` tick 一次 `drop` | `bomb/begin`：`cd=300`、actionbar「空袭开始」 |

- `bomb/plan`：`span = bomb_win - 700`（结束前留 700 tick）；`cd = random(0..1000) * span / 1000 + 20`。
- `bomb/drop`：落点 = 轰炸中心 `±12`（x/z 各 `random(-12..12)`）；`kind = random(1..2)`，1=TNT、2=火球；`dcd = 7` tick。
- `bomb/summon`：火球从 **y=320** 生成，`ExplosionPower:4`，`Motion:(0,-1.2,0)` 下落引爆。
- `bomb/center` + `beam*`：投放中心的可视化光柱（y=180、s=3、count=80），纯表现。
- `bomb/tick` 里 `#bomb_fb`（1800）是保险：空投/轰炸的 `plan` 没被排上时兜底重排。

## 8. 与已确认设计的对照

| 方案 §4.3 设计 | 旧版实现 | 结论 |
|---|---|---|
| 阶段比例 85/65/45/25/5 | `calc_target` 完全一致 | ✅ |
| 偶数边界统一 -1 | `calc_target` 的偶数 -1 + 圆心落方块中心 | ✅ |
| 初始地图完整在安全区 | 初始圈 = 全图 240，锚点在 -120..119 | ✅ |
| 从地图外侧向内逼近 | 采样范围 = 旧圈内 + 场地钳制 | ✅ |
| 最终安全区（方案 5×5） | tier 5 = 240*5% = 12 → 偶 → **11**；死斗尺寸 **0** | ✅ **已定：以旧版为准，最终圈 11×11**（2027-01-02，维护者拍板；方案的 5×5 作废） |

**最终圈尺寸已定**：采用旧版的 11×11（`240*5%` 取偶修正），死斗 0；方案里的 5×5 作废。

## 9. D6 的可实现输入与 NEEDS SPEC

**已确定**：几何（定点/圆心/边长/偶数修正）、目标尺寸公式、选址与兜底、缩圈插值、伤害公式与基数、
死斗尺寸与时长、轰炸状态机与落点/间隔/实体参数。

**NEEDS SPEC**：
1. ~~`damage/exposure`~~ → 已确认：按时间（每 2 秒 1%）+ 距离（每格 5%），见 §5。
2. `bomb/mark` 的轰炸中心如何选（在圈内随机？跟随缩圈？）。
3. 最终圈尺寸：11（旧版）还是 5（方案）——**必须由维护者拍板**。
4. `display/*` 的粒子边框（19 个函数）是否要迁移，还是改用 bossbar/客户端渲染。
## 10. D6-b 已实现：纯几何层（2027-01-02）

`PubbZonePlan`（`games:pubb/zone`，纯 Java）：

- `Ring(centerXMilli, centerZMilli, sizeMilli)`：×1000 定点；`min/maxXMilli`、`sizeBlocks`、`containsBlock`（方块中心在圈内）、`interpolateTo(target, tick, total)`（四条边线性插值）。
- `initial(anchorX, anchorZ)`：481 格、圆心 = `(anchor*2+1)*500`（方块中心）。
- `targetSizeMilli(tier)`：0→481、1..5→203/155/107/59/**11**（偶数 -1）、6→0。
- `plan(anchorX, anchorZ, currentSizeMilli, tier, seed)`：`half=(cur-target)/2`，采样区间 `anchor±half` 与场地 `[-120+(t-1)/2, 119-(t-1)/2]` 取交；10 次采样校验 `|cand-anchor|<=half`；失败回落到「圆心不变、只缩边」。
- `baseDamage(1..6)` = 10/50/75/100/125/150；`shrinkTicks(1..6)` = 900/900/900/1200/1200/1200。

**测试**（7 条）：五档尺寸与奇数约束、初始圈覆盖全图（含 `(200,200)`）、选址的确定性/圈内/场地内/种子敏感、死斗收敛到锚点、插值端点与中点、伤害与时长表、当前圈小于目标时拒绝。

**尚未实现（D6-c）**：阶段计时与 bossbar、圈外伤害的 exposure 累积、死斗运行时、轰炸区状态机与实体。
## 11. 世界边界（world border）作为毒圈贴图：验证结果（2027-01-02）

**能做，而且比粒子便宜，但它同时是一堵墙。**

| 结论 | 证据 |
|---|---|
| 按维度独立 | 26.4.1 的 `ServerLevel#getWorldBorder()` 走 `getChunkSource().getDataStorage()` → 每个维度自己的 `SavedDataStorage`；实测设 `rims:arena` 为 107 后，`minecraft:overworld` 仍是 59999968 |
| 可编程 | `setCenter(double,double)`、`setSize(double)`、`setDamagePerBlock`、`setSafeZone`、`setWarningBlocks`；还有 `lerpSizeBetween(from,to,ticks,?)` 可以做平滑缩圈 |
| 会自带伤害 | 已关掉：`damagePerBlock = 0`、`safeZone = size`，伤害仍由 `PubbZoneExposure` 决定 |
| **同时也是墙** | `Entity.collectCollidersIgnoringWorldBorder` 会把 `WorldBorder#getCollisionShape()` 加进碰撞体：跨过边界会被挡住。实测把边界设为 11 后，边界外的物品停在 `x=12.5` 不会被自动推回，但**穿越会被阻挡** |

**副作用**：旧版毒圈是纯表现，玩家可以走进雾里再走回来；换成世界边界后，被缩圈甩到外面的玩家**走不回来**（除非传送）。

**原型**：`PubbZoneBorder`（core）+ `/pubbgame border1..border5` / `borderreset`，按 `PubbZonePlan` 的档位尺寸设置 arena 边界，实测生效。

**待决策**：
1. 接受「边界即墙」，把世界边界接进 D6-c 的运行时（每阶 `lerpSizeBetween` 平滑缩圈）；
2. 或保留旧版粒子边框（`zone/display/*` 19 个函数）以免改变可走回圈内的规则。
### 11.1 结论：贴图与逻辑在原版客户端不可拆，纯视觉改用粒子

- 客户端的 `WorldBorder` 同时供**渲染**与 `Entity.collectColliders`（碰撞）使用，服务端只能整体同步，
  无法「只发视觉」；要 forcefield 贴图本体就得让玩家装客户端 mod。
- 所以纯视觉走粒子：`PubbZoneVisual` 沿四条边每 2 格采样、在柱面高度与 +2 处各发一个红色 `dust` 粒子；
  原版客户端可见、**没有任何碰撞**，伤害仍由 `PubbZoneExposure` 结算。
- 命令：`/pubbgame ring1..ring5`（实测第 3 阶 107 格 → 432 个粒子点）。
- `/pubbgame border1..border5` 原型保留：若哪天决定接受「边界即墙」，可直接改用它。
### 11.2 粒子圈按原库调校（2027-01-02）

原库 `zone/display/*` 的实测数值，已逐条对齐到 `PubbZoneVisual`：

| 元素 | 原库 | 现在 |
|---|---|---|
| 当前圈 | `dust(0.20,0.70,1.00, scale 3.20)`，距玩家 **16 格**内 | ✅ `0x33B3FF`, 3.20, `CURRENT_RANGE=16` |
| 目标圈 | `dust(0.80,0.25,1.00, scale 1.80)`，距玩家 **8 格**内 | ✅ `0xCC40FF`, 1.80, `TARGET_RANGE=8` |
| 圈心 | `dust(1.00,0.30,0.85, scale 3.50)` + `end_rod` | ✅ `0xFF4DD9`, 3.50 + `END_ROD` |
| 高度 | `~0.48`（**玩家脚下**，不是地形） | ✅ `player.getY() + 0.48` |
| 步长 | `#d_pos += 125` 毫格 = **0.125 格** | ✅ `STEP_BLOCKS = 0.125` |
| 发送 | 每个玩家单独 `particle … force @s`，按距离裁剪 | ✅ 每人一包 `ClientboundLevelParticlesPacket`，按 16/8 格裁剪到玩家周围 |

⚠️ 因为按玩家裁剪，控制台没有在场玩家时不会发出粒子（命令会明确提示），实机观感需要玩家进服看。
## 12. 终局阶段的调整（2027-01-02，维护者确认）

### 12.1 删除「把地面填充为 air」

旧版 `final/air_start` + `air_step` + `air_fill` 会在终局把中心 ±2 的 **5×5 柱**从 y=65 逐层填成空气，
每 40 tick 一层、直到 y=319，等于在终局挖出一条 5×5 竖井（并让 `y <= -69` 的虚空淘汰生效）。

**决定：这一段整段删掉。** 终局不再修改地形；`y <= -69` 的虚空淘汰随之失去触发场景，保留但不启用。

### 12.2 终局空投的范围（2027-01-02 最终确认：全图）

旧版落点是**全图随机**：x、z 各取 `-120..119`，与缩到 0×0 的终局圈无关。

**决定：保持全图投放，不加半径限制。** 之前提过的「围绕终局中心的 `finalRadius`」作废；
落点 = 全图 `-120..119` 两个轴独立随机，中心取方块中心 `(x+0.5, 320, z+0.5)`。

其余规则不变：

| 项 | 值 |
|---|---|
| 间隔 | `#final_interval` 初始 **160 tick**，随对局递减，下限 **20 tick** |
| 落点高度 | y=320，向下的 Motion |
| 权重 | TNT 20%、凋灵头 20%、龙火球 20%、凋灵 8%、恶魂 8%、伤害药水 8%、凋灵头 8%、漂浮药水 8% |

**注意**：全图投放 + 缩到 0×0 的终局圈意味着终局阶段整个地图都在挨炸，玩家只能靠 5×5 以外的地形躲；
这是维护者确认的玩法，不做半径收缩。

## 13. D6-c 第一部分：运行时纯核心（2027-01-02）

| 类 | 职责 |
|---|---|
| `PubbZonePlan.Ring.distanceBeyond(x, z)` | 到最近圈边的距离（圈内为 0），供距离伤害项使用 |
| `PubbZoneRun` | 每 tier 的「准备 200 tick → 缩圈 `shrinkTicks(tier)`」时间轴，tier 6 缩到 0 后 FINISHED；`ring()` 给出当前（插值中的）圈；同 seed 同序列 |
| `PubbZoneDamage` | 每玩家累积圈外 tick；**每 20 tick（1 秒）结算一次**，伤害 = `PubbZoneExposure.damage(baseDamage(tier), 圈外 tick, 距圈边距离)`；进圈清零 |

**节奏决策**：旧版每 tick 按 `1%..3%` 施加，本实现把同一条曲线按「每秒一次、百分比作用于基础伤害」结算，
即 1 秒为最小结算单位；这样基础伤害 10（tier 1）在 100% 时是 10/s，tier 6 的 150 在 400% 时是 600/s（终局致命）。

**测试**（9 条）：准备→缩圈→升 tier、tier 1 收在 203、死斗归零后 FINISHED 且不再推进、圈只减不增、同 seed 同序列；
伤害每 20 tick 结算一次（1 秒 = +0.5% 时间）、进圈清零、时间+距离双项（10 格 +50%）、`forget/clear`、非法输入。

**尚未实现**：MC 侧适配（挂 tick、给玩家扣血、每 10 tick 重画粒子圈并画目标圈、bossbar）、`/pubbgame zone` 入口、
轰炸区状态机与实体、终局阶段（全图投放，无地形改动）。
### 13.1 MC 适配已接入（2027-01-02）

| 部件 | 实现 |
|---|---|
| `RimsZoneHost`（core） | `start/server tick/stop/status`：每 tick 推进 `PubbZoneRun`；对 arena 内每个玩家按 `Ring.containsBlock` 判内外、`distanceBeyond` 取距离、`PubbZoneDamage.observe` 结算，>0 时 `hurtServer(magic)`；每 10 tick 重画当前圈（SHRINK 时同时画目标圈）；结束自动清理 |
| 命令 | `/pubbgame zone`（随机 anchor + seed）、`zonestop`、`zonestatus` |
| 接线 | `ServerTickEvents.END_SERVER_TICK` 里在 map build 之后调用 |

**实机（26.4.1，jar `ffba39e4…`）**：

```
[RIMS] 毒圈已开始：seed=13400（准备 200 tick 后进入第 1 阶缩圈）
[RIMS] zone: tier=1 phase=PREPARE left=94 size=481
[RIMS] zone: tier=1 phase=SHRINK left=709 size=422     ← 15 秒后，圈已在缩
[RIMS] zone started: anchor=-34,-53 seed=13400
zonestop → 毒圈已停止 / zone: none
```

**尚未做**：bossbar（26.x 的 `ServerBossBar` 类名待查，本批用 `zonestatus` 代替）、轰炸区、终局阶段。
## 14. D6-c 完成：轰炸区与终局空投（2027-01-02）

| 类 | 职责 |
|---|---|
| `PubbBombRun`（纯） | 四态机 IDLE→PLANNING→WARNING→ACTIVE：圈 ≤24 格不排程；延迟 `random(0..1000)*(window-700)/1000+20`；警告 60 tick；投放 300 tick、每 7 tick 一发、落点 ±12、TNT/火球交替 |
| `PubbFinalDrops`（纯） | 全图落点（`-120..119` 两轴独立）、8 档权重（TNT20/凋灵头28/龙火球20/凋灵8/恶魂8/伤害8/漂浮8）、间隔 160→20 tick 衰减 |
| `RimsBombHost`（core） | 每 tick 推进两者并从 y=320 生成实体（TNT/火球/凋灵头/龙火球/凋灵/恶魂）；药剂两种尚未实现（日志提示） |
| 命令 | `/pubbgame bomb`、`final`、`drops` |

**实机（26.4.1，jar `83e32675…`）**：

```
[RIMS] 轰炸区已排程（圈够大，等待随机延迟后报时）。
[RIMS] drops: bomb=ACTIVE/0 final=off
[RIMS] 终局空投已开始：全图投放，间隔从 160 tick 递减至 20 tick。
kill @e[type=minecraft:tnt] → Killed 11 entities     ← 投放物确实在生成
```

**仍未做**：bossbar（26.x 无 `ServerBossBar`，需走 `CustomBossEvents`）、终局的两瓶药剂（`POTION` 带 `potion_contents`）。
### 14.1 bossbar 与药剂补齐（2027-01-02）

- **bossbar**：26.x 没有 `ServerBossBar`，改用 `server.getCustomBossEvents()` 的 `CustomBossEvent`（id `rims:zone`）；
  开圈时创建/复用、每 tick 用当前阶段剩余比例刷新进度、停止或死斗结束时 `removeAllPlayers` + `remove`，
  避免重载后堆积多个血条。
- **药剂**：终局的两瓶药水改为 `SPLASH_POTION` 实体 + `minecraft:potion_contents` 组件——
  伤害药水用 `Potions.HARMING`，漂浮药水用自定义 `MobEffectInstance(LEVITATION, 200, 0)`；同样从 y=320 下落。

实机：`/pubbgame zone` 后血条创建无异常（`zone started` 正常打印），`/pubbgame final` 正常开始投放。
（血条观感与药水命中需要玩家进服确认。）