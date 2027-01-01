# 战利品池作者格式 v2（Loot Authoring v2）

> 状态：池格式、条目修饰 v1（含 `enchant_curse` 诅咒）与修正后的附魔组已落地（2027-01-01）　契约：`api.loot.LootTable` / `api.loot.LootModifier` / `api.runtime.LootCatalog`（冻结）

## 1. 目标与边界

给运维/策划一个可手写的战利品池格式：档位（4）× 类别（9）× 类别内独立权重与堆叠数，条目可再带**抽取时修饰**（随机附魔/固定附魔/耐久/词条）。`LootCatalog` 仍只描述加权图；`LootTable` 在其上追加「每条目堆叠数」与「每条目修饰列表」两个抽取轴；`/rimsloot draw` 把抽取结果构造成真实 `ItemStack` 并应用修饰后发放。

## 2. 目录

```text
config/rims/loot/
  tags.json              # 可选，物品标签表
  pubb/rare/weapon.json  # 一个文件一个池；子目录仅供组织，池 id 来自文件内容
  pubb/rare.json         # 档位池（tier 字段，id = <ns>/<tier>）
  pubb/draw.json         # 顶池：引用各档位池
```

- 递归读取（深度 ≤8，不跟随符号链接），按相对路径排序；`tags.json` 仅在根目录被保留。
- 目录不存在 → `LOOT_DIRECTORY_MISSING`；存在但无池 → `LOOT_DIRECTORY_EMPTY`（**空目录不发布**，与物品包语义刻意不同）。

## 3. 文件格式

| 字段 | 版本 | 约束 |
|---|---|---|
| `schemaVersion` | 1 | 只能是 `1` 或 `2`；2 才允许下列 v2 字段 |
| `id` | 1 | 命名空间 id，≤256 |
| `entries` | 1 | 1..1024 条 |
| `defaults.weight` / `defaults.count` | 2 | 类别级默认值 |
| `tier` | 2 | `rare`/`epic`/`legendary`/`carepackage`；单独声明时 `id` 必须为 `<ns>/<tier>` |
| `category` | 2 | 九类之一；必须与 `tier` 成对，`id` 必须为 `<ns>/<tier>/<category>` |
| `modifiers` | 2 | 条目级可选数组，1..16 个修饰；见 §3.1 |

类别（9）：`weapon` `armor` `tool` `tactic` `material` `block` `food` `potion` `artifact`。**旧的 `ammo` 已并入 `material`**，写 `ammo` 会得到 `INVALID_CATEGORY`。

条目四形态（互斥，权重默认取 `defaults`）：

```jsonc
"rims:interfere_pollution"                                  // 字符串简写
{ "item": "minecraft:arrow", "count": [16, 32] }        // 物品 + 堆叠范围
{ "tag": "#rims:pubb/swords", "weight": 5 }             // 标签展开（同权）
{ "pool": "rims:pubb/rare/weapon_special", "weight": 2 } // 池引用
```

`count` 为整数或 `[min,max]`（闭区间，1..64，均匀取整），只影响“给几个”，不影响权重。

### 3.1 条目修饰 `modifiers`（v1）

`modifiers` 只能写在 `item` / `tag` 条目上：`tag` 展开后每个物品各带一份同样的修饰；`pool` 引用不能声明修饰（它抽取目标条目的自带修饰），写了得到 `INVALID_MODIFIER`。修饰按书写顺序依次应用，后写的覆盖同名附魔。

```jsonc
{ "item": "minecraft:diamond_sword", "weight": 3,
  "modifiers": [
    { "type": "enchant_randomly", "group": "#rims:weapon", "levels": [1, 3] },
    { "type": "enchant_curse", "group": "#rims:curse", "levels": [1, 1], "chance": 0.20 },
    { "type": "set_enchantments", "enchantments": { "minecraft:mending": 1 } },
    { "type": "set_damage", "range": [0.05, 0.95] },
    { "type": "set_components", "lore": ["RARE | 稀有"] }
  ] }
```

| type | 字段 | 约束 |
|---|---|---|
| `enchant_randomly` | `group`（必填，`#ns:path`）、`levels`（可选，整数或 `[min,max]`，默认 `[1,1]`） | 等级 1..255；展开时只保留与该物品兼容的附魔，不兼容重掷，最多 32 次，仍失败则跳过该修饰 |
| `enchant_curse` | `group`（可选，`#ns:path`，默认 `#rims:curse`）、`levels`（可选，同 `enchant_randomly`，默认 `[1,1]`）、`chance`（可选，小数 0.0..1.0，默认 `0.20`） | 独立伯努利判定 `random.nextDouble() < chance`；命中后只写与该物品 `canEnchant` 兼容的诅咒（不兼容重试 ≤32 次，仍失败则跳过并 `warn`）；`chance: 0` 永不出诅咒；**每件物品最多 1 个诅咒**——同条目多个 `enchant_curse`、或已有 `set_enchantments` 写了诅咒 id 时，后到的直接跳过 |
| `set_enchantments` | `enchantments`（必填，附魔 id → 等级 1..255） | 1..64 个；id 为小写命名空间 id；未知 id 跳过该修饰并 `warn` |
| `set_damage` | `range`（必填，`[min,max]`） | 两端 0.0..1.0 且 `min<=max`；按 `max_damage` 比例换算成 `DataComponents.DAMAGE`，无耐久物品跳过 |
| `set_components` | `lore`（必填，字符串数组） | 1..32 行，每行 ≤256 字符；写入 `DataComponents.LORE`，v1 只支持 `lore` |

未知 `type`、未知字段、`levels`/`range` 越界、`chance` 越界或非数字、`group` 语法错、`lore` 超限一律是 `INVALID_MODIFIER`，诊断路径指到该修饰元素，例如 `$.entries[0].modifiers[1]`。

### 3.2 附魔组（打包在 Mod JAR 的 data pack）

`rims-core` 资源新增 13 个**附魔 tag**（不是物品 tag）：`data/rims/tags/enchantment/{weapon,pickaxe,shovel,hoe,axe,bow,crossbow,trident,mace,armor,helmet,boots,curse}.json`，全部 `{"replace": false, "values": [...]}`。Fabric 模组 JAR 的 `data/` 会被服务端当作数据包加载，因此 `#rims:weapon`、`#rims:curse` 等组在真实服务器里可直接被 `enchant_randomly` / `enchant_curse` 引用。

旧手写数据包的三处真实缺陷在资源里被修正：

1. `silk_touch`、`fortune`、`mending`、`looting`、`sweeping_edge` 从未出现在任何 tag；
2. `armor` 含 `binding_curse`/`vanishing_curse`，诅咒与本组附魔混在一起；
3. 没有任何独立诅咒组，`enchant_curse` 无稳定默认目标。

本轮口径（负责人拍板）：`pickaxe`/`shovel`/`hoe` **有意**包含 `sharpness`/`fire_aspect`/`knockback`（工具能打出近战伤害，兼容性由 `canEnchant` 兜底）；`weapon` **删掉 `looting`**，因为 PUBB 只打 PvP、不需要掉落加成。

当前成员（`values` 均带 `minecraft:` 前缀）：

| 组 | 成员 |
|---|---|
| `weapon` | sharpness, fire_aspect, knockback, sweeping_edge, unbreaking, mending（**无 looting**） |
| `pickaxe` / `shovel` / `hoe` | efficiency, silk_touch, fortune, sharpness, fire_aspect, knockback, unbreaking, mending |
| `axe` | efficiency, sharpness, fire_aspect, knockback, silk_touch, fortune, unbreaking, mending |
| `bow` | power, punch, flame, infinity, unbreaking, mending |
| `crossbow` | quick_charge, multishot, piercing, unbreaking, mending |
| `trident` | loyalty, impaling, riptide, channeling, unbreaking, mending |
| `mace` | density, breach, wind_burst, unbreaking, mending |
| `armor` | protection, fire_protection, blast_protection, projectile_protection, thorns, unbreaking, mending（**不含诅咒**） |
| `helmet` | armor + respiration, aqua_affinity |
| `boots` | armor + feather_falling, depth_strider, soul_speed |
| `curse` | binding_curse, vanishing_curse（`enchant_curse` 的默认组，只含诅咒） |

## 4. tags.json

```json
{ "schemaVersion": 1, "tags": { "rims:pubb/swords": ["minecraft:iron_sword"] } }
```

展开在编译前**按条目位置就地**进行：每个物品成为一条同权重、同 count、**同修饰**的条目，计入池条目上限。

## 5. 诊断码（节选）

`INVALID_JSON`、`DUPLICATE_KEY`、`INVALID_POOL_FILE`、`INVALID_SCHEMA_VERSION`、`INVALID_POOL_ID`、`EMPTY_POOL`、`TOO_MANY_ENTRIES`、`INVALID_WEIGHT`、`INVALID_COUNT`、`INVALID_ITEM_ID`、`INVALID_MODIFIER`、`INVALID_TIER`、`INVALID_CATEGORY`、`TIER_ID_MISMATCH`、`UNKNOWN_TAG`、`EMPTY_TAG`、`DUPLICATE_POOL`、`DANGLING_POOL_REFERENCE`、`LOOT_DIRECTORY_MISSING`、`LOOT_DIRECTORY_EMPTY`。

## 6. 发布与运行时应用

- `LootCatalogHost` 原子发布 `LootTable`（catalog + 与条目一一对齐的 count 计划 + 对齐的 modifiers 计划）；失败保留旧表与 generation。
- `LootTable.contentHash = sha256("rims.loot-table.v3" ‖ catalogHash ‖ 规范化 counts ‖ 规范化 modifiers)`（修饰加入后编码变了，域串从 v2 升到 v3；旧 hash 不再复现，避免误判）；冻结的 `LootCatalog` v1 未改，修饰不进 catalog 哈希。
- `LootTable.draw` 只掷权重与数量，并返回命中条目的修饰列表；`RandomGenerator` 是唯一随机源，同种子可复现。
- `LootModifierApplier`（rims-core）把修饰应用到真实 `ItemStack`：附魔经服务端 `RegistryAccess` 的 `Registries.ENCHANTMENT` 解析，`#ns:path` 组按附魔 tag 取成员，兼容性用 `Enchantment.canEnchant`；未知附魔 id / 未知或空 tag / 无耐久条目一律跳过该修饰并 `LOGGER.warn`，不抛异常。
- 诅咒上限：应用前先解析该条目所有 `enchant_curse` 组的成员集，逐个修饰后按「物品现有附魔 ∩ 该集合」判定是否已有诅咒；已有则后到的 `enchant_curse` 直接跳过，`set_enchantments` 只跳过超额诅咒 id（其余 id 照写）。
- `/rimsloot list`（generation/池数/hash/每池条目数与 count 摘要）、`/rimsloot show <pool>`（逐条 id+weight+count，有修饰时追加修饰配方）、`/rimsloot reload`（op 2）。
- `/rimsloot draw [count]`：控制台/RCON 打印 `draw #n -> <id> x<count> [+mods]` 且不发放物品；玩家先构造并修饰 `ItemStack` 再进背包，满了掉落，每一份拆分堆叠都带同样的附魔/耐久/词条。
- 启动日志：`[RIMS] loot catalogue published: generation=… pools=… hash=…`。

## 7. 验证

- 门禁 `clean build verifyModuleBoundaries verifyPackaging` 通过，exit 0、`BUILD SUCCESSFUL`，**273 项测试**（34 suites，0 失败/错误/跳过；api 71、data 104、services 25、core 51、pubb 22）。
- `verifyModuleBoundaries`：`RFM-006 OK: 17 declared project dependency edges checked.`
- `verifyPackaging`：`Packaging verification PASSED`；`rims-0.1.0-m0.jar` 254,468 bytes（177 条目），SHA-256 `28a619e922b7e72add51c5c27c86b63d7234c159d96f91819f6149279f5a76d6`；13 个附魔 tag 与新增 class（含 `LootModifier$EnchantCurse.class`）全部登记在 `tools/ci/verify_packaging.py`。
- 数据测试直接读取 classpath 上的 13 个 tag 文件：`pickaxe`/`shovel`/`hoe` 含 `efficiency`+`silk_touch`+`fortune`+`sharpness`+`fire_aspect`+`knockback`，`weapon` **不含 `looting`**，`curse.json` 恰为 `binding_curse`/`vanishing_curse`，`armor`/`helmet`/`boots` 不含任何诅咒。
- 应用测试用假注册表注册 8 个附魔并绑定 `#rims:weapon`/`#rims:pickaxe`/`#rims:curse`：剑只出 weapon 组；镐只出 tool 组且 400 次抽取内到齐 efficiency/silk_touch/fortune；`set_damage` 落到 `DAMAGE`（1561 耐久的镐 0.5→781）；`set_components` 的 lore 生效；`enchant_curse` 100,000 次抽取命中率落在 0.20±0.002、`chance=0` 命中 0 次；两个 `enchant_curse`、以及 `enchant_curse`+`set_enchantments`(诅咒) 都只留 1 个诅咒；不兼容诅咒组 32 次重试后跳过且不抛异常；同种子可复现。


## 8. 旧数据转写（loot_source → v2）

`tools/loot/convert_legacy_offers.py` 把冻结数据包的 `loot_source/pubb/offers` 转成 v2 池：

```bash
python tools/loot/convert_legacy_offers.py \
  --source <legacy>/loot_source/pubb/offers \
  --out <dir>            # 生成 pubb/<tier>/<category>.json、pubb/<tier>.json、pubb/draw.json 与 conversion-report.json
```

- `ammo` 并入 `material`；`recipe` 形态折成 item + count；权重按池缩放进 1..1000000。
- 修饰映射：`set_count`→`count`、`set_damage`→`set_damage`、`set_enchantments`→`set_enchantments`、`set_components.minecraft:lore`→`set_components.lore`、`enchant_randomly`→按 tag 映射（`#rims:sword`/`#rims:melee_spear`→`#rims:weapon`，`#rims:shield`→`#rims:armor`）。
- 覆盖：**1465 条目 / 3202 个修饰实例**，已映射 3184；未映射 18 = `set_attributes` 16（神器属性修饰，v1 未支持）+ `toggle_tooltips` 1 + `#rims:fishing_rod` 1（模组暂无该附魔组）。

实机核对：转写结果在隔离服装载为 **40 个池**（`generation=1 pools=40`），控制台抽取输出形如 `draw #2 -> minecraft:coal x7`、`draw #4 -> minecraft:cobblestone_slab x16 [+lore[2]]`，说明 count 与修饰都生效。

## 9. 已知缺口

1. 档位/类别的概率编排（档位→类别→条目）仍由作者用池引用手工表达，无独立 `LootService`。
2. `set_components` v1 只支持 `lore`；自定义名称、属性修饰等尚未开放。
3. 修饰只作用于 `/rimsloot draw` 的发放路径；其他玩法模块按 id 自行构造物品时不会自动套用。
4. `LootCatalog` 的权重上限 1,000,000，旧表十亿量级需按池缩放（转写脚本已按池缩放并给出 TVD）。
