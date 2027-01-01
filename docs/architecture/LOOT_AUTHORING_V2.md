# 战利品池作者格式 v2（Loot Authoring v2）

> 状态：已落地并实机装载验证（2027-01-01）　契约：`api.loot.LootTable` / `api.runtime.LootCatalog`（冻结）

## 1. 目标与边界

给运维/策划一个可手写的战利品池格式：档位（4）× 类别（9）× 类别内独立权重与堆叠数。**只定义与发布目录，不做掷取**——加权抽取、附魔/耐久修饰留给后续 `LootService`。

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

类别（9）：`weapon` `armor` `tool` `tactic` `material` `block` `food` `potion` `artifact`。**旧的 `ammo` 已并入 `material`**，写 `ammo` 会得到 `INVALID_CATEGORY`。

条目四形态（互斥，权重默认取 `defaults`）：

```jsonc
"rims:interfere_pollution"                                  // 字符串简写
{ "item": "minecraft:arrow", "count": [16, 32] }        // 物品 + 堆叠范围
{ "tag": "#rims:pubb/swords", "weight": 5 }             // 标签展开（同权）
{ "pool": "rims:pubb/rare/weapon_special", "weight": 2 } // 池引用
```

`count` 为整数或 `[min,max]`（闭区间，1..64，均匀取整），只影响“给几个”，不影响权重。

## 4. tags.json

```json
{ "schemaVersion": 1, "tags": { "rims:pubb/swords": ["minecraft:iron_sword"] } }
```

展开在编译前**按条目位置就地**进行：每个物品成为一条同权重、同 count 的条目，计入池条目上限。

## 5. 诊断码（节选）

`INVALID_JSON`、`DUPLICATE_KEY`、`INVALID_POOL_FILE`、`INVALID_SCHEMA_VERSION`、`INVALID_POOL_ID`、`EMPTY_POOL`、`TOO_MANY_ENTRIES`、`INVALID_WEIGHT`、`INVALID_COUNT`、`INVALID_ITEM_ID`、`INVALID_TIER`、`INVALID_CATEGORY`、`TIER_ID_MISMATCH`、`UNKNOWN_TAG`、`EMPTY_TAG`、`DUPLICATE_POOL`、`DANGLING_POOL_REFERENCE`、`LOOT_DIRECTORY_MISSING`、`LOOT_DIRECTORY_EMPTY`。

## 6. 发布与命令

- `LootCatalogHost` 原子发布 `LootTable`（catalog + 与条目一一对齐的 count 计划）；失败保留旧表与 generation。
- `LootTable.contentHash = sha256("rims.loot-table.v2" ‖ catalogHash ‖ 规范化 counts)`；冻结的 `LootCatalog` v1 未改。
- `/rimsloot list`（generation/池数/hash/每池条目数与 count 摘要）、`/rimsloot show <pool>`（逐条 id+weight+count）、`/rimsloot reload`（op 2）。
- 启动日志：`[RIMS] loot catalogue published: generation=… pools=… hash=…`。

## 7. 验证

- 门禁 `clean build verifyModuleBoundaries verifyPackaging` 通过，**201 项测试**（25 suites，0 失败）。
- 真实 Dedicated Server 装载旧数据转写后的 **40 个池**：`generation=1 pools=40 hash=69204dbc…`，无诊断。
- 权重守恒（转写试跑）：每池总变差距离 ≤7e-6，档位总量与旧表逐字节一致。

## 8. 已知缺口

1. 尚无掷取（`LootService`）：档位→类别→条目→修饰的运行时逻辑未实现。
2. 条目修饰（随机附魔/耐久/词条）无法表达，旧表的 `modifier` 目前在转写中被忽略。
3. `LootCatalog` 的权重上限 1,000,000，旧表十亿量级需按池缩放（转写脚本已按池缩放并给出 TVD）。