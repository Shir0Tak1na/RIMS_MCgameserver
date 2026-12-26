# PUBB战利品表重构：实现与验收

> 日期：2026-12-24。适用 Minecraft Java 26.3、数据包格式 121.0。本文记录 `main` `350dc16` 之后的战利品表重构；该改动已提交并推送到 `origin/main`，**版本串仍是 0.9.1，没有升版**。改动已同步到 Shrimp and Ryu 存档的 live 数据包，已通过静态检查与隔离服务端动态验证；真实客户端整局验收至此尚未进行。本文反映用户最终澄清后的逐次抽取升档语义，早先整箱升档的实现与验证已由本轮替换。

## 结论与范围

- 地面物资和空投由 `loot_source/pubb/` 的源数据生成原生静态战利品表。以后优先改源权重、条目或方案，不直接维护深层引用 JSON。
- 四档为 `rare`、`epic`、`legendary` 与不升档的特殊档 `carepackage`；物品提示另标 `artifact`（红色空投神器）与 `legacy`（青色遗物）。`legacy` 不是第五个抽取档。
- 十类别为 `weapon`、`armor`、`tool`、`tactic`、`material`、`block`、`food`、`ammo`、`potion`、`artifact`。弹药独立成类；每类在各档有独立的权重与候选池。
- **升档发生在每个类别池的每一次抽取，不是整箱／整套奖励共用一个最终档位。** 外层仍按起始档的类别权重决定本次抽到哪一类，再由该次的随机门决定读取起始档或更高档的同类 offer。`rare` 起始的某次 roll 先以 10% 读 `epic` 同类，再以 10% 读 `legendary` 同类，故该次为 rare:epic:legendary = 90:9:1；`epic` 起始为 90:10 的 epic:legendary；`legendary` 固定；`carepackage` 完全不升档。这里的 90:9:1／90:10 是**单次抽中类别之后的最终档条件概率**，各次 roll 相互独立。
- 箱子起始档仍由既有可调 `cfg_tier1`／`cfg_tier2` 在发箱时决定（默认 6:3:1，另有 5:4:1／7:2:1 等预设）。颜色、名字、`lt_*` 标签只标记起始档，不再表示一个整箱最终档，也不试图预测某一箱里各次 roll 的最终档。

## 一次发箱到一件物品

```
容器 LootTable、pubb:loot/test 或旧别名
  → pubb:draw/<起始档>      rare/epic：按起始档 rolls、类别权重与 empty 抽每个格位
      └→ pubb:roll/<起始档>/<类别>  该次 roll 的独立档位门，换同类别更高档 offer
           → pubb:offer/<最终档>/<同类别>  候选权重；直接物品或 tint 配方引用
               → pubb:tint/<配方>  普通三档逐件异色判定；或物品本体表
  → legendary/carepackage 无升档：直接进入 pubb:tier/该档；carepackage 再另加一次赠礼
```

- `pubb:draw/rare` 与 `pubb:tier/rare` 同样有 25 次 roll，`draw/epic` 与 `tier/epic` 同样有 29 次；两档 draw 的每个语义类别条目以同一权重引用 `pubb:roll/<起始档>/<类别>`，另保留同权的 empty。类别若被抽中，入口档固定只按该类别抽；不会升到另一类别。
- 每个 `pubb:roll/rare/<类别>` 是单池 `rolls:1`，候选为该类别的 `offer/rare`、`offer/epic`、`offer/legendary`，归一整数权为 **90／9／1**；每个 `pubb:roll/epic/<类别>` 只有 `offer/epic`、`offer/legendary`，为 **9／1**。合计 10 个普通类别 × 2 个可升起始档 = **20 张 roll 路由**。这些比例由 `loot_source/pubb/upgrade.json` 的 1/10 与 `tools/build_loot.py` 的分数运算推导并取整数，不手写魔法数字。
- `pubb:draw/legendary` 与 `pubb:draw/carepackage` 保持无升档的一层转发（到各自的 `pubb:tier/*`）。`pubb:tier/rare|epic|legendary` 是不升档的原生整档内容表；`tier/carepackage` 另加一次赠礼。`raw tier` 也供 SWON 直接引用，不许改回走 draw。
- `pubb:loot/place` 与 `pubb:loot/fallback` 只保留起始档阈值与箱色／名称，挂 `pubb:draw/rare|epic|legendary`，不再执行升档或写最终标签。旧的 `pubb:loot/promote_rare`、`promote_epic` 已删除，全包无引用。`pubb:loot/test` 三个测试箱挂 `draw/rare|epic|legendary`，实际打开时才生成，同箱可混档；不是提前整箱定档。
- `cfg/defaults` 的默认 `cfg_tier1=60`、`cfg_tier2=90` 保持起始 6:3:1；`cfg` 预设、玩家可调逻辑、菜单起始档百分比都未改。不要用固定阈值替代现有 cfg；这轮升档在每次 roll 的 `roll/*` 表内，故改阈值只影响起始档分布。

### 各档抽数与内容

| 档 | 旧名／入口 | 普通类别 roll 数 | 额外内容 |
|---|---|---:|---|
| `rare` | `pubb:poor` | 25 | 无 |
| `epic` | `pubb:medium` | 29 | 无 |
| `legendary` | `pubb:rich` | 30 | 无 |
| `carepackage` | `pubb:care_package` | 8 | 第二池固定追加一次 `pubb:gift/carepackage` |

普通三档十类都有权重；`carepackage` 不含 `armor`，另有神器等特殊候选及赠礼，不按普通档改。每档的 roll 数与各类权重、空权均在 `loot_source/pubb/tiers/<档>.json`；每类具体候选在 `loot_source/pubb/offers/<档>/<类别>.json`。权重为整数相对权，只在同层竞争。

## 数据分层与修改入口

| 想改的事 | 源文件 | 说明 |
|---|---|---|
| 某档总共抽几次 | `loot_source/pubb/tiers/<档>.json` 的 `rolls` | 同档 `draw` 沿用这些 rolls；raw tier 不改 |
| 某档类别总概率、空手率 | 同文件的 `categories[].weight`、`empty_weight` | 同层竞争；不要手改生成后的 `draw/*.json` 或 `tier/*.json` |
| 某档某类物品权重／增删候选 | `loot_source/pubb/offers/<起始档>/<类别>.json` | 条目含完整物品组件和 modifier；升级到上档时读**上档同类别**的 offer |
| 升档率 | `loot_source/pubb/upgrade.json` | `1/10` 分子／分母驱动 roll 路由；按 90:9:1 与 9:1 的整数化结果见 `check_loot.py`。只有 rare 可同次连升，carepackage 不参与 |
| 稀有度／类别颜色、双语文案 | `loot_source/pubb/rarity.json`、`categories.json` | 生成器写两行独立 Lore，稀有度粗体、类别常规；详见下文 |
| 异色材料／异色食物的变体 | `loot_source/pubb/tint.json` | 材料 16 个 `tainted` 变体；食物 21 基础 × `quick`／`hearty`／`odd` 三态；只做显式映射 |
| 普通三档异色配方与数量范围 | `loot_source/pubb/recipes.json` | 197 条；`original` 是选中后未异色模板，变体从 `tint.json` 取 |
| 空投额外赠礼 | `loot_source/pubb/gift.json` | 异色材料／迅食／丰食／奇食四族；选 2 或 3 个不同族，每族选 1 个变体，给 1～2 件 |
| 物品本体（基础物品、名称、Lore、组件） | `data/pubb/loot_table/{artifact,food,item,tainted}/...` 与对应根表 | 不在生成器清理重写范围；仍供直取、offer／tint 引用；不要只改生成副本 |

**不要手改** `data/pubb/loot_table/{draw,offer,roll,tier,tint,gift}/`、四个 `pubb` 兼容根表或三个 `opencase` 根表；`tools/build_loot.py` 会按源重写并删除已退役的生成文件。改源后固定流程：

1. `python tools/build_loot.py` — 从 `loot_source/pubb` 重建 **286** 张生成表（原 266 + 20 roll 路由）。
2. `python tools/build_loot.py --check` — 只查源与生成一致，不改文件。
3. `python tools/check_loot.py` — 校验生成一致、引用、双行印章、异色配方、升档路由与赠礼，以及容量告警。
4. `python tools/check_pack.py .` — 全包函数引用、宏、JSON 静态检查。

生成顺序与缩进固定、无时间戳，可复现。不要拿静态检查代替服务端实际加载。

## 异色与空投赠礼

- **普通三档异色是选中原物后的逐件判定，不是独立奖池。** 每个 `pubb:tint/<配方>` 的单池 `rolls` 为整数均匀 min..max：每件在原物模板与显式变体之间抽；抽几件由同一配方决定。材料原物权 9、唯一异色变体权 1 → 每件 1/10 变 `tainted`；食物原物权 27、迅食／丰食／奇食各权 1 → 每件 1/10 变异色，变后三态各 1/30。件数不因异色改变。一次 roll 只抽一件，不能把多件配方写成只掷一次 10%。
- 会出现同配方一部分原物、一部分异色；旧独立异色食物随机旁路不再被普通池抽出。异色食物直取 function 与本体表保留，每次直接给 1 件成品。
- **空投不走普通 10% 异色。** 普通 8 抽后固定追加 `gift/carepackage`：四族互不相交，无放回选 2 或 3 族（暂定等概率），每族等权选一个变体，给 1～2 件。整数权重由生成器按源分母精确放大。每件赠礼提示只标类别。
- `offers/<档>/<类>.json` 决定该档该类候选权重与配方引用；`recipes.json` 决定选中该配方后原物／变体概率和件数。改候选权重不会自动重算异色概率；检查器逐条核对。

## 提示、兼容与旧资源

- 普通三档：`rare` 淡蓝 `#55FFFF`、`epic` 紫 `#C86BFF`、`legendary` 橙 `#FFAA00`。每条直接物品 offer 写**两行**独立 Lore：第一行稀有度如 `RARE | 稀有`（`bold:true`、`italic:false`），第二行类别如 `Weapon | 武器`（`bold:false`、`italic:false`）；两行各用本表颜色，接在物品原有 Lore 之后。检查器逐条核对文字、颜色、粗体、斜体、顺序并拒绝旧合并印章。堆叠数量恢复详见下节。
- `artifact` 类在普通档也标神器红色口径，不写成普通三档稀有度；`carepackage` 普通物品只标类别，其神器候选保留 `ARTIFACT | 神器` 或 `LEGACY | 遗物` 稀有度行并另起类别行；赠礼变体只标类别。`legacy` 是物品稀有度标记（青色 `#00E5C7`），不是档位，也不参与升档。
- 旧 PUBB 顶层 id 均一层转发：`pubb:poor→pubb:draw/rare`、`pubb:medium→pubb:draw/epic`、`pubb:rich→pubb:draw/legendary`、`pubb:care_package→pubb:draw/carepackage`。`opencase:poor|medium|rich` 同样转发到三个 `pubb:draw/*`，`data/opencase/loot_table/` 只留 3 张转发。旧 163 张拷贝、深层旧 id、`bonus`、数字 `pN` 池已退役。旧地图通过这些根入口会立刻使用逐次抽取新规则，并非冻结快照。
- 7 个现用结构 NBT 的内嵌 `LootTable` 已从旧 `opencase` 根迁到 canonical `pubb:draw/*`：`endfield`、`iceground`、`kindom`、`mountain`、`pond`、`sand`、`snowdin`。已生成存档区块的 `.mca` 没有逐区块解压扫描；旧顶层 `opencase` 转发留给其它外部旧引用。命令或动态方硬编码已删的旧深层 id 不在静态兼容承诺内；`check_loot.py` 的 `inbound0` 仅信息，不自动删除命令直取／NBT 等图外入口。
- **SWON 有意不参与逐抽升档。** `swon:arena/loot_loop` 独立按 10:5:2 选起档后直接挂 `pubb:tier/rare|epic|legendary`，保持原概率与内容。不要改成 `draw/*` 或旧 `pubb:poor|medium|rich`，否则会开始逐次抽取升档并改变 SWON 的分布。

## 继承的最终修正：堆叠数量与双行提示

用户报告第一次重构生效后所有数量都是 1，并要求稀有度、类别分两行各自配色且稀有度加粗。这两项已修正并在本轮重建时保留。

- **根因**：抽取源时对非异色家族条目调用 `strip_count(e)`，删除原 `minecraft:set_count` modifier 却没有把数量记入 offer；原表大量固定或均匀数量（风弹 8、木板 16～32、金苹果 3 等）全落为默认 1。
- **恢复**：从重构前 243 张表重新提取直接物品候选，保留原 modifier 顺序、基础物品、组件和相对权重，写回 offers 后再生成。1769 条直接物品 offer 保留 **642 条显式 `set_count`**（188 条显式 1、454 条上界大于 1，共 25 种规格）。按不同数量规格拆分后 offer entry 为 **1966**（含 197 条 tint 配方引用）；拆条后权重重新归一，普通三档总期望件数与原表一致。
- **双行印章**：`tools/build_loot.py` 的 `stamp()` 先写稀有度行再写独立类别行；如淡蓝粗体 `RARE | 稀有` 下一行浅蓝常规 `Block | 方块`。原物品 Lore 在两行前；普通空投／赠礼只标类别，空投神器／遗物稀有度行仍另起。`check_loot.py` 对每段连续印章校验并拒绝旧合并单行。
- 数量与提示修正的上一轮隔离复验记录（旧整箱实现时期）在数量上有效：75 次旧 `draw/*` 与 `tier/*` 出货，2746 个掉落实体、318 个 `count>1`、最大 21，全部印章匹配。本轮重新验证见下；这些旧采样不再用于证明升档分布。

## 最终静态检查（2026-12-24）

| 检查 | 结果 |
|---|---|
| `python tools/build_loot.py --check` | exit 0：`loot source OK: 286 generated tables match source` |
| `python tools/check_loot.py` | exit 0：owned_generated 286、tables 463、refs 385、graph_edges 385、max_depth 6、inbound0 153、offer_entries 1966、tint_recipes 197、draw_gates 4、**roll_routes 20**、gift_variants 79／families 4／combinations 10／entries 79；原三条容量 WARN 不变 |
| `python tools/check_pack.py .`（repo） | exit 0：函数 **1810**、被检查引用 **6619**、宏行 **491**、JSON 命令行 **1037** |
| `python tools/check_pack.py "../saves/Shrimp and Ryu/datapacks/rims"`（live） | exit 0：与 repo 同计数 |

`check_draws()` 现在验证：raw tier 的单池与 rolls；rare／epic draw 与 raw 的 rolls、类别权重、empty 相同且类别引用 roll 路由；20 张路由恰覆盖两类起始 × 十类，每张单 roll 且只引同类别对应档 offer；rare 权重 90／9／1、epic 权重 9／1；legendary／carepackage 不升档；旧 promote 命令不存在且 place／fallback／test 挂载新入口，carepackage/place 挂 carepackage；SWON 仍挂 raw。它精确核对静态比例，运行时只作可加载、混合与隔离的补充证据。

## 最终隔离 26.3 服务端验证

- 将 repo 的 2540 个 data 文件与 `_m0_server/world/datapacks/rims/data` 做 SHA-256 后镜像到隔离测试服，RCON 真实 reload。日志无函数加载／解析／未知表／ERROR；本轮旧升档标签采样脚本已不再适用，改用直接出货解析 Lore。
- **结果（452 次出货）**：`ERRORS 0`，脚本打印 `ROLL_PROMOTION_RUNTIME_OK` 并正常退出。每项抽样数按 draw rare190／epic140／legendary32／carepackage12；raw tier rare28／epic28／legendary22。全部样本均非空；以下普通稀有度印章数为堆叠实体读数，`other` 指 artifact／legacy 等非普通三档印章。

| 入口 | 抽样数 | 普通稀有度印章读数（rare／epic／legendary） | other | 同箱多稀有度 |
|---|---:|---:|---:|---:|
| draw/rare | 190 | 7072／618／36 | 21 | 143（epic+rare 130；legendary+rare 4；三者 9；另有仅 rare 47） |
| draw/epic | 140 | 0／4400／470 | 28 | 113（epic+legendary；另仅 epic 27） |
| draw/legendary | 32 | 0／0／1335 | 11 | 0（32 箱仅 legendary） |
| draw/carepackage | 12 | 0／0／0 | 110 | 0 |
| tier/rare | 28 | 1270／0／0 | 5 | 0 |
| tier/epic | 28 | 0／1037／0 | 1 | 0 |
| tier/legendary | 22 | 0／0／879 | 4 | 0 |

同箱出现多种稀有度直接证明升档发生在各次 roll，而非整箱；raw tier 的样本只见本档普通印章或 other，未见别的普通稀有度。**这些是可达性、混合、隔离的冒烟数据，不用来拟合精确比例；精确整数权重由静态检查确认。**
- 方法：每次 `loot spawn 0 200 0 loot pubb:<id>` 后立即用 `execute as @e[type=minecraft:item] run data get entity @s Item` 读 Item NBT；按 rarity.json 匹配稀有度 Lore 的英文｜中文、颜色、bold／italic。`other` 是 artifact／legacy 等非普通三档印章，不计入 ordinary_stamps。多次相同物品堆叠可能合并，因此库存实体印章数量只能作描述性记录，不能拿它拟合精确比例；但一堆不同稀有度有不同 Lore 组件，其印章集合并集不会因合并丢失，所以「同一 draw 出现多稀有度」的混合判定可靠。每轮抽样前后与 finally 均 kill 掉测试物品。
- 边界：仅离线隔离服务端命令采样，不是真人客户端开箱动画、音效或整局回归，也不是大规模统计置信证明；精确比例由静态整数检查确认。测试服最后保存停止，无测试 java 进程或后台任务遗留。

## live 同步与版本状态

- 同步前只读 SHA 对比：repo data **2540** 个文件，live **2522** 个；仅 repo 有 20 张 `pubb/loot_table/roll/*/*.json`（10 rare +10 epic），仅 live 有已删除的 2 个 promote function，内容不同恰 8 个：2 张 draw（rare／epic）、place、fallback、test、cfg/loot_menu、cfg/menu_info、help/opencase。
- 只镜像 `_rims_repo/data/` 到 `saves/Shrimp and Ryu/datapacks/rims/data/`（含删除旧 promote），随后 SHA-256 全量重核：两边各 **2540** 个文件，缺失 0、多余 0、字节不同 0；live 的 `check_pack.py` exit 0。未改 `pack.mcmeta`、版本串或 tag；本轮改动已提交并推送到 `origin/main`，未升版。
- 请用户在存档 `/reload` 后复测。需要关注的行为：同一箱子不同物品可以是不同稀有度；起始 rare 的箱色／名称仍是 rare（起始档），某个物品若是 epic／legendary 以其自身双行 Lore 稀有度为准；起始 epic 可得 epic／legendary；legendary 与 carepackage 不升档；SWON 保持原样。

### 已知边界：容量极值尚未拍板

`check_loot.py` 退出 0 不代表每次随机都塞得进 27 格。仍报告三条容量 WARN：普通三档全部抽到最不利不可堆叠汤类时，rare 上界 50 槽、epic 116、legendary 120；carepackage tint 未报最大不可堆叠候选，额外赠礼最坏 3 种×2 件=6 槽。这是正概率极端，不是常见样本；原版潜影盒若溢出，会把余件掉在周围。本轮未改 rolls、未限制汤类或回收规则，待讨论拍板。

## 2026-12-26 耐久与附魔规则更新

- 所有普通战利品中具有耐久的物品（包含战术道具）在生成时均匀随机损失最大耐久的 **5%–95%**；带 `unbreakable` 的物品不视为可损耗物品。神器（`artifact`）与遗物（`legacy`）不受耐久损失。
- 普通可损耗物品固定附带 **经验修补 I**；神器与遗物不强制添加。自定义物品以 `max_damage` 组件识别耐久；标准武器、护甲、工具及钓鱼竿、打火石等耐久物品按其物品 ID 识别。
- 随机附魔另抽 **1–5 条**，权重为 **3:3:2:2:1**；经验修补不计入这 1–5 条，因此可有 2–6 条总附魔。候选无重复，三叉戟的互斥附魔仍保持互斥。
- 抢夺、节肢杀手、亡灵杀手、横扫之刃从所有生成战利品的附魔组件与随机候选中移除。挖掘工具的锋利、击退、火焰附加候选保留。
- 这些规则由 `tools/build_loot.py` 生成、`tools/check_loot.py` 独立校验，隔离附魔探针同步调整。此更新尚未同步到 live datapack，也尚未进行游戏内 `/reload` 与实机开箱验证。

## 2026-12-26 实测后的战利品调整（上一版口径，已由后续调整覆盖）

本节覆盖本文前面关于普通箱类别抽取、空投补给、食物数量和无限类别标签的旧描述。

- **普通箱类别特化：** 每箱固定抽取一次武器、一次盔甲、一次工具；剩余类别抽取次数仍按该档总抽数计算，类别仅从战术、原材料、方块、食物、弹药、药水六类中按原相对权重抽取。每箱另有一个独立的金属原材料池，必定抽取一次。
- **普通类别池空结果：** 每个普通档 `offer/<档>/<类别>` 的每个 pool 额外添加一个 empty，单独占该 pool 总概率的 15%；原有候选相对概率保持不变。此改动不进入空投物资池，也不影响必抽的金属材料。
- **金属材料：** 金属原材料从普通材料池拆出；稀有／史诗／传说沿用各自金属权重，铜锭、铁锭、金锭、钻石数量均为 1～4。空投也独立抽取一次传说金属池。
- **空投补给：** 从九类中等概率选出五个互不重复类别，共 126 种类别组合；每个类别抽取 3～4 个物品栈。再加一次金属栈与一次神器逻辑抽取，物理栈最坏为 23 个（含神器最多两栈），不超过 27 格。
- **食物数量：** 可堆叠食物按营养级 T1/T2/T3/T4 分别用原生 `set_count` 均匀随机 1～3、1～4、1～6、1～8；不可堆叠汤类每次仍为单件，抽取次数为 1～2；蛋糕固定一件。食物数量不再同时由池 rolls 与物品 count 二次随机。
- **无限标签：** 无限物品的类别行使用 `Infinite | 无限`（`#E0FF63`），取代原类别标签；不再使用顺序颠倒的 `无限 | Infinite`。

此节记录上一版工作区规则；后续普通箱类别抽取及材料数量以紧接着的“普通箱抽取与物品数量调整”为准。

## 普通箱抽取与物品数量调整（本轮工作区口径）

- **普通箱类别抽取：** 取消固定武器、盔甲、工具池；rare、epic、legendary 分别进行 12、14、16 次类别抽取。九类都参与加权抽取，每类最多出现两次；类别权重先将武器、盔甲、工具各减半，再按原始相对权重抽样并条件化于每类不超过两次。独立的固定金属池不计入类别抽取次数。
- **空结果：** 普通档每个类别 offer 的每个 pool 保留 15% empty。每次类别抽取仍消耗一次次数，即使最终命中 empty。空投继续使用自己的五类补给和 3～4 次 bulk 规则，不套用普通箱上限或 empty。
- **战术道具：** 自定义战术物品（含进入战术池的无限物品）在同一战术子组内按原权重的 20% 计权；重归一化后保持各战术子组原有档位比例。
- **方块数量：** 按原版硬度分为三档：硬度 `<1` 为 1～16，`1～<3` 为 1～8，`>=3` 为 1～4。无限方块保留其不可堆叠单件语义，不应用数量扩展。
- **原材料数量：** 普通非金属材料 rare/epic/legendary 分别为 1～8、1～12、1～16；固定金属池中的铜锭、铁锭、金锭数量为 1～8、1～12、1～16，钻石仍为 1～4、1～6、1～8。
- **附魔金苹果：** 普通档与空投档的附魔金苹果均固定为单件。
- **火焰附加干海带：** 从旧配方 `rare/food/dried_kelp/4_16_e882693d` 恢复为 rare 干海带异色家族中的独立候选；沿用当前食物数量规则，数量为 1～3，并保留 Fire Aspect I 与旧自定义名称。
- **容器后处理：** 删除开箱 advancement、玩家扫描标记、周边 13×10×13 方块扫描、容器 27 格同步替换函数及其方块标签。tick 仅保留玩家携带槽位的混合药水处理；箱内混合药水要等玩家取出后才会处理。
- 这些规则由独立 `check_loot.py` 验证，包括类别抽取次数/上限及权重分布、硬度数量范围、原材料数量和火焰附加干海带。本次更新部署到 live datapack；游戏内 `/reload` 与实机验收仍待进行。

## 2026-12-26 后续调整

- **弹药数量：** 各箭矢候选保留原有候选概率和 4 的倍数最大堆叠上限，数量改为 1 至各自上限随机；风弹保持 1～4；烟花火箭改为 1～8，不再固定 8 个。
- **战术道具数量：** 现有可变堆叠范围下限统一从 1 起，最大范围保持 4 的倍数；末影珍珠的堆叠上限从 2 调整为 4。单件设计的战术物品仍固定一件。
- **稀有档权重：** rare 的食物类别与战术类别外层权重分别乘以 40%，其余类别原相对权重不变；每个池原有 15% empty 保持不变。
- **附魔数量：** 1～5 条随机附魔的权重改为 5:4:3:2:1，经验修补仍另计。
- **非金属原材料数量：** rare、epic、legendary 的堆叠范围改为 1～8、1～12、1～16。
- **背包干扰运行链检查：** 5 种近战干扰道具由 `player_hurt_entity` advancement 分发；麒麟弓由箭矢命中 advancement 分发。运行函数的物品 ID 与对应效果入口匹配，背包槽扫描覆盖 27 个主背包槽与 9 个快捷栏槽。此项为静态核对，不代表真人客户端攻击动作实测。
- **混合药水运行链检查：** rare、epic、legendary offer 均带 `rims_mix` 标记；玩家携带槽触发后，运行时从 34 种效果中生成 1～4 种不重复效果并写回药水，随后清除该标记。只处理玩家携带物品；药水仍在箱内时不会运行，取出后才触发。
- 生成器、独立 checker 与 `check_pack.py` 静态检查通过；checker 核对了混合药水组件、34 种效果、41 个携带槽位调用以及宏参数接线。实际服务器已部署并完成 PUBB 文件哈希核验；游戏内 `/reload`、真人开箱与干扰道具攻击仍需实机验收。
- **Live 部署：** 修改前完整备份 live `data/pubb` 至 `backups/rims_live_pre_pubb_loot_20261226_1219/data/pubb`（3891 个文件）；备份哈希与同步前 live 一致。仅更新 77 个差异文件；部署后 repo 与 live 均为 3891 个文件，缺失／多余／SHA-256 不同均为 0。文件已复制到正式存档，但本次未从服务器控制台执行 `/reload`。

## 相关文件与历史材料

- 设计讨论稿 [评审讨论稿_PUBB战利品表重构.md](评审讨论稿_PUBB战利品表重构.md) 是历史材料，其中的旧假设（整箱只定一档等）不再代表现行。规则以本文与 `loot_source/pubb/` 为准。
- 实现入口：`loot_source/pubb/`（50 个 JSON）、`tools/build_loot.py`、`tools/check_loot.py`、`data/pubb/function/loot/{place,fallback,test}.mcfunction`、`data/pubb/function/cfg/{loot_menu,menu_info}.mcfunction`、`data/pubb/function/help/opencase.mcfunction`。旧 promote 函数已删除。
- 历史首次重构记录：[变更记录](../../CHANGELOG.md) 中 2026-12-24 的 PUBB 战利品表结构重构条目。旧权重池路径与旧验证数字不作现行口径。
