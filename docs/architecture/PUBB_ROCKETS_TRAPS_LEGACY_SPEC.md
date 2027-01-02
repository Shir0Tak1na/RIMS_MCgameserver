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