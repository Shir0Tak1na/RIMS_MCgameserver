# PUBB 扩展物品 · 实现与验收记录

> 已确认的设计底稿见[PUBB 扩展物品设计案（v0.1 归档）](PUBB扩展物品_设计案.md)；批次总览见[v0.9.1 变更](CHANGELOG.md)。目标 Minecraft Java 26.3（数据包格式 121）。本文记录 PUBB 扩展物品当前已落盘的实现；除已明确收尾的调整外，其余数值和边界仍是临时默认，不能视为已定案。

## 获取与入口

- 管理员获取：`/function pubb:give/ext_menu`，也可从 `/function pubb:give/list` 的「PUBB扩展物品」进入。
- 生命周期：`pubb:load` 末尾调用 `pubb:ext/load`；`pubb:tick` 末尾调用 `pubb:ext/tick`，不要另建全局 tick。
- 七火箭：`pubb:give/ext_rocket_{emt,shockwave,purifier,cobweb,impact,warp,cluster}`。沿用铁拳同款装填态弩，由 `minecraft:shot_crossbow` 事件与每 tick 空装填兜底启动。
- 四陷阱：`pubb:give/ext_trap_{mine,pitfall,dread,reveal}`：`mine`（红染料，地雷）、`pitfall`（绿染料，陷坑）、`dread`（黑染料，迟滞陷阱）、`reveal`（白染料，显形陷阱）。作为掉落实体落地后自动部署，消耗该掉落实体。
- 六工具：`pubb:give/ext_tool_{pollution,erosion,shuffler,disarm,qilin,corruption}`。
- 开发期生成器是工作区 `_m0_probe/gen_ext.py`、`gen_ext2.py`、`finalize_loot.py`，不在数据包内；日常只部署数据包即可。生成器模板已同步到本轮弹头速度、共用命中反馈、集束散开、36 格背包干扰与物品描述；不要整跑生成器，以免覆盖后续手改。

## 当前行为速查

### 攻击效果与无限耐久

- **侵蚀**：每次有效命中从玩家 36 个物品槽（主背包 27 格＋快捷栏 9 格）随机选一个非空槽，只摧毁 1 个物品。数量为 1 时清空该槽；大于 1 时用实际 26.3 可解析的内联 item modifier `minecraft:set_count`（`type`、`count:-1`、`add:true`）减 1，剩余堆叠和组件保留。
- **腐化**：每次有效命中从同样 36 个槽随机选一个非空槽的一件，按 1/2 概率转成灵魂沙或灵魂土。数量为 1 时整格替换；大于 1 时只减 1 并给受击者 1 个新物品，剩余组件保留，背包满时由原版 `give` 决定掉落。
- **无限耐久**：污染之剑、侵蚀、整理大师、除你武器、腐化均为 `minecraft:unbreakable:{}`，无 `max_damage`。
- **麒麟弓**：保留原版有限耐久 `max_damage=8`，是六件中唯一有限耐久者。除你武器不靠消耗耐久：只在有效命中玩家后由 `pubb:interference/attack` 清空攻击者主手一次，同时 `apply/disarm` 清空目标主副手。

### 当前飞行速度与存活时限

七火箭仍是共用 `minecraft:item_display` 自定义弹头（带 `rims_proj_flying`），不是原版火球／雪球／末影珍珠／风弹实体。控制器每 tick 调用共用 `pubb:projectile/tick/step` 若干次，逐子步检查碰撞；七种弹头统一为 `rx_life=600` tick（30 秒）的存活上限，到期自动清理。`rx_age` 每 tick 加 1，超过当前存活上限时清理；碰撞规则未改。

| 类型 | step 次数/tick | step 位移 | 实际速度（格/tick） |
|---|---:|---:|---:|
| 1 EMT | 15 | 0.050 | 0.750 |
| 2 震爆 | 17 | 0.050 | 0.850 |
| 3 净化 | 20 | 0.050 | 1.000 |
| 4 盘丝 | 20 | 0.050 | 1.000 |
| 5 冲击 | 20 | 0.050 | 1.000 |
| 6 传送 | 30 | 0.100 | 3.000 |
| 7 集束 | 20 | 0.050 | 1.000 |

速度表以 `data/pubb/function/projectile/tick/advance.mcfunction` 与 `step.mcfunction` 为准。此表为 2026-12-24 实测值：除传送外，EMT／震爆／其余四种分别降至 0.75／0.85／1.00 格/tick，给反应与躲避留出时间；传送保持 3.0 格/tick。各型 `step` 位移已降至 0.05，advance 步数不变。

### 战利品权重（已落盘）

> **历史权重快照（2026-12-24 战利品表重构之前）**：下面两小节及表中 `poor/medium/rich/p2.json`、`care_package.json` 的路径和数值，记录当时扩展物品如何接入旧池，保留作历史证据。重构后这些旧数字池已退役；现行获取位置、权重与概率以[PUBB 战利品表重构：实现与验收](archive/history/PUBB战利品表重构_实现与验收.md)及 `loot_source/pubb` 为准。

普通工具池 `poor/medium/rich/p2.json`：把原铁拳与原七类扩展火箭分成 8 个等权条目，八者合计仍等于原铁拳在池内的权重。四陷阱各按该档原 p2 一个非空普通工具条目的平均权重×25%；六干扰各按该均权×4%。均权与原铁拳权均从收尾前 Git HEAD 的 p2 计算，再把精确分数放大为整数权重。

| 档 | 池总权 | 8 火箭每件 | 4 陷阱每件 | 6 干扰每件 | 火箭类总占比 | 陷阱类总占比 | 干扰类总占比 |
|---|---:|---:|---:|---:|---:|---:|---:|
| poor | 321708 | 950 | 4175 | 668 | 2.3624% | 5.1910% | 1.2459% |
| medium | 2011396 | 8525 | 30725 | 4916 | 3.3907% | 6.1102% | 1.4664% |
| rich | 1330608 | 5225 | 18550 | 2968 | 3.1414% | 5.5764% | 1.3383% |

- 八种火箭的单个权重依次为 poor 950、medium 8525、rich 5225；具体顺序为原铁拳、EMT、震爆、净化、盘丝、冲击、传送、集束，均等。
- 空投 `data/pubb/loot_table/care_package.json` 的奖励池：原 7 项权重同乘 35，合计 700；新增 6 件干扰各权重 4，池总权 724。每件干扰单次空投概率 4/724≈0.5525%，新增干扰总概率 24/724≈3.3149%；原奖励内部比例不变。
- 四陷阱不是神器池；六干扰也没有放入神器池。

### 物品描述

17 个物品 loot table（七火箭 `ext_rocket_*`、四陷阱 `trap_*`、六干扰 `interfere_*`）已换成正式双语名称／Lore：延续神器式的主题色、中文常规、英文加粗，描述当前 36 格影响范围、单件侵蚀／腐化、无限耐久调整与各陷阱行为；火箭 Lore 不写数值速度。所有物品仍从 `pubb:item/...` 获取。

- 污染之剑＝铁剑锋利 I，无限耐久；侵蚀＝石剑锋利 I，无限耐久；整理大师＝石剑击退 III，无限耐久；除你武器＝`minecraft:breeze_rod`（有效命中后消耗一次；该 ID 仍按首轮暂映射，官方译名未另行核实）；麒麟弓＝弓，唯一保留有限耐久 `max_damage=8`；腐化＝金剑锋利 III，无限耐久。
- 陷阱 marker 的可见性未改，仍是首轮未命名 marker，留待讨论。设置后仅投放者收到该陷阱正式名称的私有 bossbar（无进度条）；触发后随 trap cleanup 一并移除。每陷阱独立 bar；外部清除 marker／跨局重置导致的孤儿 bar 清理仍待后续。

## 技能实现（首轮逻辑，除上方收尾项外未改）

### 共用弹头

- 碰撞逐子步 ray-march，命中点取最后可通行位置，避免高速命中把效果放进墙体；过滤可受伤实体并用 owner tag 排除射手。展示为带类型色彩的物品展示实体＋dust 轨迹，不是原版投射物；没有客户端画面验收。
- 结束时清 owner tag 与展示实体。

| 类型 | 已落盘行为 | 仍为临时／未定边界 |
|---|---|---|
| 1 EMT | 无伤范围冲击波；范围内玩家把主背包与装备逐槽直接转为掉落实体，完整保留堆叠、组件，不额外产生箱子；确认掉落实体生成后才清原槽并设置拾取延迟与观察 tag；有 Health 的非玩家走标准装备槽掉落；径向击退 | 半径 7；特殊实体额外物品栏未实现；精确三半径未定 |
| 2 震爆 | 无方块破坏的范围效果；玩家迟缓 X、失明、黑暗各 14 秒 | 半径 5；额外对范围内目标给 6.0 `minecraft:explosion` 近似「威力1」，不是原生恶魂火球 |
| 3 净化 | 无伤清范围内玩家及有 active_effects 的非玩家全部效果，不碰物品组件；命中播放共用爆炸／末地烛／白色尘粒反馈，保留动作栏确认 | 半径 6；仅正/负效果与否待定。当前展示物为 `minecraft:nether_star` |
| 4 盘丝 | 仅方块命中；半径 4 球形候选逐格 30% 独立变蜘蛛网，豁免保护标签 | 概率、球/立方、可替换集待确认 |
| 5 冲击 | 玩家／有 Health 非玩家径向冲击，12.0 伤害；每个目标由 8 次原生 `wind_charge` 直接命中爆炸的原版冲量推动，不再召唤僵尸锚点，也不对玩家每 tick 做 16 次传送子步 | 伤害 12、击退范围 8 是临时近似，非原版恶魂火球；无真实客户端击退手感验收 |
| 6 传送 | 水平直线无下坠的珍珠展示；命中前记录最后可通行位置，命中把射手送到该位 | 传送谁、落点规则待确认；已修累积前进写入碰撞后位置的问题 |
| 7 集束 | 雪球展示，命中方块／实体最后位置生成 4 个点燃 TNT：`fuse/Fuse=60t`，四方向水平初速 ±0.30、垂直初速 0.30 | 未改原版 TNT 破坏、自伤和连锁；实际散开数值见文末，其余参数待定 |

### 陷阱

- 掉落物 `OnGround` 后由 `pubb:trap/tick/scan_item` 识别 `custom_data.id` 为 `rims:trap_mine`、`rims:trap_pitfall`、`rims:trap_dread` 或 `rims:trap_reveal`，部署 marker（种类、半径、owner tag、年龄），1 秒后 ARMED；对半径内最近的非旁观、非设置者玩家触发一次并清理。设置者按丢出者 `execute on origin` 的 UUID tag 豁免。部署时为设置者 `@s` 注册该陷阱正式名称的独立 bossbar `pubb:trap_label_<id>`（`players @s`，无进度条）；颜色为地雷 red、陷坑 green、迟滞陷阱 white（名称文字仍为灰）、显形陷阱 white。
- 地雷：召唤 `end_crystal`（ShowBottom=0），`damage 1` 引爆。陷坑：以部署方块为顶层的 XZ±3、向下 6 层共 7×6×7，逐格跳过保护标签的容器／功能方块／基岩等，底部空气格铺朝上尖头滴水石锥。迟滞陷阱：42 秒 I 级黑暗、失明、挖掘疲劳、反胃。显形陷阱：14 格只选带隐身效果的玩家，40 秒发光和缓慢 I。
- 时间是 `effect give` 的秒参数，未用真实玩家实跑完整时长。首次触发后立即清 marker；`cleanup/owner` 同时移除该陷阱的 bossbar 与 owner tag。每陷阱各有一个 bossbar；若 marker 被外部清除或跨局重置，孤儿 bossbar 的兜底清理仍待补。区块卸载计时与完整跨局清理仍未定。

### 背包干扰工具

- 近战由玩家攻击伤害事件进入 `pubb:interference/attack`。侵蚀、腐化、整理大师现使用玩家可操作的 36 格：主背包 27 格（`inventory.0..26`）＋快捷栏 9 格（`hotbar.0..8`）。侵蚀、腐化用随机起点顺序游标找非空槽，避免有放回抽样落空。
- 污染之剑：铁剑锋利 I，无限耐久；每次有效玩家近战给受击者淡灰染色玻璃板，`max_stack_size=1`，装不下按原版行为掉落。冷却仍为待定。
- 侵蚀：石剑锋利 I，无限耐久；每次有效命中在 36 格中随机销毁 1 个物品，数量大于 1 时只减 1，余下堆叠及组件保留。腐化：金剑锋利 III，无限耐久；每次有效命中在 36 格中随机转化 1 个物品为灵魂沙或灵魂土（等概率），数量大于 1 时同样只处理 1 个并保留余下物品。
- 整理大师：石剑击退 III，无限耐久；在安全空气的临时箱中用 12 对随机槽交换重排 36 格（背包↔快捷栏的四种组合各有模板）。每个槽先完整复制到临时槽再写回，保留 Item Stack 的数量、NBT 与组件，结束后销毁临时箱。
- 麒麟弓（`max_damage=8`）：箭命中玩家后通过 `on attacker` 识别持弓者；40 格＝主背包 27＋快捷栏 9＋盔甲 4，随机候选游标清除可装备项（`#pubb:qilin_disarmable`），不含主副手。只有这一件保留有限耐久。
- 除你武器：`minecraft:breeze_rod`，`unbreakable:{}` 且无 `max_damage`；`apply/disarm` 把目标 `weapon.mainhand`、`weapon.offhand` 清成空气（销毁不掉地）；`attack` 在玩家命中事件确认目标存在后清空攻击者主手，因此未命中不消耗，成功命中一次后消失。
- EMT：`inventory/drop_all` 逐槽复制完整 Item Stack 为掉落实体，确认新掉落实体生成后才清原槽；覆盖 4 装备槽、副手、9 快捷栏与 27 主背包，共 41 槽。非玩家有 Health 的生物仍走标准装备槽，不把快捷栏当作普通生物栏位。

## 仍待拍板／验证的限制

1. **仅麒麟弓保留原版有限耐久**：`max_damage=8`，按原版使用规则消耗，并非只在成功后扣次数。其余五件已经 `unbreakable:{}`；除你武器只在有效命中后清掉攻击者主手一次。
2. **冲击击退已改用原生风爆，EMT 与震爆仍为自定义位移近似**：冲击弹头命中后对每个目标直接发射 8 个原生 `wind_charge`，不再创建僵尸锚点或临时 catcher；EMT、震爆沿用旧 impulse／玩家位移路径，尚无真实客户端完整验收。最新隔离实测见「火箭反馈第二轮修正」；范围、伤害等仍为临时值。
3. 其余 U-01..U-25 仍待确认（例如 EMT 三半径、盘丝概率与替换集合、震爆／净化半径、冲击数值、集束自伤、陷阱准备时长与卸载、除你武器 ID 映射、工具冷却、陷阱 marker 可见性、标签 HUD 的孤儿兜底清理等）。首轮的具体默认数值仍是试用值。
4. 36 格侵蚀／腐化／整理与除你武器成功消耗本轮已静态校验并与生成器、物品 Lore 对齐。此处“没有在线真实玩家背包的端到端回归”是当时阶段的状态；之后按玩家反馈完成的修复与真实 26.3 在线玩家回归见末节「玩家背包干扰实机故障修复」。仍未做真人客户端的攻击动作／画面端到端验收。

## 验证记录

- **静态检查（复核前）**（2026-12-24 本轮）：在 `_rims_repo` 运行 `python tools/check_pack.py .`，exit 0：函数总数 1805，被检查引用 6610，宏行 452，JSON 命令行 1036，未发现函数引用／宏规则／JSON 解析问题。补入吸收-only 的 `trace:hit` 调用后引用数变为 6611，最终见末节。
- **最终真实 26.3 服务端启动**：隔离 `_m0_server`，加载 `_rims_repo/data` 镜像，日志 `_m0_server/server_validation.out`。首次加载发现编辑草稿把内联 `minecraft:set_count` 写成了旧版示例的 `function` 键，服务端明确以 `No key type in MapLike[{add:1b,count:-1,function:"minecraft:set_count"}]` 拒绝解析 81 个侵蚀／腐化函数；静态检查器没有报出此 schema 错误。已把 81 个数据文件与生成器的该键改为实际 26.3 接受的 `type`，重新复制并 `/reload`。22:24:32 日志 Loaded 1959 advancements，之后无新增解析 ERROR；只留下既有 pack.mcmeta `min_format/max_format` 兼容警告。
- **最终真实服务端动态冒烟**：在修正后用 RCON 发送 `loot spawn 0 120 0 loot pubb:item/<17张表>`，七火箭、四陷阱、六干扰共 17 张表全部 `Dropped 1`，回读中文名称／双语 Lore／组件／custom_data 正确（例：陷坑绿色染料、名字与 lore 为最终正式文本）。`item modify ... contents {"type":"minecraft:set_count","count":-1,"add":true}` 实测成功，测试堆叠 5→4。清理了全部测试物品及部署出来的 3 个 trap marker，确认没有遗留。此冒烟未覆盖真实玩家背包和客户端画面。
- **早期首轮动态测试**（在最终速度、单件、权重、Lore 调整之前；背包干扰当时只覆盖 27 格，后来本轮扩至 36 格）：真实 26.3 RCON 已实跑过七类发射与命中、集束四 TNT（2 tick 后 fuse=58）、传送安全落点、地雷末影水晶引爆、陷坑清理与保护列、掉落物到位后部署、伪玩家实体冲量位移等；更早用户反馈七种发射／陷阱效果「其余全测通过」，唯一再报的净化弹射物不可见当时曾只把展示物改为 `fire_charge`（属历史方案，现展示物见上表）。本轮最终调整后没有重新做全量动态或真实客户端回归，不能代替客户端验收。
- **三项反馈修正后的隔离实测**（真实 26.3 服务端＋RCON，无客户端画面）：原生风爆冲击实测猪 Health 10→4、Motion 约 `[3.170,0.845,0]`，0.25 秒后锚点与风弹清除、速度仍保留。EMT 掉落测试的僵尸五件装备（含带 `damage=2` 组件的铁头盔）及主手泥土堆叠 3 均完整直掉、原槽清空、旧箱子坐标无箱子；世界中没有遗留测试实体。玩家 27 格的稀疏 `Inventory[{Slot:9..35}]` 路径逐项读 count 1..27 全通过，并保留自定义组件；这是 NBT 结构／选择器测试，不是在线真实玩家背包的端到端测试。四类陷阱的 owner bossbar 注册、正式名称、值 0、owner tag 及 cleanup 移除逐型通过；未做真实客户端的“仅设置者可见”目视与完整丢染料流程回归。
- **运行环境**：仅用隔离 `_m0_server` 与正式 live 存档分离测试。RCON 测试服已 `/stop`，日志完成保存并停止 RCON；无残留 Java 验证进程。

## 后续修正

- 净化火箭筒（type 3）展示物品由 `minecraft:ghast_tear` 改为 `minecraft:fire_charge`（与 EMT／震爆同）；不改弹道、寿命或清除效果，已同步仓库与 live。
- 冲击火箭筒会穿过实体：旧的共用碰撞查询以弹头位置为基准使用 `distance=..0.35`，该选择器量的是到实体脚底的距离；弹头在眼高，脚底低于弹头超过 0.35 的实体选不中。已将 `collision/query` 改为以弹头位置为中心、`dx=-0.5,dy=-0.5,dz=-0.5` 的 1×1×1 体积按实体碰撞箱相交选中，并移除会占掉唯一候选名额的 `limit=1`；首次命中即移除 flying 标记，仍只触发一次。隔离的 26.3 服务端中，同一位置的牛由 Health 10→4（type 5 冲击命中，弹头消耗）；共用此查询的 type 2 震爆回归也由 10→4。已同步仓库、生成器与 live，未改其他效果参数。
- 收尾改动已同步 `_rims_repo/data` 到正式 live 存档 `saves/Shrimp and Ryu/datapacks/rims/data`，并移除旧未引用 `pubb:loot_table/tool_interference.json`；重新加载数据包后可用 `/function pubb:give/ext_menu` 获取最终版本。
- 三项玩家反馈修正（历史阶段，后续改动见「火箭反馈第二轮修正」及「背包干扰与火箭反馈收尾」）：陷阱部署时只给设置者注册对应正式名称的 bossbar（无进度条），触发 cleanup 即移除；冲击火箭筒的玩家击退改为原生 `wind_charge` 爆炸冲量（锚点由 `ext/tick` 清理），不再执行旧每 tick 16 次传送子步；EMT 玩家与生物掉落改为逐槽复制完整栈为带观察 tag 的掉落实体，确认实体生成后才清槽，不再临时放箱再 `/setblock ... destroy`，因此不会额外掉箱子。相关生成器及四型 owner 函数同步；旧 `trap/deploy/owner.mcfunction` 在 repo／live 已移除。
- 顺带修复侵蚀、腐化 54 个槽位函数读取堆叠数量时使用不存在的裸 `inventory.N.count` 路径的问题；26.3 玩家实际持久化为稀疏 `Inventory[{Slot:N}]`，已统一读 `Inventory[{Slot:i+9}].count`，避免稀疏背包留下陈旧 `#rx_sh`。该修正已同步生成器、repo、live。三项修正后 `tools/check_pack.py` 为 1766 函数／5418 引用／441 宏行／1034 JSON 命令行；尚未提交或推送。

## 火箭反馈第二轮修正（2026-12-24）

- **冲击火箭筒**：伤害由 6.0 提到 12.0，命中后仍对 8 格内目标施加径向击退。旧版为每个目标召唤静态隐形僵尸作为风弹碰撞锚点，并从 `ext/tick` 清理；现在直接向目标发射 8 个原生 `wind_charge` 并让其在目标处直接命中爆炸，不再生成锚点或清理僵尸，已删除 `projectile/impact/knockback_anchor.mcfunction`。旧版每个目标 4 发风弹的隔离实测为猪 Health 10→4、Motion 约 `[3.170,0.845,0]`；改为 8 发后同场景 Motion 翻倍到约 `[6.340,1.691,0]`，且没有 `rims_impact_anchor`／`rims_impact_wind` 残留。最终版的隔离回归：牛 Health 100→88、Motion `[4.468096,1.191492,0]`，僵尸 Health 20→8.192、Motion `[2.841129,1.136452,0]`；伤害与飞起位移均生效。
- **净化火箭筒**：清除效果仍为半径 6、不破坏方块。该阶段曾新增专用爆炸核心、青白尘粒与两种原版音效；后续已迁入七火箭共用命中反馈（见文末），保留两种原版音效和 12 格内非旁观玩家的动作栏「净化冲击 · 范围效果已清除」。隔离实跑成功清除猪的正面状态效果，服务端无命令解析错误。
- **七种弹头的识别**：展示物品分别改为 EMT 海晶砂粒、震爆烈焰粉、净化下界之星、盘丝蜘蛛网、冲击橙色染料、传送紫水晶碎片、集束雪球，统一 1.35 倍展示尺寸；保留较亮的 dust 轨迹并将每 tick 的粒子数由 1 增至 3。轨迹颜色与物品并非同色复制，但七类已使用不同模型／亮色。
- **EMT**：未在仓库逻辑中找到可复现的额外故障；沿用逐槽直接掉落并在确认掉落实体生成后清槽。该阶段曾为帮助确认命中新增专用粒子，后续专用粒子迁入七火箭共用命中反馈；12 格内非旁观玩家的动作栏「电磁冲击 · 范围内目标已被缴械」保留。隔离 26.3 实测有头／胸装备的猪：Health 保持 10，命中后 equipment 消失、生成恰好 2 个掉落实体，无箱子或旧锚点；仍未做真实客户端／在线玩家背包的端到端验证。
- **物品描述**：冲击火箭筒 loot table 的中英 Lore 已同步为 12 点爆炸伤害；`_m0_probe/gen_ext.py` 与 `gen_ext2.py` 同步新视觉、轨迹、伤害、8 发风爆、净化与 EMT 反馈并移除旧锚点生成。
- **验证与同步**：仓库及 live 的 `tools/check_pack.py` 通过（1765 函数、5421 引用、440 宏行、1036 JSON 命令行）；repo／live `data` 各 2440 文件，全量 SHA-256 一致，多余／缺失 0。修改前 live 独有旧 `knockback_anchor.mcfunction` 已删除。未提交、未推送。
- **仍需用户实测**：以上为隔离原版 26.3 服务端＋RCON 结果，无客户端画面；尤其实际玩家受击的击退高度、是否仍觉得过强／过弱，以及 EMT 的玩家端表现，需要 `/reload` 后用最终物品验证。

## 背包干扰与火箭反馈收尾（2026-12-24）

### 背包干扰五项调整

- **无限耐久**：污染之剑、侵蚀、整理大师、除你武器、腐化的 loot table 均为 `minecraft:unbreakable:{}` 并移除 `max_damage`；六件里只有麒麟弓保留 `max_damage=8`。限制成功命中才消耗的只有除你武器，其余武器不靠耐久计次。
- **侵蚀／腐化扩到快捷栏并选择真实非空槽**：随机起点遍历 36 格（`inventory.0..26` + `hotbar.0..8`）；主背包读 `Inventory[{Slot:9..35}]`，快捷栏读 `Inventory[{Slot:0..8}]`。侵蚀仍只删 1 个；腐化仍只把随机一个物品转为灵魂沙或灵魂土。旧版只考虑主背包，未读取快捷栏；扩展后快捷栏必须按真实槽位读 `Inventory[{Slot:0..8}]`，不能沿用主背包的 `i+9` 偏移。
- **整理大师 36 格重排**：随机选 12 对槽，四条模板分别处理背包↔背包、背包↔快捷栏、快捷栏↔背包、快捷栏↔快捷栏；每个槽仍经 `~ ~20 ~` 的临时箱槽完整复制再写回，最后销毁临时箱，组件不丢。旧仅主背包的 `shuffle_do.mcfunction` 不再保留。
- **除你武器成功才消耗**：`interference/attack` 在玩家命中事件看到受害玩家且攻击者仍持改武器后，清空攻击者主手；`interference/apply/disarm` 同时清空目标主手和副手（销毁、不生成掉落）。该武器不设耐久上限，也不再是空挥/未命中就扣耐久。
- **EMT 范围**：`inventory/drop_all` 本就覆盖 4 装备 + 副手 + 9 快捷栏 + 27 主背包共 41 槽，现已再次核对并保持生效；快捷栏从 `Inventory[{Slot:0..8}]` 复制，主背包从 `Slot:9..35` 复制。逐槽复制为带观察 tag 的掉落实体，确认生成后才清原槽。
- **物品 Lore**：侵蚀、腐化、整理大师同步写「背包与快捷栏共 36 格」；除你武器写成功命中后消耗、无法破坏；麒麟弓仍写有限耐久；污染之剑仍无法破坏。

### 火箭手感与识别调整

- **飞行速度**：除传送外全部降速，实时值现为 EMT 0.75、震爆 0.85、净化／盘丝／冲击／集束 1.00 格/tick；传送保持 3.0 格/tick。实现为 `tick/step` 的非传送位移从 0.075 降到 0.05，传送仍为 0.1；`tick/advance` 的步数保持 15／17／20／20／20／30／20，寿命仍为 600 tick（30 秒）。
- **七种共用的命中反馈**：新增 `projectile/impact/fx.mcfunction`，`impact/begin` 一触发命中就调用。先有共用 `explosion_emitter`＋`end_rod`，再按类型加对应轨迹色的 dust：EMT 青、震爆金、净化白、盘丝灰、冲击橙红、传送紫、集束天蓝。旧 EMT／震爆／净化／冲击各自重复的命中粒子已移除；各自音效、伤害、范围效果、EMT／净化的动作栏文案及传送的图腾音效保留。盘丝直击实体时也先有命中反馈，但破坏方块的逻辑仍只对非直接命中触发。
- **集束 TNT 散开**：`impact/cluster` 的四向 TNT 水平初速由 ±0.15 提到 ±0.30（垂直初速仍 0.30，引信仍 60 tick）。新速度下四枚 TNT 会在更外圈落地，不再堆在原爆炸中心附近。

### 本轮验证与同步

- **静态校验（复核前）**：仓库与 live 分别运行 `tools/check_pack.py` 均 exit 0：函数总数 1805，被检查引用 6610，宏行 452，JSON 命令行 1036，无函数引用／宏规则／JSON 解析问题。`_m0_probe/gen_ext.py`、`gen_ext2.py` 已同步模板并通过 `py_compile`；不要整跑生成器，以免覆盖后来的修正。
- **隔离真实 26.3 服务端**：将仓库 data 镜像复制到独立 `_m0_server/world/datapacks/rims/data` 后通过 RCON reload 成功，服务端日志见 `_m0_server/server_adjust4.out`；最新一轮加载 1959 个 advancements，未发现命令解析错误。此服务器只经 RCON 驱动，没有连接客户端，也没有写正式存档世界。
- **速度与反馈实测**：RCON 冻结 tick 后创建带 `rims_proj_flying` 的临时 item_display，按类型赋 `rx_type` 并执行一次 `projectile/tick/advance`；七类实际位移分别为 0.75／0.85／1.0／1.0／1.0／3.0／1.0 格，与上表一致。七类随后都执行了 `projectile/impact/fx`，RCON 返回 Running function，日志无新错误。测试道具已清理，服务器已正常停止。
- **集束实测**：隔离服铺设 y=200 的石平台，从 (100.5, 201, 100.5) 触发。新 TNT 在约 0.86 秒落地，随后在四个轴上稳定于距爆心 4.198568 格的位置；旧初速基线约 2.099 格，增加约 2.100 格，落在本轮要求的 1.5～2.5 格提升区间。测试平台与 TNT 已清理。
- **同步**：仓库与 `saves/Shrimp and Ryu/datapacks/rims/data` 的 data 各 2480 个文件，逐个 SHA-256 全同，多余／缺失 0；修改点含 16 个既有文件、41 个新文件和移除 1 个旧 `shuffle_do.mcfunction`。仓库与 live 静态校验计数一致。未 commit、未 push。
- **未完成实机验证**：上述为静态与隔离原版服务端测试，没有真实客户端画面或在线玩家背包的端到端回归。背包干扰的 36 格、成功消耗、七色命中粒子观感与降速后的实际手感，需要 `/reload` 后用最终物品实测。

## 玩家背包干扰实机故障修复（2026-12-24）

- **玩家反馈**：EMT 只清理装备栏，侵蚀与腐化没有反应。此前对槽位结构的测试不足以证明真实玩家的物品栏可被这些命令读取。
- **根因与修复**：
  - 26.3 的 `ServerPlayer` 实体 NBT 不暴露 `Inventory`；背包处理必须使用真实物品槽。`inventory/drop_all` 还错把四件护甲的读取路径写成 `equipment.armor.*`，现已改为 `equipment.head`、`equipment.chest`、`equipment.legs`、`equipment.feet`。其余 37 槽沿用副手、快捷栏与主背包的读取。整条缴械流程仍先把每件完整的 Item Stack 复制到临时 `chest_minecart`，调用 `drop_stack` 生成带 `rims_drop_ready` 的掉落实体后才清原槽；不把箱子放到世界里，41 格逐槽独立处理。
  - 侵蚀／腐化不再读取不存在的实体 NBT `Inventory` 路径。36 个 `erosion_slot_N`、36 个 `corruption_sand_N`、36 个 `corruption_soil_N` 改为对实际槽执行 26.3 接受的 `item modify entity @s where {"type":"minecraft:set_count","count":-1,"add":true}`：每次只减一件，余下堆叠与该余量原有组件保留；腐化仍为每件等概率生成灵魂沙或灵魂土。主背包与快捷栏分别使用对应的真实槽位。
  - 顺带修复整理大师的清理阶段：临时箱上方槽先清空，再用普通 `setblock ... minecraft:air` 移除，不再用 `setblock ... destroy`，避免把清空后的箱子本体也作为掉落实体留下。
- **真实 26.3 在线玩家回归**：在隔离 `_m0_server` 中由 RCON 驱动实际在线玩家 Probe，重载仓库镜像后运行 `_m0_probe/verify_inv_fix_263.py`，全部通过（无客户端画面）。
  - 36／36 个主背包与快捷栏槽逐一验证：2 件堆叠调用一次侵蚀后剩 1 件且自定义组件仍保留，再调用一次后清空；随机非空槽入口用钻石 3 件与绿宝石 2 件两个非空槽连续调用 5 次，两个槽的件数依次为 (2,2)、(2,1)、(1,1)、(1,0)、(0,0)，总计每次只减 1 件。
  - 腐化自定义组件数量 5→4 并新增 1 件灵魂沙；1 件腐化物清槽并新增 1 件灵魂土；随机非空槽入口从钻石 3 件与苹果 2 件出发，只将其中 1 件转化，原物总数 4，灵魂物品总数为 1。
  - EMT：在线玩家四件合法护甲、副手、快捷栏及主背包共 41 槽均放入不同的测试标记、数量或堆叠，调用 `inventory/drop_all` 后 41 槽全部清空；恰有 41 个掉落实体，逐项核对 `rx_slot` 0..40 唯一、数量与对应原槽一致，未见临时箱车残留。
  - 整理大师：3 个带不同标记的钻石堆叠共 18 件，随机重排后仍为 3 个占用槽、总量 18；无额外掉落实体，临时箱已移除且上方恢复空气。先前观测到的“多出物品”是测试中用生存模式逐条查询超过 3 秒，玩家自动拾取了 PickupDelay=60 tick 的掉落实体；最终测试切旁观模式避免拾取后确认无复制，正式 `drop_stack` 仍保留 60 tick 拾取延迟。
- **校验与同步（复核前）**：静态 `tools/check_pack.py` exit 0（1805 个函数、6610 条被检查引用、452 行宏、1036 条 JSON 命令行，无引用／宏规则／JSON 解析问题）；相关改动 `git diff --check` 通过；`_m0_probe/gen_ext2.py` 的侵蚀／腐化模板及清理阶段同步。146 个改动文件已从仓库同步到 `saves/Shrimp and Ryu/datapacks/rims/data`，repo 与 live 的 data 各 2480 个文件逐个 SHA-256 一致，缺失／多余 0。
- **验证边界**：上述证明真实 26.3 在线玩家调用这些背包处理函数以及随机入口正确；未在真人客户端中重新播放完整攻击动画和画面，请 `/reload` 后用实际命中复测 EMT、侵蚀、腐化与整理大师。未 commit、未 push（当时记录；最终验收见末节）。

## 最终验收与复核收尾（2026-12-24）

- **用户验收**：用户回复「全部测试通过」，确认当时写出的 0.9.1 内容，包括 PUBB 五项修复、异色食物直取、扩展物品的火箭／陷阱／背包干扰、耐久与手感调整。这是用户对实机回归的汇总，未逐项附截图或日志；因此此前各节末尾的「待复测」按该汇总视为已通过，同时保留当时的历史验证边界。
- **最终静态校验**：完成验收后的外部 issue 补修，`python tools/check_pack.py .` 在仓库与 live 均为 exit 0：函数总数 1805，被检查引用 6611（比复核前多 1，新增调用 `trace:hit`），宏行 452，JSON 命令行 1036。仓库与 live 的 `data` 各 2480 个文件逐个 SHA-256 一致，无缺多；`git diff --check` 通过。
- **外部 issue 复核**：v0.8.0 说明中的 carve 右边界缺陷已在复核前的工作树里等效修好，本轮未重复改；仅消耗伤害吸收层时 `trace:flush` 漏结算仍存在，已补「`trace_pendab >= 1` 且 `trace_pend < 1` 才调用 `trace:hit`」的互斥分支，并同步 live。完整证据、240 个坐标位置与 4 组调用次数模拟见 [外部 issue 复核](archive/history/外部issue复核_2026-12-24.md)。
- **验证边界**：用户的全部测试通过早于本节的 `trace:flush` 补修，因此不把它算入那次用户验收。补修有静态校验与 `_m0_probe/verify_issue_review_263.py` 的条件模拟覆盖，未另做在线玩家实战；后续若改该分支，应重跑「仅伤害吸收」和「生命＋吸收同时损失」两种场景。
- **版本状态**：以上改动归入 0.9.1 的最终提交；此前各节的「未提交、未推送」是当时记录，最终以 git 历史和远端 `origin/main` 为准。

## 自定义物品标识统一（2026-12-28）

- **统一规则**：自定义物品的 `custom_data.id` 跟随显示英文名；`rims:` 命名空间前缀保持不变，不再用与显示名不符的历史缩写。此次直接切换为正确 id，不保留旧 id 兼容或迁移分支；旧设计归档保留历史写法。
- **改名映射**：

  | 类别 | 旧 id | 新 id | 对应物品表／获取入口 |
  |---|---|---|---|
  | 火箭 | `rims:rocket_blast` | `rims:rocket_shockwave` | `pubb:item/ext_rocket_shockwave`、`pubb:give/ext_rocket_shockwave` |
  | 火箭 | `rims:rocket_purge` | `rims:rocket_purifier` | `pubb:item/ext_rocket_purifier`、`pubb:give/ext_rocket_purifier` |
  | 火箭 | `rims:rocket_pearl` | `rims:rocket_warp` | `pubb:item/ext_rocket_warp`、`pubb:give/ext_rocket_warp` |
  | 陷阱 | `rims:trap_pit` | `rims:trap_pitfall` | `pubb:item/trap_pitfall`、`pubb:give/ext_trap_pitfall` |
  | 陷阱 | `rims:trap_status` | `rims:trap_dread` | `pubb:item/trap_dread`、`pubb:give/ext_trap_dread` |
  | 工具 | `rims:interfere_pollute` | `rims:interfere_pollution` | `pubb:item/interfere_pollution`、`pubb:give/ext_tool_pollution` |
  | 工具 | `rims:interfere_erode` | `rims:interfere_erosion` | `pubb:item/interfere_erosion`、`pubb:give/ext_tool_erosion` |
  | 工具 | `rims:interfere_shuffle` | `rims:interfere_shuffler` | `pubb:item/interfere_shuffler`、`pubb:give/ext_tool_shuffler` |
  | 工具 | `rims:interfere_corrupt` | `rims:interfere_corruption` | `pubb:item/interfere_corruption`、`pubb:give/ext_tool_corruption` |

- 其余扩展物品 id 已与显示英文名一致，未改：`rims:rocket_{emt,cobweb,impact,cluster}`、`rims:trap_{mine,reveal}`、`rims:interfere_{disarm,qilin}`；`pubb:ext shuffle` 是内部 storage 键，不是物品 `custom_data.id`，保持不变。
- 已同步所有引用：数据包函数、物品表与生成器／独立校验器和活动探针；`tools/build_loot.py` 重新生成数据包（2446 个生成文件），旧名在活动数据与源数据中不再出现。退役原型脚本和 dated 设计归档不作为现行入口，不改写历史。
- **校验与边界**：`build_loot.py --check`、`check_loot.py .`、`check_pack.py .` 与相关脚本 `py_compile` 均通过；本次仅做静态与生成一致性校验，未实机 `/reload` 或客户端验证，未同步 live，未提交、未推送。
