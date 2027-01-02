# PUBB 投射物 / 火箭筒 / 陷阱旧版规格（D7 前置 · 只读抽取）

> 批次：**D7 前置 — 投射物底座与武器规格**（只读）
> 来源：`main` @ `4985a3e1` 的 `data/pubb/function/item/rocket/*`、`data/pubb/function/projectile/*`（37 个）、
> `data/pubb/function/trap/*`（20 个）、`data/pubb/function/give/ext_rocket_*`。

## 1. 七种火箭筒（物品与发射）

| 物品 id | 载体 | 发射判定（主手示例） |
|---|---|---|
| `rims:rocket_emt` | `crossbow` | `items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:rocket_emt"}]` |
| `rims:rocket_shockwave` | 同上 | 同上，id 换 `shockwave` |
| `rims:rocket_purifier` | 同上 | 同上 |
| `rims:rocket_cobweb` | 同上 | 同上 |
| `rims:rocket_impact` | 同上 | 同上 |
| `rims:rocket_warp` | 同上 | 同上 |
| `rims:rocket_cluster` | 同上 | 同上 |

- 触发：玩家射击命中 `pubb:player/ext_shot` 时，`item/rocket/player/shot` 先清该进度，再按主手匹配；
  主手没匹配到就试副手（`fire_off`）。
- 手别记录：`#rx_hand rx_roll` = **1 主手 / 2 副手**。
- 消耗：`item/rocket/consume` 按 `#rx_hand` 把对应手的物品替换成空气（发射即消耗）。

## 2. 投射物底座（`function/projectile/*`）

火箭筒的弹体不是原版投掷物，而是**自绘的 `item_display`**：

```
spawn/<type>       新 pid（#next rx_pid 自增）→ 先杀 4 格内旧 firework_rocket
                   → summon item_display {Tags:["rims_proj","rims_proj_new"],billboard:"center"}
                   → 继承玩家 Rotation → 写 rx_owner=pid、rx_type=<编号>
                   → spawn/visual_apply → spawn/init_new → item/rocket/consume
spawn/bind_owner   把 pid 与发射者绑定（storage pubb:ext）
tick/fly|step|advance|trail   每 tick 位移、命中检测与拖尾
collision/query    命中查询；collision/entity_hit 实体命中
impact/<type>      分派到各火箭的效果；impact/begin|block_hit|fx|knockback 为共用部分
cleanup_owner      发射者离开/结束时清弹体；finish_expire 超时收尾
```

`rx_type` 编号（已确认部分）：**1 = emt、6 = warp、7 = cluster**；其余 2/3/4/5 应对应 shockwave/purifier/cobweb/impact，
需在 `spawn/<type>` 里逐条核对后补全。

## 3. 四种陷阱（`function/trap/*`）

| 子目录 | 用途 |
|---|---|
| `deploy/{dread,mine,pitfall,reveal}` | 放置入口 |
| `deploy/owner/{dread,mine,pitfall,reveal}` | 放置者归属记录 |
| `apply/{dread,mine,pitfall,reveal}` | 触发后的效果 |
| `tick/{armed,unarmed,trigger,scan_item,select_any,select_reveal}` | 待触发/武装/触发判定 |
| `cleanup/{owner,triggered}` | 离场与触发后的清理 |

**每种陷阱的规则表（触发半径、延迟、存续、一次性/持续、拆除规则、效果数值）尚未抽取**，
属下一批 D7-a-2；在没有规则表前不得实现（`NEEDS SPEC`）。

## 4. 与现有实现的差距

| 项 | 现状 |
|---|---|
| 武器归属（R-001） | ✅ `PubbProjectileWeapons` + `hitTool`，但只覆盖原版弹射物（箭） |
| 投射物实体 | ❌ 无：旧版是 `item_display` 自绘弹体，mod 侧还没有载体 |
| 命中分发 | ❌ 无：`impact/*` 未迁移 |
| 七种火箭筒 | ❌ 无 |
| 四种陷阱 | ❌ 无 |

## 5. D7 的计划

1. **D7-a-2（只读）**：逐条抄 `spawn/<type>` 的 `rx_type` 编号、`impact/<type>` 的效果规则（伤害/半径/方块变化/药水/击退/清理），
   以及四种陷阱的完整规则表。
2. **D7-b**：`PubbProjectile` 纯模型（位置/速度/寿命/命中判定/每弹一次效果）+ MC 载体（复用或替换 `item_display` 方案）。
3. **D7-c**：七种火箭筒逐个实现 + 测试；**D7-d**：四种陷阱。
## 6. D7-a-2 完成：逐条规则（2027-01-02）

### 6.1 `rx_type` 编号

| 编号 | 名称 | 编号 | 名称 |
|---:|---|---:|---|
| 1 | emt | 5 | impact（击退） |
| 2 | shockwave | 6 | warp |
| 3 | purifier | 7 | cluster |
| 4 | cobweb | | |

### 6.2 命中效果（`impact/*`）

| 类型 | 半径 | 伤害 | 效果 | 击退 |
|---|---:|---|---|---|
| emt | 7 | — | 范围内玩家**全背包掉落**、怪物掉落装备 | 有（cap x1400 / y450 / mult 1） |
| shockwave | 5 | 6.0 爆炸伤 | 缓慢 14/9、失明 14/0、黑暗 14/0 | 有（cap 1300 / 450 / 1） |
| purifier | 6 | — | **清除所有状态效果**（玩家与怪物） | — |
| cobweb | — | — | **515 行**，蛛网铺设（细节未抽，见 §7） | — |
| impact | 6（伤害）/ 8（击退） | 12.0 爆炸伤 | — | 有（cap 3000 / 900 / mult 5，风吹式） |
| warp | — | — | 把**发射者**传送回 `last_safe` 坐标 | — |
| cluster | — | — | 原地生成 4 个 TNT（fuse 60，向 ±0.3 x/z 分散、上抛 0.3） | — |

命中通用：`impact/begin` 先清飞行标记 → `impact/fx`（爆炸 emitter + end_rod + 按类型着色的 dust）→ 按 `rx_type` 分派 → `finish_expire` 收尾；
方块命中走 `impact/block_hit`（清飞行/直接命中标记后同样进 `begin`）。

### 6.3 四种陷阱（`trap/*`）

| id | 类型号 | 半径 | 效果 |
|---|---:|---:|---|
| mine | 1 | 2 | 生成末影水晶并立刻引爆（1 点 generic 伤害） |
| pitfall | 2 | 3 | 在 `y-5` 挖 7×7 的坑（跳过 `#pubb:trap_pit_protected`） |
| dread | 3 | 3 | 黑暗 42、失明 42、挖掘疲劳 42、反胃 42（均 amp 0） |
| reveal | 4 | 14 | 发光 40、缓慢 40 |

- 放置：`deploy/<type>` 分配 `#next rx_trap_id`，在落点 summon `marker`（标签 `rims_trap`、`rims_trap_unarmed`），
  写 `rx_trap_type`/`rx_trap_radius`/`rx_trap_age=0`，并用 `deploy/owner/<type>` 记录放置者（bossbar 标签 + tag）。
- 武装：`tick/unarmed` 每 tick `age++`，**20 tick** 后摘 `unarmed` 加 `armed`。
- 触发：`tick/armed` 按半径选人（reveal 用 `select_reveal`，其余 `select_any`），选中即 `tick/trigger` → `apply/<type>` → `cleanup/triggered`（清 owner 标签与 bossbar、kill 标记）。

## 7. 仍需抽取（NEEDS SPEC）

1. `impact/cobweb`（515 行）：蛛网页数的范围、替换哪些方块、是否保护 Arena 边界。
2. `warp` 的 `last_safe` 记账位置（每 tick 记？只在安全格记？）。
3. `impulse_target` / `knockback_wind_target` 的速度计算（`rx_cap_*`/`rx_mult` 的实际公式）。
4. `pitfall` 的 7×7 是水平范围还是含深度、`#pubb:trap_pit_protected` 标签内容。
## 8. D7-b 已实现：原版投掷物底座 + 七种命中（2027-01-02）

**载体改为原版投掷物**（维护者决定，替代旧版的 `item_display` 自绘）：

- 每发一枚 `Arrow`：`setNoGravity(true)`、`pickup = DISALLOWED`、`baseDamage = 0.01`（只为让实体命中触发 `AFTER_DAMAGE`）、
  `shootFromRotation(shooter, 2.5 格/tick)`、打标签 `rims_rocket_<type>`。
- 命中：`ServerLivingEntityEvents.AFTER_DAMAGE`（实体命中）与 `ServerEntityEvents.ENTITY_UNLOAD`（方块命中/消逝）两处，
  用 `RESOLVED` 集合保证**每发只结算一次**。

| 火箭筒 | 命中实现 |
|---|---|
| emt | 半径 7：玩家背包逐格落地（`ItemEntity`）+ 清空背包，实体击退 |
| shockwave | 半径 5：缓慢 14/**9**、失明 14、黑暗 14、6.0 爆炸伤、击退 |
| purifier | 半径 6：`removeAllEffects()` |
| impact | 半径 6 伤害 12.0 爆炸；半径 8 击退 |
| cluster | 4 个 `PrimedTnt`（向上 0.3、±0.3 x/z 分散） |
| warp | 发射者传送回 `(0.5,100,0.5)`（`last_safe` 仍是 NEEDS SPEC，暂用场地中心） |
| cobweb | **未实现**（515 行规则未抽），只记日志 |

命令：`/pubbgame rocket1..rocket7`（需玩家执行，控制台会拒绝）。

**未实机**：命令要求玩家朝向，本批只过了门禁（79 suites / 619 tests）与编译；实机待玩家进服。
## 9. D7-d 已实现：四种陷阱（2027-01-02）

| 类 | 职责 |
|---|---|
| `PubbTrapRules`（纯） | 四种陷阱的 `legacyType`（1..4）、半径（2/3/3/14）、`ARM_TICKS = 20`、item id 映射 |
| `PubbTrapField`（纯） | 放置/逐 tick 武装/按水平半径判定触发/**每陷阱只触发一次**/按放置者清理 |
| `RimsTrapHost`（core） | 在玩家脚下放置；每 tick 收集 arena 内非旁观/非创造玩家作为触发者；触发后按类型生效：mine 爆炸、pitfall 挖 7×7×1 坑（跳过基岩）、dread 黑暗/失明/挖掘疲劳/反胃 42、reveal 发光/缓慢 40 |
| 命令 | `/pubbgame trap1..trap4`（需玩家执行） |

**测试**（5 条）：四项规则与 20 tick 武装、武装前不触发、半径边界（mine 2/3、reveal 13）、单次触发后移除、owner 清理、非法输入。

**仍未做**：cobweb 火箭（515 行蛛网规则未抽，NEEDS SPEC）；陷阱的实机验证需要玩家。
## 10. cobweb 火箭补齐（2027-01-02）

`impact/cobweb` 的 515 行规则已抽清：

- **半径 4 的球体**，共 **257 个偏移**（与我们的球体生成完全一致：赤道 49、两极各 1）；
- 每个偏移独立掷 `random 1..100 ≤ 30` → **30% 放置蛛网**；
- 命中位置所在的方块若在 `#pubb:projectile_web_protected`（床岩、屏障、光源、命令方块、结构方块、各类箱子/熔炉/漏斗等容器、刷怪笼、强化深板岩，共 25 项）则跳过；
- 其余位置 `setblock … minecraft:cobweb replace`（含空气，形成蛛网云）。

实现：`PubbCobwebRules`（球体 257 偏移、30%、保护表）+ `PubbRocketHost` 的 COBWEB 分支（逐偏移查方块 id → 跳过保护 → 放蛛网）。
测试 4 条（球体层数、保护表、30% 比例、非法输入），D7 至此全部闭环。