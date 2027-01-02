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

`modifiers` 只能写在 `item` / `tag` 条目上：`tag` 展开后每个物品各带一份同样的修饰；`pool` 引用不能声明修饰（它抽取目标条目的自带修饰），写了得到 `INVALID_MODIFIER`。修饰按书写顺序依次应用，后写的覆盖同名附魔；唯一例外是 `enchant_curse`——它在所有普通附魔修饰（`enchant_randomly` / `set_enchantments`）之后统一执行，因此诅咒判定看到的是物品**最终**的附魔集合。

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
| `enchant_randomly` | `group`（必填，`#ns:path`）、`levels`（可选，整数或 `[min,max]`，默认 `[1,1]`） | 等级 1..255；**有放回**地从整组抽成员，兼容性只问 `Enchantment.canEnchant`（**不检查互斥**，保护与爆炸保护可共存）；最多 32 次，仍失败则跳过该修饰；失败按 `EnchantOutcome` 分三类且命令/日志可区分：组为空 `GROUP_EMPTY`（不消耗随机）、组内无兼容成员 `NO_COMPATIBLE`、有兼容成员但 32 次未抽中 `EXHAUSTED`（不得记成“不兼容”） |
| `enchant_curse` | `group`（可选，`#ns:path`，默认 `#rims:curse`）、`levels`（可选，同 `enchant_randomly`，默认 `[1,1]`）、`chance`（可选，小数 0.0..1.0，默认 `0.20`） | 独立伯努利判定 `random.nextDouble() < chance`（`chance: 0` 永不出诅咒）；命中后只写与该物品 `canEnchant` 兼容的诅咒（不兼容重试 ≤32 次，仍失败则跳过并 `warn`）；**全局诅咒判定**：诅咒集合取服务端附魔注册表的 `minecraft:curse` tag，解析不到或为空时才退回 `#rims:curse` 组并 `warn`；物品**最终**附魔集合含任一诅咒即跳过本次诅咒；每件物品最多 1 个诅咒 |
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
- `LootModifierApplier`（rims-core）把修饰应用到真实 `ItemStack`：附魔经服务端 `RegistryAccess` 的 `Registries.ENCHANTMENT` 解析，`#ns:path` 组按附魔 tag 取成员，兼容性用 `Enchantment.canEnchant`（**只问兼容性，不检查互斥**）；未知附魔 id / 未知或空 tag / 无耐久条目一律跳过该修饰并 `LOGGER.warn`，不抛异常。
- 失败语义（L-01）：`enchant_randomly` 每次返回一个 `EnchantOutcome`（`APPLIED` / `NO_REGISTRY` / `GROUP_UNRESOLVED` / `GROUP_EMPTY` / `NO_COMPATIBLE` / `EXHAUSTED` / `UNKNOWN_ENCHANTMENT` / `CURSE_PRESENT`），`LootModifierApplier.Applied` 按应用顺序记录失败项与首个失败原因；`/rimsloot draw` 在应用列表后追加 `[!<modifier> -> <原因>]`，日志用同一原因的长句。有放回随机与 32 次上限保持不变，没有改成“先建候选集再抽”；`EXHAUSTED`（有兼容成员但 32 次未抽中）与 `NO_COMPATIBLE`（组内无兼容成员）是两种不同结论。
- 诅咒上限（L-02 方案 B：全局诅咒）：`enchant_curse` 在所有普通附魔修饰之后执行；诅咒集合由 `EnchantmentTags.CURSE`（`minecraft:curse`）经服务端 `RegistryAccess` 解析，解析不到或为空时才退回 `#rims:curse` 并 `warn`（每次 draw 至多一条，不是每个修饰一条）。判定看物品的**最终**附魔集合：已有任一全局诅咒即跳过本次诅咒，最多 1 个；`set_enchantments` 只跳过超额诅咒 id（其余 id 照写）。`#rims:curse` 只是 fallback，不再是诅咒语义的唯一依据。
- `/rimsloot list`（generation/池数/hash/每池条目数与 count 摘要）、`/rimsloot show <pool>`（逐条 id+weight+count，有修饰时追加修饰配方）、`/rimsloot reload`（op 2）。
- `/rimsloot draw [count]`：控制台/RCON 打印 `draw #n -> <id> x<count> [+mods] [!失败修饰 -> 原因]` 且不发放物品；玩家先构造并修饰 `ItemStack` 再进背包，满了掉落，每一份拆分堆叠都带同样的附魔/耐久/词条。
- 启动日志：`[RIMS] loot catalogue published: generation=… pools=… hash=…`。

## 7. 验证

- 门禁 `clean build verifyModuleBoundaries verifyPackaging` 通过，exit 0、`BUILD SUCCESSFUL`，**450 项测试**（56 suites，0 失败/错误/跳过；api 118、data 104、services 25、core 181、games/pubb 22）。
- `verifyModuleBoundaries`：`RFM-006 OK: 17 declared project dependency edges checked.`
- `verifyPackaging`：`Packaging verification PASSED`；`rims-0.1.0-m0.jar` 362,934 bytes（218 条目，183 个 class，230 项检查全 PASS），SHA-256 `eab06e4f6dbba3fb3184e01b68feba49ca048cb7855d9d2911d608e25755efea`；13 个附魔 tag 与全部新增 class（含 `LootModifier$EnchantCurse.class`、`EnchantOutcome.class`、`LootModifierApplier$CurseSet.class`、`LootModifierApplier$Skip.class`）登记在 `tools/ci/verify_packaging.py`。
- 数据测试直接读取 classpath 上的 13 个 tag 文件：`pickaxe`/`shovel`/`hoe` 含 `efficiency`+`silk_touch`+`fortune`+`sharpness`+`fire_aspect`+`knockback`，`weapon` **不含 `looting`**，`curse.json` 恰为 `binding_curse`/`vanishing_curse`，`armor`/`helmet`/`boots` 不含任何诅咒。
- 应用测试用假注册表注册附魔并绑定 `#rims:weapon`/`#rims:pickaxe`/`#rims:curse`：剑只出 weapon 组；镐只出 tool 组且 400 次抽取内到齐 efficiency/silk_touch/fortune；`set_damage` 落到 `DAMAGE`（1561 耐久的镐 0.5→781）；`set_components` 的 lore 生效；`enchant_curse` 100,000 次抽取命中率落在 0.20±0.002、`chance=0` 命中 0 次；同种子可复现。
- L-01/L-02 回归（本轮新增）：全局诅咒——物品已有 `minecraft:curse` 里、但不在 `#rims:curse` 里的诅咒时 `enchant_curse` 不再追加；已有 2 个诅咒仍不追加；绑定 `minecraft:curse` 时以它为准（只有 `#rims:curse` 知道的诅咒不构成全局诅咒）；不绑定时退回 `#rims:curse` 且每次 draw 只 warn 一条；`enchant_curse` 在 `set_enchantments` 之后执行，后者先占掉唯一诅咒位。失败语义——组空（0 次随机）/ 组内无兼容（32 次后 `NO_COMPATIBLE`）/ 有兼容但 32 次未抽中（`EXHAUSTED`，标签不含“compatible”）三者可区分，`/rimsloot draw` 的 `[!…]` 与日志措辞分别锁定。互斥忽略——`blast_protection` 的 `exclusiveSet` 指向 `protection`，两者仍同时写在同一条目上。


## 8. 旧数据转写（loot_source → v2）

`tools/loot/convert_legacy_offers.py` 把冻结数据包的 `loot_source/pubb/offers` 转成 v2 池：

```bash
python tools/loot/convert_legacy_offers.py \
  --source <legacy>/loot_source/pubb/offers \
  --out <dir>            # 生成 pubb/<tier>/<category>.json、pubb/<tier>.json、pubb/draw.json 与 conversion-report.json
```

- `ammo` 并入 `material`；`recipe` 形态折成 item + count；权重按池缩放进 1..1000000。
- 修饰映射：`set_count`→`count`、`set_damage`→`set_damage`、`set_enchantments`→`set_enchantments`、`set_components.minecraft:lore`→`set_components.lore`、`enchant_randomly`→按 tag 映射（`#rims:sword`/`#rims:melee_spear`→`#rims:weapon`，`#rims:shield`→`#rims:armor`）。
- 覆盖：**1465 条目 / 3203 个修饰实例**，已映射 3186；未映射 17 = `set_attributes` 16（神器属性修饰，v2 未支持，见 §9）+ `toggle_tooltips` 1。
  （2027-01-02 复算：补上 `data/rims/tags/enchantment/fishing_rod.json` 后，原先的第 18 项 `#rims:fishing_rod` 已映射，故 3202/3184/18 变为 3203/3186/17。）

实机核对：转写结果在隔离服装载为 **40 个池**（`generation=1 pools=40`），控制台抽取输出形如 `draw #2 -> minecraft:coal x7`、`draw #4 -> minecraft:cobblestone_slab x16 [+lore[2]]`，说明 count 与修饰都生效。

### 8.1 复现与导入（2027-01-02）

```bash
# 1. 从冻结数据包（main 的 loot_source/pubb）重新生成，并断言上表数字
python tools/loot/verify_conversion.py

# 2. 生成到指定目录
python tools/loot/convert_legacy_offers.py --source <legacy>/loot_source/pubb/offers --out <dir>

# 3. 导入服务器：把整个 pubb/ 子树拷进 config/rims/loot/
cp -r <dir>/pubb <server>/config/rims/loot/
```

- **源固定**：`main` 分支的 `loot_source/pubb`（与工作区里 `_tmp_lootsrc/loot_source/pubb` 逐字节相同）；`verify_conversion.py` 默认从 `git archive main` 取源，不依赖工作区副本。
- **布局可用**：加载器用 `Files.walk(root, MAX_DEPTH=8)`，所以 `pubb/<tier>/<category>.json` 的嵌套目录会被读到；`LootStarterPack` 只在 `config/rims/loot` 不存在时播种示例池，目录已存在则原样加载。
- **实机证据（2027-01-02，26.4.1 专用服）**：导入 40 个池后 `[RIMS] loot catalogue published: generation=1 pools=40 hash=771ede39…`，没有 rejected/problems 行。
- **产物**：`conversion-report.json` 现在带 `pools`/`entries`/`poolsWithModifiers`/`rows`（每个 tier×category 的条目数、带修饰数、带 count 数）以及 `stats`/`unmapped`/`tag_misses`，可直接作为证据归档。
- **仍未入库**：40 个生产池文件不入仓库，采用「外部导入流程 + 可复现脚本」；这对应计划案的 D-Loot 决策，切换为「仓库内置」只需把 `pubb/` 提交到固定路径并在构建时复制。

## 9. 已知缺口

1. 档位/类别的概率编排（档位→类别→条目）仍由作者用池引用手工表达，无独立 `LootService`。
2. `set_components` v1 只支持 `lore`；自定义名称、属性修饰等尚未开放。
3. 修饰只作用于 `/rimsloot draw` 的发放路径；其他玩法模块按 id 自行构造物品时不会自动套用。
4. `LootCatalog` 的权重上限 1,000,000，旧表十亿量级需按池缩放（转写脚本已按池缩放并给出 TVD）。
