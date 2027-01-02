# PUBB 战利品分发旧版规格（D5 前置 · 只读抽取）

> 批次：**D5 前置 — 战利品分发规则抽取**（只读）
> 来源：`main` @ `4985a3e1` 的 `data/pubb/function/loot/*`（71 个函数）、`data/pubb/loot_table/*`
> （`tier/` 4 个、`roll/` 18 个、`offer/` 174 个、`draw/` 4 个）、`data/pubb/function/cfg/defaults.mcfunction`。
> 目的：把「容器里到底放什么、放几件、按什么概率」抽成可实现规格。

## 1. 参数（`cfg/defaults.mcfunction`，均可在局内调）

| 参数 | 默认 | 允许范围 | 含义 |
|---|---:|---|---|
| `cfg_loot` | **100** | 20..300 | 地面随机物资点数量（室内固定点不计入） |
| `cfg_tier1` | **60** | 10..90 | 起始档：Rare 的百分比 |
| `cfg_tier2` | **90** | 20..99 | 起始档：Rare+Epic 的累计百分比（余下为 Legendary） |
| `cfg_roof` | **50** | 0..100 | 地面点中下沉寻找「有顶空腔」的比例 |
| `cfg_roof_d` | **12** | 1..16 | 下沉搜索的最大深度 |

撒点参数是**硬编码**在 `loot/spawn.mcfunction` 的：圆心 `(-1, -1)`、`r² = 13456`（半径 116，覆盖 -117..115），
每 tick 落 1 个点（100 点约 5~7 秒）。

## 2. 地面物资链路

```
loot/spawn            清掉上一轮地面点与容器，设圆心/半径/数量
  → summon_point       每 tick 掷一次圆内点（dx,dz ∈ [-116,116]，dx²+dz² ≤ r²，圈外重掷不计数）
  → scatter_one        把标记送到 (x,320,z)，再 sink 沉到自然地表，转正为 loot_point
  → spread             统计点位，清掉旧 schedule
  → scan_start         按 cfg_roof% 抽中「下沉」的点（tag lscan），其余留在原地表
  → scan_tick/step     每 tick 下沉 1 格，找「有顶空腔」；超过 cfg_roof_d 就 scan_fail 升回地表
  → place_all          对每个 loot_point 放容器（place），然后 glow_all
  → settle (50t)       清装饰下落方块
  → ensure (60t)       点位没有容器就 fallback 补一个
```

**点位资格（sink/scan_step）**：落位格必须 `#minecraft:replaceable` 且不是水/岩浆；下方一格不能是空气、
不能是树叶；上方一格必须 `#minecraft:replaceable` 且不是水/岩浆；最后 `align xyz` 对齐方块角。

## 3. 容器配方（`loot_table/tier/*.json`，权威值）

| 档位 | 保证产出 | 随机件数 | 类别权重（合计 100） |
|---|---|---:|---|
| rare | `offer/rare/metal` ×1 | **14** | weapon 9、armor 10、tool 16、tactic 11、material 7、block 12、food 15、ammo 12、potion 8 |
| epic | `offer/epic/metal` ×1 | **16** | weapon 6、armor 13、tool 13、tactic 16、material 10、block 10、food 9、ammo 7、potion 16 |
| legendary | `offer/legendary/metal` ×1 | **18** | weapon 6、armor 11、tool 9、tactic 16、material 20、block 16、food 10、ammo 5、potion 7 |
| carepackage | `offer/carepackage/artifact` ×1 | 固定 3 池各 1 | supplies ×1、metal ×1 |

**每件物品的档位**（`loot_table/roll/<tier>/<category>.json`，单抽）：

| 起始档 | 同档 | 升一档 | 升两档 |
|---|---:|---:|---:|
| rare | 90% | 9%（epic） | 1%（legendary） |
| epic | 90%（且 epic 权重写成 9:1 的比例） | 10%（legendary） | — |
| legendary | 100% | — | — |

即：**先按 6:3:1 决定箱子的起始档，再对每一件独立按 90/9/1（rare）或 90/10（epic）决定它自己的档**。
`place` 函数里的注释「每次抽取独立以 10% 从下一档抽取」是早期近似说法，**以 loot_table 的权重为准**。

## 4. 容器外观与落位

- 容器是**潜影盒**：rare=`light_blue_shulker_box`、epic=`purple_shulker_box`、legendary=`orange_shulker_box`；
  自定义名 `RARE | 稀有` / `EPIC | 史诗` / `LEGENDARY | 传说`（颜色 #55FFFF / #C86BFF / #FFAA00）。
- 落位格必须仍可被替换（空气/水/花草），实心块就放弃——不挖墙；失败交给 `ensure` 的 `fallback` 再试一次。
- 已放置的容器在下一轮 `loot/spawn` 里被清掉（只清地面点，室内 `loot_indoor` 保留）。

## 5. 空投（`carepackage/*`）

`stand` 生成发光标记 → `snap_to_ground` 把标记送到 `(x,320,z)` 并逐格下沉到露天地表 → `place` 放容器；
`carepackage/drop|place_at|scan|glow|ensure` 负责落点、放置、发光与兜底。
（落点选择与频率在 `drop/*`，属 D6。）

## 6. 当前 Loot v2 的差距（D5 必须先解决）

| 项 | 旧版 | 当前 v2 |
|---|---|---|
| 档位池 | 有 `rolls`（14/16/18）+ 类别权重 + 保证金属 | `rims:pubb/<tier>` 只有**等权的类别引用**，无 rolls、无保证产出 |
| 每件升档 | 90/9/1 或 90/10 的独立抽 | 无；`rims:pubb/draw` 是一次 90/9/1 的**整箱档位**抽 |
| 类别 | 9 类（含 ammo） | 8 类：转换器把 `ammo` 并进了 `material` |
| 容器 | 潜影盒 + 原版 LootTable 字段 | 需由 mod 自己用 `LootCatalog` 抽取并填充容器 |

结论：**v2 的 40 个池是「类别池」，不是「容器配方」**。容器配方（件数/类别权重/保证产出/升档）必须由
D5 自己带上，不能从 v2 池推出来。

## 7. D5 的可实现输入与 NEEDS SPEC

**已确定**：容器配方（§3）、每件升档概率（§3）、撒点/落位/下沉/复核规则（§2）、容器外观（§4）、
`ensure`/`fallback` 的兜底语义、参数默认与范围（§1）。

**NEEDS SPEC**：
1. `loot/sink`（从 y=320 往下沉到地表）的完整判定（现只看到注释与 `snap_to_ground` 的部分实现）。
2. `glow_all` 的发光机制（team/tag 与粒子）是否要迁移——纯表现，可后置。
3. `offer/*/metal` 的具体物品与权重（铜/铁/金锭三选？需逐档抄表）。
4. `carepackage/drop` 的落点选择与触发频率（属 D6 的空投调度）。
5. 容器槽位分配：原版 LootTable 填 27 格、装不下即丢；v2 是否要改为「装不下就掉落在容器旁」需要决策。
## 8. D5-b 已实现：容器配方与纯填充模型（2027-01-02）

| 类 | 职责 |
|---|---|
| `PubbLootRecipes` | 4 个容器配方（rare/epic/legendary/carepackage）逐条转写：件数 14/16/18、9 类权重、保证金属表（含每档的件数区间与权重）、空投的 3 个固定池；`mergedWeights()` 把 ammo 并进 material（19/17/25）；`itemTier(start, roll)` 复刻每件 90/9/1、90/10、100% |
| `PubbLootDistributor` | `startTier(seed, 60, 90)` 抽起始档；`fill(recipe, tier, seed)` 用同一 seed 决定保证金属（物品+件数）与每件的类别/档位；输出 `Fill{guaranteed, rolls}`，`rolls` 是 `rims:pubb/<tier>/<category>` 池 id 列表；`CONTAINER_SLOTS = 27` 与 `fitsContainer()` |

**测试**（7 条）：配方数值（14/16/18、100 权重、material 19/17/25、四档金属、空投 3 池）、
20000 次类别分布贴合合并权重、起始档 60/30/10、同 seed 同 Fill、件数与容量（15/19/3）、
保证金属落在件数区间、每件档位分布 90/9/1 与边界、非法输入。

### 8.1 还没做（D5-c）

1. **世界侧填充**：`Fill.rolls` 的每个池 id 调 `LootCatalog` 抽一件 → `ItemStack`（复用 `LootModifierApplier`）→ 放进潜影盒的 27 格；`guaranteed` 直接给物品。
2. **容器放置**：潜影盒三色 + CustomName（§4），以及 `/pubbgame loot` 单点命令。
3. **实机**：放 1~3 个容器开箱核对，再决定是否接 `loot/spawn` 的撒点链路。
4. **决策**：装不下时的处理（原版丢、v2 可改为掉在容器旁）。
### 8.2 D5-c 已实现：世界侧放置与填充（2027-01-02）

| 类 | 职责 |
|---|---|
| `RimsLootChestHost`（`rims-core`） | 在 `rims:arena` 的地表上放潜影盒并按 `Fill` 填充：保证金属直接给物品，`rolls` 的每个池 id 走 `LootTable.draw` + `LootModifierApplier` 变 `ItemStack`；`CONTAINER_SLOTS=27`，**装不下直接丢弃**（与原版一致，维护者决定）；返回 `Placed(x,y,z,tier,filled,overflow)` |
| `/pubbgame loot` / `lootall` | 单箱（随机档，60/90 抽档）与三箱（rare/epic/legendary 各一，x=0/4/8） |

**放在 core 而不是 pubb 的原因**：`games:pubb` 只能依赖 `rims-api`，而实例化物品需要 `LootModifierApplier`（core 内包级私有）与物品注册表。配方与纯模型仍在 pubb。

**实机（2027-01-02，26.4.1，jar `83e19a28…`）**：

```
[RIMS] 已放置物资箱：RARE @ 0,100,0 filled=15 overflow=0
[RIMS] 已放置物资箱：EPIC @ 4,100,0 filled=17 overflow=0
[RIMS] 已放置物资箱：LEGENDARY @ 8,66,0 filled=19 overflow=0
```

- 件数与配方一致（1+14 / 1+16 / 1+18）；地表吸附在三种高度上都正确（y=100/100/66）；
- 三色探针（`if block … light_blue|purple|orange_shulker_box`）全部命中；
- `data get block` 读出真实内容：每箱 1 件保证金属 + 带 lore/组件的物品（如「迟滞陷阱。Dread Mine」），
  说明 v2 池 → `LootCatalog` → `LootModifierApplier` 的整条链路**第一次真机开箱成功**。

**已知差异**：26.x 的 `BaseContainerBlockEntity` 没有公开的 `setCustomName`，所以箱子没有旧版的
`RARE | 稀有` 名称；颜色已经能区分档位，名称留待后续（或通过组件重写）。