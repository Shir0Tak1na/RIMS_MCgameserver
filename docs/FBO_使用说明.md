# Force Back Others（FBO）使用说明

> 适用版本：FBO 开发版（基线 `v0.9.1`，分支 `feature/fbo`）  
> 更新日期：2026-12-24  
> 状态：代码与数据包静态检查通过；原有玩法、点击报名、三模式菜单与临时羊毛/末影珍珠已实机验证。2026-12-24 后续调整把 MapGen 设为默认地图、把弓的冲击附魔提高到 II，并新增开局持续饱和、开局 2 秒缓慢 IV/失明及末影螨即时清理；这些新增调整尚未实机复测，建议按第 6 节检查。
> **2026-12-26 统一报名更新**：FBO 报名/候场已并入通用 `rims:signup`（`rims_signup_pending` + `rims_signup_game=5`），旧 `fbo_pending` 标签废弃并由 `/reload` 迁移清理；`join`/`leave`/人数校验/倒计时播报/候场保留规则统一见 [报名流程](报名流程.md)。下文玩法与操作流程不变；文末文件索引及 2026-12-25 历史条目中关于 `fbo_pending`、旧 `lobby/signup_*` 直接驱动计时/发车的描述仅作历史参考，以当前代码与 [报名流程](报名流程.md) 为准。 **2026-12-26 晚补充**：`fbo:join`/`fbo:leave` 放开了主世界限制，任意维度（含天坑对局中）都可报名候场；五玩法大厅统一使用顶部 `rims:lobby` 倒数条和 cue 0 随机大厅曲；入场清包前若仍在天坑对局，会先自动退出天坑回主世界再继续传送（管理员 `fbo:ministerstart` 仍要求主世界调用）。 **2026-12-28 更新**：Duel 已接入同一统一报名，报名玩法现为六个（含 Duel game=7）；FBO 流程不变，统一名单新增 `rims_signup_role` 与 `#aux_pending` 仅 Duel 使用。

Force Back Others 是一个最多 8 人参加的击退小游戏：用击退木棍、冲击弓和临时羊毛把对手打下擂台；天空会周期掉落箭和末影珍珠。可玩 **to_death（最后存活者获胜）** 或 **to_top（限时最高分获胜，击落对手 +1 分，掉台立即满状态复活）**，发车时也可选择 **random** 随机抽取这两种模式之一。整套玩法使用独立的 `fbo` 命名空间和 `fbo:arena` 维度，不改原有的计分板、标签、维度、游戏规则或其他小游戏。

更偏开发实现的文件索引、状态标签和扩展钩子见 [FBO 实现说明](FBO_Force_Back_Others.md)；要新增自己的地图，直接看 [FBO 地图接口与新增地图指南](FBO_地图接口.md)。

## 1. 快速开始

1. 将数据包放入世界的 `datapacks` 目录；第一次加载或更新维度 JSON 后，**退出重进世界或重启服务器**，让游戏注册 `fbo:arena`。
2. 玩家可在任意维度点击 `/function fbo:help` 中的 `[点击加入候场]` 或执行 `/function fbo:join` 加入候场；之后管理员执行 `/function fbo:start` 打开模式选择菜单，点击 `[随机模式]`、`[to_death]` 或 `[to_top]`（也可直接执行 `/function fbo:start/random`、`/function fbo:start/to_death`、`/function fbo:start/to_top`），会经通用开场计划在聊天栏公告并开启 **60 秒报名倒计时**。报名广播内可直接点击 `[点击报名]`、`[退出报名]`；已在候场名单里的玩家自动计入报名人数。
3. 模式在点击 `start` 的模式选项时确定，本次报名期间锁定。默认仍是 to_death；空闲时可用 `/function fbo:mode/to_death`、`/function fbo:mode/to_top` 或 `/function fbo:mode/random` 预选，对局或报名进行中拒绝切换。若选 random，`game/start` 在真正发车时随机抽取 to_death 或 to_top，并在开局广播实际模式。
4. 60 秒倒计时归零后，服务器自动统计报名人数：达到 `min_players` 且不超过 `max_players` 才自动发车；人数不足或超上限时会广播原因，本次不发车，候场名单保留，同时释放本次开场计划槽位。管理员在倒计时期间再次执行 `/function fbo:start` 或其三个子命令，只会提示报名仍在进行，不会重置或延长倒计时。
5. 对局或报名中输入 `/function fbo:status` 查看状态；`/function fbo:stop` 在报名阶段会取消本次报名及对应的开场计划（不发车、保留候场名单、释放计划槽位），在对局阶段会中止本局并送回玩家。

当前只启用 `1 = mapgen`，每次发车按权重从“四柱竞技场 / 环形护城河 / 阶梯神庙”中随机抽一张整图模块。原 `0 = classic49` 经典固定擂台已停用并从函数标签移除，文件仅保留作参考；旧存档里的 `map=0` 或越界编号会在加载时改回 `1`，发车时遇到未注册编号也会回退到 `1=mapgen`。可用 `/function fbo:map/list` 查看当前已启用地图。手工新增固定地图（模板、五个函数标签注册、验收）见 [FBO 地图接口与新增地图指南](FBO_地图接口.md)；给随机地图添加新场地（模块注册）见 [FBO_mapgen.md](FBO_mapgen.md)。地图编号在真正 `game/start` 时解析并快照，建议发车前选好，不要在对局中改。

管理员调试测试：在主世界、空闲状态（报名期间会被拒绝）执行 `/function fbo:ministerstart`；按当前 `mode` 调试，若为 random 会先随机抽取实际模式。也可使用 `/function fbo:ministerstart/to_death`、`/function fbo:ministerstart/to_top` 直接选择模式并发起调试局。不需要先 `join`，也不需要把 `min_players` 改成 1；命令需要作弊/管理员权限。调试局有专用限时和自动判胜规则，详见 [3.1 管理员调试发车](#31-管理员调试发车)。

如果只是更新函数、战利品表或文档，没有改维度注册文件，可以在**没有报名或对局进行时**执行 `/reload`。报名或对局中执行 reload（例如 FBO 正在通过 `rims:plan` 计时或对局循环还在 `schedule`）可能清掉计划槽/已调度的函数，报名可能停在“报名中”；可用 `/function fbo:stop` 取消并释放计划槽位。

## 2. 一局怎么玩

### 2.1 场地

- 每次正式发车前，FBO 会先整区清空自己的管理区，再调用当前启用的 **`1 = mapgen`** 建造钩子，在三张 49×49 随机整图中抽一张；原 `0 = classic49` 已停用。MapGen 三张图的擂台顶面均为 y=64、人站在 y=65，淘汰线 y=56。新地图的场地形状、出生点和淘汰线由地图模块自己声明。
- **四角缺口**：四个角各有一个 5×5 的贯通缺口，可以直接被击落；也可以用羊毛搭桥或封口。八个出生点外扩到半径约 21 格，都不压在缺口上。
- **四根掩体柱**：内圈有四个 3×3×2 的深板岩砖柱，可以挡平射的箭、绕柱近战；柱子顶部可以垫羊毛上去捡箭。
- 场地**没有屋顶**，从天空掉落的箭不会被困在无法到达的屋顶上。

### 2.2 开局装备

开局会清空背包、清空效果并设为冒险模式，然后每人获得：

| 装备 / 效果 | 说明 |
| --- | --- |
| 白色羊毛 ×64 | 一组。带有冒险模式放置许可和 `fbo_kit:"wool"` 标记，可以搭桥、挡箭、垫高；**放下约 5 秒后自动消失**，详见 2.5。 |
| 击退 I 木棍 ×1 | 近战把对手推开。带有 `fbo_kit:"stick"` 标记。 |
| 冲击 II 的弓 ×1 | 把对手射退。带有 `fbo_kit:"bow"` 标记，并且**无法破坏**。 |
| 效率 V 剪刀 ×1 | 带有 `fbo_kit:"shears"` 标记，**无法破坏**；可在冒险模式下**提前拆掉 FBO 白色羊毛**（只能拆白色羊毛，不能拆擂台）。 |
| 抗性提升 V | 无限时长、隐藏粒子，用来防止被意外打死；对局主要靠落台淘汰，不靠血量耗尽。 |
| 发光 | 无限时长、隐藏粒子；所有存活参赛者都会发光（轮廓可见），隔着掩体或羊毛也容易发现对手。 |
| 饱和 | 从开局起持续整局、无限时长、隐藏粒子；to_top 复活后会随装备重新补回。 |
| 缓慢 IV + 失明 | 每次正式或调试发车时，仅在开局给所有存活参赛者 2 秒、隐藏粒子；to_top 复活不会再次施加。 |

白色羊毛目前固定为白色；木棍是普通可损坏的击退木棍，弓和剪刀无法破坏。饱和从一开局就存在，不只是在 to_top 复活时；开局 2 秒的缓慢 IV 与失明只给一次，不影响之后的补装和复活。

### 2.3 天空掉落

- 每 **100 tick（5 秒）**在随机一名存活玩家上方 30 格生成一支箭。
- 箭只会掉在 `fbo:arena`，生成后约 10 秒可拾取，落到地面后可以捡起并用于弓。
- 对局中会持续掉箭，直到结算或中止；终局和中止时会清掉场地里剩余的箭和掉落物。
- 掉箭频率由 `arrow_interval` 控制，默认 `100` tick（5 秒）；旧版默认 `40` tick 会在更新后首次加载 FBO 配置时自动改为 `100`，管理员手工设置的其他值不会被覆盖。
- 每 **200 tick（10 秒）**在随机一名存活玩家上方 30 格生成一颗**末影珍珠**；同样延迟约 10 秒可拾取，落在 `fbo:arena`，捡起后可投掷用于快速位移。珍珠频率由 `pearl_interval` 控制，默认 `200` tick（10 秒），范围 `100..7200` tick；它与掉箭独立计时。
- 终局或中止时，场地里尚未拾取的珍珠、投掷出去的末影珍珠和箭都会被清理。
- 原版末影珍珠落地时可能生成末影螨；FBO 对局中每 tick 会清掉 `fbo:arena` 内的末影螨，终局或中止时 `arena/clear_drops` 也会清理。因此珍珠仍可正常投掷传送，但不会留下末影螨；这是原版生成后的即时清理机制。

### 2.4 每分钟补装

- 每 **1200 tick（1 分钟）**检查一次所有存活玩家。
- 检查覆盖整背包（含副手），不会动背包里的箭、末影珍珠或其他额外物品。
- **羊毛**：白色羊毛少于 64 个时，清掉现有白色羊毛并补成 64 个；已有 64 个或更多时不处理。
- **木棍**：没有带 `fbo_kit:"stick"` 标记的木棍时，补发 1 根击退 I 木棍。
- **弓**：没有带 `fbo_kit:"bow"` 标记的弓时，补发 1 把冲击 II 的无法破坏弓。
- **剪刀**：没有带 `fbo_kit:"shears"` 标记的剪刀时，补发 1 把效率 V、无法破坏的 FBO 剪刀。
- 普通木棍或普通弓不会算作 FBO 初始装备；东西丢了、扔了或放到箱子/物品展示框里，下一次检查会补。
- 补装间隔由 `refill_interval` 控制。

### 2.5 临时羊毛与剪刀

- 对局进行中，在 `fbo:arena` 用 FBO 白色羊毛放下的每一块羊毛都会被追踪，放置后 **100 tick（约 5 秒）自动变成空气消失**。
- 每块羊毛单独计时：比如先放一块、两秒后再放另一块，第一块仍会先消失，不会被第二块续时。
- 冒险模式下不能用空手或普通工具拆羊毛；获得 **效率 V、无法破坏的剪刀** 后可以提前拆掉羊毛。剪刀的 `can_break` 只放行 `minecraft:white_wool`，仍不能破坏擂台、柱子或其他方块。
- 羊毛被剪刀提前拆掉后，它的追踪标记会在下一 tick 自行删除，不会误删后来放在同一格的其他方块；自然到期时也只在目标格仍是白色羊毛时才清除。
- 对局结束、中止或下一次发车前会清掉所有临时羊毛和追踪标记：除了按 marker 清理外，还会扫描 forceload 的 4×4 区块（x/z=-32..31）全部高度，只把白色羊毛替换成空气，因此漏标的羊毛也不会残留。
- 计时依赖 `placed_block` 成就触发，并从玩家眼睛沿视线步进（最远 5 格）找到新放的羊毛、在该方块坐标创建 marker；若个别放置没有被射线命中，可能不会按 5 秒消失，但终局、中止或下一次发车前仍会被上述全区域清理兜底清掉。自动计时部分**尚未由我实机验证**，验收见第 6 节第 12 条。

### 2.6 发车模式：random / to_death / to_top

管理员用 `/function fbo:start` 打开聊天栏菜单，或直接执行三个子命令选择本局的 `mode` 并经 `rims:plan` 开启 60 秒报名：`random`（2，发车时随机抽取）、`to_death`（0）、`to_top`（1）。模式在报名开始后锁定到本次报名结束，整局按该局模式进行。空闲时仍可用 `mode/to_death`、`mode/to_top`、`mode/random` 预选配置，报名或对局中拒绝切换；想改模式请先 `stop` 取消报名。开场计划一次只允许一个，其他玩法正在开局或对局时会拒绝 FBO，需先停掉占用中的玩法；`fbo:stop` 可取消 FBO 自己的报名计划并释放槽位。

`random` 在真正发车时由 `game/start` 公平抽取 0 或 1，之后全程按实际 `#mode` 走 to_death 或 to_top 的规则并广播实际模式。`game/start` 快照的是配置值，但所有下游只读取解析后的实际 `#mode`。

**to_death（默认）— 最后存活者获胜**

- 默认地图的淘汰线是 y≤56；其他地图可在自己的 `meta` 里通过 `#fall_y` 改这条线。掉线即淘汰：变旁观、由当前地图的 `spectate` 钩子送到观战点等待，不能再战斗或拾取。
- 两人及以上参赛时，最后只剩 1 名存活玩家即获胜并加 1 胜场；0 人存活则平局。
- 单人测试局（只有 1 名参赛者）存活期间不结算，掉台后按平局结束。
- 行为与之前版本一致。

**to_top — 限时、立即复活、击落得分**

- 默认 **180 秒**，由 `top_duration` 设置（10..3600 秒）；倒计时只由本局经过的 tick 驱动，不受存活人数、暂停或管理员改配置影响。时间到的那一 tick 结算，**最高分获胜**；同分并列获胜，所有人 0 分则平局。
- 玩家掉到当前地图的淘汰线以下时不会淘汰，而是**立即满状态复活**：清空背包和效果、调用当前地图的 `spawn` 钩子随机传送到八个出生点之一、重新发放整套装备（木棍、冲击弓、羊毛、剪刀、抗性提升 V、饱和、发光与 to_top 的持续再生），并将高度检查值重置为实际 Y。没有旁观、没有等待时间、`fbo_alive` 名单在本局期间不变。复活后下一 tick 就能继续行动；不要站在缺口边缘不动。当前启用的 MapGen 三种图 `#fall_y=56`，出生点最高处在 y=64 附近。
- 得分：某人掉到线以下时，如果击杀记录显示其最近一次受到**其他存活参赛玩家**的伤害发生在 **`top_score_window` tick 内**（默认 200 tick = 10 秒，范围 20..1200），就给那名最后攻击者 **+1 分**。随后记录清空，同一名玩家连续掉台不会重复给分；第 N tick 的伤害在第 N+window tick 仍有效，超过才失效。
- 只统计玩家对玩家的伤害（近战、弓箭等 `entity_hurt_player` 触发来源）；环境伤害、自伤、旁观者/非参赛者的攻击不会得分。若玩家掉下去前最后一下是自己、环境或超时，则无人得分。若玩家掉台时攻击者也已掉到线以下（但尚未处理完复活），攻击者仍会被记为最后攻击者——按本局得分规则他确实把对手打落了。
- 侧栏会显示 `fbo_score` 计分板：参赛者按本局得分从高到低排列，实时刷新；actionbar 每秒显示剩余时间（向上取整）。`/function fbo:stop`、时间到结算都会把侧栏恢复为 RIMS 默认的 `rims_hud` 并清理分数（单独使用 FBO 时没有该 HUD，侧栏随分数清除而空）。
- to_top 给参赛者持续生命恢复 V（amplifier 4），配合抗性 V 防止普通伤害致死；本模式核心是掉线和积分，不是耗血。

### 2.7 淘汰与获胜（to_death）

- 每 tick 检查存活玩家高度；**Y ≤ 当前地图的 `#fall_y`（MapGen 三种图均为 56）即淘汰**。
- 淘汰后变旁观模式并由当前地图的 `spectate` 钩子送到观战点（默认图是擂台上空）；不能继续参与战斗或拾取装备。
- 两人及以上参赛时，最后只剩 1 名存活玩家即获胜并加 1 胜场；0 人存活则平局。
- 单人测试局（只剩 1 名参赛者）中，该玩家存活期间不会因“只剩自己”而结算，掉箭和补装计时照常运行；玩家落台（存活 0）后按平局结束，或由管理员执行 `fbo:stop` 中止。
- 结算后所有参赛者回到入场前记录的主世界坐标，恢复生存模式，清除 FBO 装备和状态。

## 3. 命令

以下函数用 `/function <函数名>` 执行：

| 命令 | 谁能用 | 作用 |
| --- | --- | --- |
| `/function fbo:join` | 任意维度玩家 | 加入统一报名候场（不限维度）（`rims_signup_pending` + `rims_signup_game=5`）；空闲可预报名，报名阶段人数由 `rims:signup` 统一广播；对局中、清场备场中、满员或重复加入会拒绝 |
| `/function fbo:leave` | 已报名候场的玩家 | 空闲或 FBO 报名/备场阶段退出统一候场（只摘 FBO 的 pending）；对局中不可退出 |
| `/function fbo:mode/to_death` | 管理员/命令方块 | 空闲时选择 to_death（最后存活者获胜）；报名或对局中拒绝 |
| `/function fbo:mode/to_top` | 管理员/命令方块 | 空闲时选择 to_top（限时、立即复活、击落得分）；报名或对局中拒绝 |
| `/function fbo:mode/random` | 管理员/命令方块 | 空闲时选择 random（下一次正式发车时随机抽取 to_death / to_top）；报名或对局中拒绝 |
| `/function fbo:start` | 管理员 | 打开模式选择菜单（聊天栏可点击 `[随机模式]` / `[to_death]` / `[to_top]`）；选择后开启 60 秒聊天报名并广播倒计时；时间到后达到人数门槛才自动发车；报名已进行中时不会重复开启或延长 |
| `/function fbo:start/random` | 管理员 | 直接选择 random 并开启 60 秒报名；真正发车时随机抽取 to_death 或 to_top |
| `/function fbo:start/to_death` | 管理员 | 直接选择 to_death 并开启 60 秒报名 |
| `/function fbo:start/to_top` | 管理员 | 直接选择 to_top 并开启 60 秒报名 |
| `/function fbo:map/list` | 所有人 | 列出已启用地图；当前只有 `1 mapgen（随机模块）`（`0 classic49` 已停用，新增固定图登记后才会出现），并提示选图命令 |
| `/function fbo:mapgen/registry_check` | 所有人 | 重建 `mapgen` 注册表并向全服显示整图模块数量、总权重 |
| `/function fbo:mapgen/all` | 管理员/命令方块 | 仅空闲时可用：预留区块 → 全清 `fbo:arena` → 按权重抽一张整图模块并建造，供预览；不修改地图编号，不启动对局 |
| `/scoreboard players set map fbo_cfg <编号>` | 管理员/命令方块 | 预留的地图编号配置。当前只启用 `1=mapgen`；`0=classic49` 已停用，加载时自动改回 `1`，发车时无效或未注册编号也会回退到 `1` |
| `/function fbo:ministerstart` | 管理员 | 按当前 `mode` 发起管理员调试局（当前为 random 时先随机抽取实际模式）：自动加入调用者、跳过人数门槛；to_death 固定 10 秒后调用者获胜，to_top 固定 20 秒且调用者自动 1 分并保持最高 |
| `/function fbo:ministerstart/to_death` | 管理员 | 直接选择 to_death 并发起调试局（固定 10 秒后调用者获胜） |
| `/function fbo:ministerstart/to_top` | 管理员 | 直接选择 to_top 并发起调试局（固定 20 秒、调用者自动 1 分并保持最高） |
| `/function fbo:stop` | 管理员 | 报名阶段取消本次报名和对应的 `rims:plan` 开场计划（不发车、保留候场名单、释放计划槽位）；对局阶段中止本局、清掉调度并送回所有参赛者 |
| `/function fbo:status` | 所有人 | 只读查看状态（空闲/报名中/对局中）；空闲和报名阶段显示剩余秒数、已报名人数和配置模式（to_death / to_top / random），对局阶段显示存活/参赛人数、已进行 tick、实际模式与 to_top 剩余秒数 |
| `/function fbo:help` | 所有人 | 游戏内命令与配置提示；加入候场、退出、打开模式选择菜单及三个直接开启报名的入口可直接点击执行 |
| `/function fbo:load` | 所有人 | 幂等初始化计分板和默认配置；入口函数会自动调用 |

### 3.1 管理员调试发车

`/function fbo:ministerstart` 是管理员快速验证模式的调试入口，会给本局打上调试标记，并使用下面的专用计时/判胜规则；正式 `/function fbo:start/*` 的 60 秒报名规则不受调试逻辑影响。也可以直接使用 `/function fbo:ministerstart/to_death` 或 `/function fbo:ministerstart/to_top`，它们会先选择对应模式再调用 `ministerstart`；对局进行中或报名进行中都会拒绝（报名期间请等倒计时结束，或先 `stop` 取消报名）。若先手动 `/function fbo:mode/to_top`（或 `to_death`、`random`）再执行 `ministerstart`，效果相同。

通用规则：

- 调用者必须在空闲的主世界中，且拥有作弊/管理员权限；整个调试局需要保持调用者在线。
- 如果调用者还不在候场名单里，会自动把调用者加入候场；如果已经在候场则直接沿用。候场已满时拒绝，不挤掉原有候场玩家。
- 本次发车跳过 `min_players` 人数检查，但仍遵守“已有一局在进行时不能再开”和 `max_players` 上限。
- 只在本次发车调用期间临时把 `min_players` 按 1、把 `top_duration` 按 20 处理，供 `game/start` 通过人数检查并生成 20 秒倒计时快照；发车函数返回后两个配置都会恢复成原值，不需要也不应该为了测试手动改配置。
- 调用者被登记为本局调试发起者；结算、中止或下一局开始时都会清除调试标记，不会影响后续正常对局。
- 如果调用时已有其他候场玩家（或调用者先手动 `join`），这些候场玩家仍会一起带入；但他们不会抢走调试局的自动胜利，具体见下。

**to_death 调试局（10 秒自动判胜）**

- 发车后从 0 开始计时，固定 **10 秒（200 tick）** 到点结算；无论当时还有几名存活玩家，都判定调用者获胜、`fbo_wins +1`，并播放 VICTORY 标题。
- 到点前正常测高、淘汰、掉箭和补装；不会因为只剩调用者一人而提前判胜，也不会因为调用者提前落台而提前平局。
- 其他参赛者仍可正常淘汰/旁观，但 10 秒到点时胜者固定为调用者。
- 想测试“单人存活直到落台才平局”等正常规则时，不要用 `ministerstart`；请使用 `fbo:start` 并自行配置正常人数条件。

**to_top 调试局（20 秒、调用者自动 1 分最高）**

- 发车时 `top_duration` 临时按 20 秒换算，因此倒计时固定 **20 秒（400 tick）**，侧栏 `fbo_score` 与 actionbar 正常显示；不修改 `top_duration` 的持久配置。
- 开局所有参赛者得分先清零，随后立即给调用者 **1 分**，其他参赛者保持 **0 分**，因此调用者一开始就是最高分。
- 本调试局中**只有调用者的得分生效**：其他参赛者即使通过正常击落触发计分也会被忽略，保证调用者开局的 1 分始终是全场唯一最高分；调用者本人正常击落对手仍可继续加分。
- 20 秒到点后按正常 to_top 规则取最高分，调用者获胜并加 1 胜场。请保持调用者在线到结算；若调用者掉线，该局不会按预期产生自动胜者。
- 若想要其他玩家也能正常抢分的测试，请使用正式 `fbo:start`；调试局只用于快速验证模式计时、侧栏与自动判胜。

## 4. 配置

配置保存在 FBO 自己的 `fbo_cfg` 计分板。修改示例：

```mcfunction
scoreboard players set arrow_interval fbo_cfg 100
scoreboard players set pearl_interval fbo_cfg 200
scoreboard players set refill_interval fbo_cfg 1200
scoreboard players set top_duration fbo_cfg 180
scoreboard players set top_score_window fbo_cfg 200
```

| 键 | 默认值 | 合法范围 | 含义 |
| --- | ---: | --- | --- |
| `min_players` | 2 | 1..8 | 发车所需最少候场人数 |
| `max_players` | 8 | 2..8 | 最多入场人数，也是候场上限 |
| `arrow_interval` | 100 | 10..1200 tick | 每多少 tick 掉一支箭（默认 5 秒） |
| `pearl_interval` | 200 | 100..7200 tick | 每多少 tick 掉一颗末影珍珠（默认 10 秒） |
| `refill_interval` | 1200 | 200..72000 tick | 每多少 tick 补一次装备（默认 1 分钟） |
| `mode` | 0 | 0=to_death，1=to_top，2=random | 下一次正式发车的模式；三个 `start/*` 子命令会直接设置并锁定，空闲时推荐用 `fbo:mode/*` 预选 |
| `top_duration` | 180 | 10..3600 秒 | to_top 的限时；开始发车时换算为 tick 快照 |
| `top_score_window` | 200 | 20..1200 tick | 掉台时追溯“最后一次玩家伤害”的时间窗口（默认 10 秒） |
| `map` | 1 | 1..999 | 发车使用的地图编号；当前仅启用 `1=mapgen`，每次发车自动随机抽整图模块。`0=classic49` 已停用且会改回 `1`；未注册或越界编号会回退 `1` |

`fbo:load` 只会补上缺失或越界的配置，不会覆盖合法值；有两项一次性迁移：`fbo_meta` 的 `#arrow_default_100` 未设置且 `arrow_interval` 等于旧默认 `40` 时改为 `100`；`fbo_meta` 的 `#mapgen_default_1` 未设置且 `map` 仍为旧默认 `0` 时改为新默认 `1`。两项迁移各自写入标记，之后管理员的合法显式设置不再被改动。1 秒 = 20 tick。报名时长固定为 60 秒，不是配置项；报名阶段仍可调整 `min_players`、`max_players` 等配置并在发车时按当时值生效，但 **`mode` 已在点击 start 模式选项时设置并锁定**，`mode/*` 在报名或对局中拒绝，想改先 `stop` 取消报名。`start/random` 把 `mode` 设为 `2`，报名期间 `status` 显示 random；真正发车时 `game/start` 把配置快照到 `#mode` 并将 `2` 随机解析为 `0` 或 `1`。模式和限时在下一次发车时快照，改配置不影响正在进行的对局；`arrow_interval` / `refill_interval` 沿用原行为。`top_duration` 在开局乘 20 后写入 `#top_total fbo_tmp`，`top_score_window` 在每次掉台时读取当前值（推荐开局前设好）。`ministerstart` 调试局对 `min_players` / `top_duration` 的临时覆盖只在发车调用期间生效，返回后原样恢复。

## 5. 注意事项

- **不保存原背包**：入场会清空背包、效果和原有模式；离场统一恢复为生存模式。需要保留玩家原物品时，要另外扩展存档与归还逻辑。
- **报名/候场不限维度**：任意维度（含天坑对局中）都可 `/function fbo:join`/`fbo:leave`；入场清包/传送前若仍在天坑对局会先自动退出天坑回主世界；仍不支持中途加入、队伍、断线重连恢复或服务器重启后自动恢复，卡住时用 `/function fbo:stop`。
- **管理员开启报名，满 60 秒且人数达标才发车**：先由玩家点击 `[点击报名]` 或 `join`（报名期间也可点广播按钮），管理员用 `fbo:start` 的菜单或三个子命令选择模式并开启聊天广播报名；60 秒归零后按当时的 `min_players` / `max_players` 自动决定是否发车。人数不足/超上限不发车且保留候场；`stop` 可取消报名，`ministerstart` 仍用于开发者单人测试。
- **报名阶段可进出，不能直接发车，也不能换模式**：报名广播每次带 `[点击报名]`、`[退出报名]`，`join`/`leave` 会更新并广播已报名人数；`game/start` 与 `ministerstart` 拒绝，防止绕过 60 秒；`mode/*` 在报名中拒绝。报名不修改玩家的模式、背包或位置；已存在的候场玩家也会计入报名人数。
- **管理员调试局是加速验收模式**：仅 `ministerstart` / `ministerstart/to_death` / `ministerstart/to_top` 使用 10 秒自动判胜或 20 秒+调用者自动 1 分的规则；正式 `start/*` 的两种实际玩法规则不受影响。调试局也会给调用者计入 1 胜场，介意战绩时不要用调试入口。
- **维度注册**：第一次装包或修改维度 JSON 后需要退出重进/重启；只执行 `/reload` 不一定能注册新维度。
- **配置范围**：当前只校验默认值，不会阻止管理员在不合适的时间改配置；空闲或报名阶段调整最稳妥，对局中不要改。
- **临时羊毛与剪刀**：剪刀的 `can_break` 只放行 `minecraft:white_wool`；5 秒自动消失依赖 `placed_block` 成就回调和沿视线最多 5 格的方块步进，尚未完全实机验证。若个别放置没有被回调/射线命中，该块可能不会按 5 秒消失，但仍会在终局、中止或下一局发车前被全区域兜底清理。若数据包里的 `can_break`/`can_place_on` 组件被当前版本拒绝，会在加载数据包时报告错误。
- **未实机验证**：本轮新增的 `can_place_on` 羊毛、`can_break` 剪刀、`fbo_kit` 自定义数据计数、掉箭/末影珍珠生成与拾取、计时补装、剪刀补装、临时羊毛到期/提前拆除/终局清理等，都需要在真实 Minecraft 26.3 中按第 6 节走一遍。
- **to_top 得分是“近期最后攻击者”归因**：不是严格的击飞轨迹判定。伤害来源靠 `entity_hurt_player` 成就 + `execute on attacker` 捕获；最后伤害超过 `top_score_window` 或来自环境/自己则无人得分。多人同时掉台按实体逐一处理，每个受害者只在其掉台瞬间给一次分。
- **to_top 无淘汰等待**：掉台立即在随机一个出生点重生，`fbo_alive` 和参赛名单始终不变；因此不会触发 `on_eliminate` 事件钩子。`fbo_slot` 仍保留本局槽位用于击落归因。要扩展连杀/击飞统计请挂在 `mode/give_point` 或 `on_finish`。
- **侧栏占用**：to_top 开局会把侧栏切到 FBO 的 `fbo_score` 目标，结束或中止会恢复到 RIMS 默认的 `rims_hud`（沿用 bridge/colorparty 的清理约定）。它不会删除其他计分板的数据，但对局中会暂时替换侧栏显示；若同时运行其他依赖侧栏的小游戏，请先不要混开。
- **地图硬边界**：`fbo:arena` 的 FBO 管理区固定为 x/z=-32..31、y=-64..319；发车前 `arena/wipe` 会整区填空气并清非玩家实体，终局/stop 只清通用掉落物和白羊毛，地图本体保留到下次发车才清空。新地图请留在这个范围和 `maps/_template` 接口内；需要更大场地要同时改 `arena/wipe`、`arena/reserve_chunks`、`arena/release_chunks`，详见 [地图接口指南](FBO_地图接口.md)。

## 6. 实机验收清单

1. 空闲时 `/reload`，确认函数无报错；玩家执行 `/function fbo:help`，点击 `[点击加入候场]` 确认能加入候场且聊天出现“已加入”。管理员执行 `/function fbo:start`，确认出现三个可点击的 `[随机模式]`、`[to_death]`、`[to_top]`；分别测试三个按钮：点击后出现“报名开始”、可点击的 `[点击报名]`/`[退出报名]` 按钮和对应模式说明；让两名玩家在 60 秒内点击 `[点击报名]`（或执行 `join`），确认报名期间每次加入/退出及剩余 50、40、30、20、10、5…1 秒广播都带可点击按钮，`status` 显示报名中/剩余秒数/已报名人数/配置模式；倒计时归零后确认满足人数自动发车，聊天出现实际模式说明。另测 `/function fbo:start/random`、`/function fbo:start/to_death`、`/function fbo:start/to_top` 三个直达入口；random 应只随机启动两种实际模式之一。
2. 检查 MapGen 随机场地：发车后按聊天广播的实际模块名，核对四柱/护城河/阶梯神庙的形状、49×49 外沿、四角缺口与出生点；详见第 16 项。原经典图 `map=0` 已停用，设置后应回退到 mapgen，不再用于正式验收。
3. 检查开局装备与效果：64 个白色羊毛、击退 I 木棍、冲击 II 且无法破坏的弓、效率 V 且无法破坏的剪刀、抗性 V、持续饱和；并确认发车瞬间出现 2 秒缓慢 IV 和失明，之后不再保留这两个负面效果。
4. 在冒险模式下尝试放羊毛（应能放）、尝试挖擂台（应不能挖）；用剪刀只能拆白色羊毛，拆不了擂台。
5. 等待约 5 秒确认天空出现箭并落地；再等约 10 秒确认生成末影珍珠并落地。两者都在生成后约 10 秒可拾取；拾取箭并拉弓射箭确认冲击附魔生效，拾取末影珍珠并投掷确认能正常传送，连续投掷多次确认 `fbo:arena` 中没有残留或攻击玩家的末影螨。
6. 丢/消耗掉木棍、弓、剪刀，或把羊毛用到少于 64 个；等待下一次 1 分钟检查，确认缺失项被补齐、已有的箭不被清掉。
7. 用木棍/弓箭把其他玩家打下擂台（含掉进四角缺口）；确认 y≤56 淘汰、旁观，最后一人获胜/全部掉下时平局。
8. 确认胜者回主世界原坐标、变回生存；候场玩家再次 `join`，管理员 `start` 并等满 60 秒自动发车后再开一局，在对局中途执行 `/function fbo:stop`，确认所有参赛者被送回且场地掉落物被清理。
9. to_death 管理员调试局：记录 `min_players`、`top_duration` 原值，空闲时在主世界执行 `/function fbo:ministerstart/to_death`（或先 `mode/to_death` 再 `ministerstart`）；确认无需先 `join`、不会提示人数不足、聊天出现调试提示、`status` 显示进行中且为管理员调试局。等待约 **10 秒**，确认出现 `VICTORY`、调用者获胜并 `fbo_wins +1`、全员回到主世界；最后确认 `min_players` 与 `top_duration` 仍是原值。另测 `stop` 可提前中止并清理。
10. to_top 管理员调试局：空闲时执行 `/function fbo:ministerstart/to_top`（或先 `mode/to_top` 再 `ministerstart`）；确认开局侧栏显示调用者 **1 分**、其他参赛者 0 分，actionbar 从约 **20 秒**倒数，顶部有发光与装备；让其他参赛者尝试击落对手，确认其得分不增加；等待约 **20 秒**后确认调用者以最高分获胜并 `fbo_wins +1`、侧栏恢复 `rims_hud`、玩家回主世界，且 `min_players` 与 `top_duration` 配置已恢复原值。建议再开一局正式 `start`，确认没有残留调试标记和自动倒计时/自动判胜。
11. to_top 正式双人局：空闲时执行 `/function fbo:mode/to_top`，两名玩家候场后管理员 `start` 并等满 60 秒报名倒计时，确认自动发车后开局侧栏出现且两人都是 0 分、actionbar 显示约 180 秒倒计时、没有淘汰旁观。等待约 3 秒让限制再生生效后，用木棍/弓把对手打到 y≤56：确认对手没有旁观等待、立即回出生点且装备齐全，攻击者侧栏 +1 分并收到 +1 分提示；若 10 秒内未掉台、超时后自行跳下，则无人得分；若环境伤害落台也不得分。另测：to_top 中途 `stop` 后侧栏恢复 `rims_hud`、玩家回原主世界坐标；把 `top_duration` 暂设为 10 秒，再次报名并等 60 秒发车，确认到点后最高分者胜、并列同分共同获胜、全 0 分平局，且清除调度。
12. 临时羊毛与剪刀：在 `fbo:arena` 对局中右键放一块羊毛，数到约 **5 秒**确认它自动消失；在不同时间点再放两三块，确认各自独立计时；用剪刀拆掉刚放下的羊毛，确认立即消失且不会连带删除旁边或同一格后来放的羊毛；等待 `refill_interval` 检查剪刀丢失后能补发；终局或 `stop` 后确认场地无残留临时羊毛、也没有 `fbo_wool_tracked` marker。另在冒险模式试剪刀挖白色羊毛能拆、挖擂台/掩体柱/其他方块不能拆；查看剪刀附魔为效率 V 且耐久条不消耗。建议再测试羊毛平放、贴墙、朝上/朝下放置等不同视角下的射线追踪。
13. 报名流程边界：a) 只有 1 名（或低于 `min_players`）玩家报名时等满 60 秒，确认广播“人数不足”且不发车、候场名单保留，之后可继续 `join` 或重新 `start`。b) 报名倒计时中点击 `[退出报名]` 或执行 `/function fbo:leave`，确认全服广播人数减少；执行 `/function fbo:stop`，确认立刻取消报名、不发车、没人被传送；再次 `start` 应从 60 秒重新开始。c) 报名中直接调用 `fbo:game/start`、`ministerstart`、`ministerstart/to_top`、`ministerstart/to_death`，确认被拒绝且有提示；再次执行 `start` 或任一 `start/*` 只提示剩余时间，不会重置倒计时，也不会改变本局已锁定模式。d) 报名中 `join` 一名玩家至达到人数要求，确认到点自动发车；报名期间执行 `mode/to_top`、`mode/to_death` 或 `mode/random` 应被拒绝，想换模式先 `stop` 取消报名。e) 连续多局选择 `start/random`，确认每次都独立随机成 to_death 或 to_top，且侧栏/限时/淘汰规则与实际模式一致。f) `status` 在空闲、报名、对局三个阶段分别显示配置模式 random 或实际已解析模式。g) 报名中不要执行 `/reload`；若不慎执行导致停在报名中，用 `fbo:stop` 取消。h) 旧存档 `mode` 为 0 或 1 时直接执行 `start` 打开菜单仍正常；通过 `start/random` 后 `mode=2` 在重载后合法保留（`config/defaults` 接受 0..2），不会重置为 0。
14. 地图接口回归：`/function fbo:map/list` 应只列出 `地图 1 · mapgen（随机模块）`；加载后 `map fbo_cfg` 为 `1`。把 `map fbo_cfg` 设为 `0` 或不存在编号（如 `99`）后，加载/发车应提示并回退到 `1=mapgen`，不会建经典图。按 `start/to_death`、`start/to_top` 完整跑一局，确认 `[FBO MapGen]` 广播实际模块名、场地切换、出生、淘汰线与清理正常；`to_top` 掉台应随机传送到 8 个出生点之一并立即复活，连续掉台多次应看到位置变化（每次独立等概率，可能重复抽到同一点）。
15. 新增自定义地图时，按 [地图接口指南](FBO_地图接口.md) 第 5 节复制 `maps/_template` 并登记函数标签，然后确认：`map/list` 出现新图、发车建造/8 槽位出生/`spectate` 观战/自定义淘汰线/终局与 `stop` 清理都正常，且切换下一张图时旧图不会串场。地图模板本身不登记，不要用未改动的编号 `999` 当正式图。此项需实机验收。
16. MapGen 随机地图：空闲时执行 `/function fbo:mapgen/registry_check`，应显示 **3 个整图模块，总权重 100**；执行 `/function fbo:mapgen/all` 多次（每次用 `status` 或聊天广播确认抽中的是哪个模块），逐一检查三张图：`pillars` 四角缺口+四柱、`moat` 环形护城河+四桥、`ziggurat` 中央三级阶梯金字塔；每个图 8 个出生点脚底 y64 实心、脚/头无方块，没有白色羊毛。默认 `map=1` 下正常报名并等满 60 秒发车两次，确认每次发车都会重新随机抽模块且广播名称、`status` 显示地图编号 1，终局/stop 回主世界且下一局被 `arena/wipe` 清空。当前 classic49 已停用，设 `map fbo_cfg=0` 应回退到 mapgen 并提示，不应再进入经典图。此项需实机验收。

## 7. 相关文件

- 完整实现与扩展说明：[docs/FBO_Force_Back_Others.md](FBO_Force_Back_Others.md)
- 包入口与初始化：[data/fbo/function/load.mcfunction](../data/fbo/function/load.mcfunction)
- 初始装备：[data/fbo/function/player/equip.mcfunction](../data/fbo/function/player/equip.mcfunction)
- 装备战利品表：[data/fbo/loot_table/kit](../data/fbo/loot_table/kit)
- 临时羊毛放置追踪与到期：[data/fbo/function/blocks](../data/fbo/function/blocks)、[data/fbo/advancement/blocks/place.json](../data/fbo/advancement/blocks/place.json)
- 掉箭与补装：[data/fbo/function/kit](../data/fbo/function/kit)
- 天空末影珍珠：[drop_pearl.mcfunction](../data/fbo/function/kit/drop_pearl.mcfunction)
- 开发者单人发车：[data/fbo/function/ministerstart.mcfunction](../data/fbo/function/ministerstart.mcfunction)
- 60 秒报名、倒计时、发车/取消：[data/fbo/function/plan](../data/fbo/function/plan)（`admit_signup`、`countdown_start`、`countdown_tick`、`enter_signup`、`enter_minister`、`abort`）、[data/fbo/function/lobby/signup_announce.mcfunction](../data/fbo/function/lobby/signup_announce.mcfunction)（旧 `signup_start`/`signup_tick`/`signup_finish` 仅保留兼容，不再由最新计划流程调用）
- 报名点击入口与模式菜单：[data/fbo/function/start.mcfunction](../data/fbo/function/start.mcfunction)、[data/fbo/function/help.mcfunction](../data/fbo/function/help.mcfunction)、[data/fbo/function/lobby/signup_start.mcfunction](../data/fbo/function/lobby/signup_start.mcfunction)、[data/fbo/function/lobby/signup_announce.mcfunction](../data/fbo/function/lobby/signup_announce.mcfunction)、[data/fbo/function/join.mcfunction](../data/fbo/function/join.mcfunction)
- 三模式发车入口：[data/fbo/function/start](../data/fbo/function/start)（`random`、`to_death`、`to_top`）；`mode/random.mcfunction` 及 `game/start.mcfunction` 中的 random→0/1 解析
- 管理员调试直达入口：[to_death.mcfunction](../data/fbo/function/ministerstart/to_death.mcfunction)、[to_top.mcfunction](../data/fbo/function/ministerstart/to_top.mcfunction)
- 地图接口/注册：[data/fbo/function/map](../data/fbo/function/map)（`resolve`、`list`）、[data/fbo/tags/function/map](../data/fbo/tags/function/map)
- 已停用的经典图参考文件：[data/fbo/function/maps/classic49](../data/fbo/function/maps/classic49)；当前启用的随机地图：[data/fbo/function/mapgen](../data/fbo/function/mapgen)；最小模板：[data/fbo/function/maps/_template](../data/fbo/function/maps/_template)
- 地图管理与清场：[data/fbo/function/arena/reserve_chunks.mcfunction](../data/fbo/function/arena/reserve_chunks.mcfunction)、[data/fbo/function/arena/wipe.mcfunction](../data/fbo/function/arena/wipe.mcfunction)、[data/fbo/function/arena/release_chunks.mcfunction](../data/fbo/function/arena/release_chunks.mcfunction)、[data/fbo/function/arena/build.mcfunction](../data/fbo/function/arena/build.mcfunction)（兼容别名）
- 新增地图教程：[docs/FBO_地图接口.md](FBO_地图接口.md)
- 随机整图模块教程：[docs/FBO_mapgen.md](FBO_mapgen.md)
- MapGen 核心：[data/fbo/function/mapgen](../data/fbo/function/mapgen)（`modules`、`sum*`、`pick*`、`roll`、`run`、`all`、`registry_check`、`arena/*`、`map/*`）
- 配置默认值：[data/fbo/function/config/defaults.mcfunction](../data/fbo/function/config/defaults.mcfunction)
- 模式选择与计分：[data/fbo/function/mode](../data/fbo/function/mode)（含 `hurt.mcfunction`、`record_hit.mcfunction`、`fall_top.mcfunction`、`award_top.mcfunction`、`give_point.mcfunction`、`finish_to_top.mcfunction`）
- 伤害触发成就：[data/fbo/advancement/mode/hurt.json](../data/fbo/advancement/mode/hurt.json)
- 公共终局清理：[data/fbo/function/game/cleanup.mcfunction](../data/fbo/function/game/cleanup.mcfunction)

FBO 早期改动曾限定在新增的 `data/fbo/**` 与 `docs/FBO_*.md`；2026-12-25 合并最新 `dac6339` 后还包含上游对 `rims:plan`、`probe:anomaly` 等接入改动，这批改动已随 `feature/fbo` 上传 GitHub。

## 8. 本轮变更速记（2026-12-24：点击报名 + start 三模式）

- **点击报名（历史记录）**：`lobby/signup_start` 开场广播与 `lobby/signup_announce` 每次倒计时广播都加入 `[点击报名]`（`/function fbo:join`）与 `[退出报名]`（`/function fbo:leave`）；`join` 成功后的提示也提供 `[退出报名]`/`[选择模式并报名]` 点击入口；`help` 的加入、退出、`start` 菜单、三个 `start/*` 直接入口均可点击。
- **start 拆成三选一（历史记录，最新入口改由 `rims:plan` 承接）**：根 `fbo:start` 改为聊天栏模式选择菜单；`fbo:start/random`、`fbo:start/to_death`、`fbo:start/to_top` 先检查状态（对局/报名/清场中拒绝），空闲时经 `rims:plan/open` 发起 60 秒报名；请求模式在 `admit_signup` 受理成功后才写入 `mode fbo_cfg`，人数达标才自动发车。`lobby/signup_start` 现仅作兼容入口。
- **random 解析**：`game/start` 在 `scoreboard players operation #mode fbo_tmp = mode fbo_cfg` 后增加 `execute if score #mode fbo_tmp matches 2 store result score #mode fbo_tmp run random value 0..1`；之后的开局、tick、得分、结算全部使用实际 `#mode`（0/1），`mode` 配置可为 0..2。
- **模式锁定**：`lobby/signup_start` 依据 `mode fbo_cfg` 显示 to_death / to_top / random；`mode/to_death`、`mode/to_top` 的守卫只拒 state1 改为拒绝 state1..2；新增 `mode/random` 供空闲预选；`status` 在空闲/报名显示 random。
- **待验证**：本轮仅静态检查通过，尚未实机验证；具体按钮/菜单/模式切换验收见第 6 节第 1、13 条。

## 9. 地图接口版变更速记（2026-12-24）

- **地图配置与解析**：`config/defaults` 新增 `map fbo_cfg`（默认 `0`、合法 `0..999`）；正式发车时 `map/resolve` 快照 `#map fbo_tmp`、调用 `#fbo:map/meta` 并要求 `#map_ok=1` 才算注册成功，否则聊天提示并回退 `0`。`status` 空闲/报名显示配置编号，对局中显示快照编号；`fbo:map/list` 逐图输出介绍。
- **核心不再写死场地**：`game/start` 改为依次 `arena/reserve_chunks` → `arena/wipe`（整区 64×64×384 填空气并清非玩家实体）→ `function #fbo:map/build`；原来写在 `lobby/enter`、`mode/fall_top`、`player/eliminate`、`arena/build` 的默认场地/出生/观战逻辑迁入 `maps/classic49/*` 并由函数标签调用。`tick_in_arena` 改按 `#fall_y` 判断淘汰，`to_top` 复活改用实际 `probe_height`，终局/stop 调 `#fbo:map/cleanup`，`event/tick` 调 `#fbo:map/tick`。
- **新增地图只需登记标签**：模板 `maps/_template` 提供 `meta/build/spawn/spectate/info` 五个必需或推荐钩子和可选 `tick/cleanup`，占位编号 `999` 且未登记。复制目录、改编号与命令、追加 `tags/function/map/*.json` 即接入；完整契约和验收见 [FBO 地图接口与新增地图指南](FBO_地图接口.md)。
- **默认图兼容**：`classic49` 保留原 49×49、四缺口、四柱、八出生点、淘汰线 56；`fbo:arena/build` 仅保留为转调 `#fbo:map/build` 的兼容入口。
- **静态校验**：合并最新 `main` 后，`python tools/check_pack.py .` 已通过（函数 1907、被检查引用 6850、宏行 493、JSON 命令行 1175），其中包含对函数标签及标签引用的检查。地图接口契约、模板和动态淘汰线另有离线模拟核对；**这些检查均为静态验证，尚未实机运行**。

## 10. MapGen 随机地图变更速记（2026-12-24）

- 新增 `data/fbo/function/mapgen/**` 共 18 个函数（独立 `fbo_mapgen` 计分板 + `fbo:mapgen` storage），未改动任何原有 FBO 函数；`tags/function/map/{meta,build,spawn,spectate,info}.json` 各追加 `fbo:mapgen/map/*`，现在同时注册 `classic49` 与 `mapgen`。后续修复与默认值调整见第 11 节。
- `modules.mcfunction` 是唯一注册表，三行 `append value {id,name,w,fn}` 注册三个 49×49 整图模块：`pillars` 40（四柱竞技场）、`moat` 30（环形护城河+四桥）、`ziggurat` 30（砂岩阶梯神庙），总权重 100。`sum*` 自动求和；`pick*` + `roll` 用 `random value 1..总权重` 加权抽取；`run` 把抽中的 `sel.fn` 写入 `args.fn` 后调用宏函数 `build_selected with storage` 生成；`all` 仅 `state=0` 可用（`state 1..2` 拒绝），先 reserve+wipe+run。
- 正式使用：默认已为 `map fbo_cfg=1`，直接走现有 `start → 60 秒报名 → 自动发车`；也可 `/scoreboard players set map fbo_cfg 1` 显式选择。`game/start` 的 build 标签调用 `fbo:mapgen/run`。手动预览：`/function fbo:mapgen/all`；查看权重：`/function fbo:mapgen/registry_check`。添加新随机场地只需新增 `mapgen/arena/<id>.mcfunction` 并在 `modules.mcfunction` 追加一行（详见 [FBO_mapgen.md](FBO_mapgen.md)）。
- **静态校验**：合并最新 `main` 后，`python tools/check_pack.py .` 通过（函数 1907、被检查引用 6850、宏行 493、JSON 命令行 1175，无函数引用、宏规则或 JSON 解析错误；既有的 `pubb:artifact/infinite/b` 宏误报不计入错误）。离线模拟另行核对：加入 MapGen 前的 79 个 FBO 函数 SHA256 全未变；18 个新 MapGen 函数全在 `mapgen/`；3 个模块权重和为 100（r=1..100 的落点宽度正确）；所有 fill 均在预留区、体积≤32768 且不含白羊毛；8 个出生点在三个模块下均脚底实心、脚和头为空；五个地图标签只追加了地图 1 钩子。**未实机验证**，进游戏 `/reload` 后按第 6 节第 16 项验收。

## 11. 后续修复（2026-12-24）：MapGen 默认启用与冲击 II

- **修复仍在建经典图**：`mapgen/run` 现在把 `sel.fn` 写进 `storage fbo:mapgen args.fn`，再调用宏函数 `mapgen/build_selected with storage fbo:mapgen args`；宏体执行 `execute in fbo:arena run function $(fn)`。原先把 `$(fn)` 写在无参调用链里不会展开，因此以前手动 `mapgen/all` 的预览与实际 `start` 行为曾不一致。
- **默认地图改为 `1=mapgen`**：`config/defaults` 在 `map` 缺失时默认 1；旧存档若 `map=0` 且 `#mapgen_default_1 fbo_meta` 尚未写入，则一次性设为 1，并写入迁移标记；之后管理员显式设的 `0=classic49` 不会被覆盖。未注册或越界的回退目标为 `0`，`map/list` 与 `help` 同步标注默认值。
- **装备调整**：`data/fbo/loot_table/kit/bow.json` 的 `minecraft:punch` 从 1 改为 2（冲击 II）；`player/equip` 注释与 `help` 同步。已发放的旧弓不会被追溯修改，需等补装或下一局重新发放；更新后先 `/reload` 让战利品表生效。
- **实机原因**：用户多次 `ministerstart` 仍看到 classic49，日志无 `[FBO MapGen]` 广播；现场读取存档 `scoreboard.dat` 显示 `map fbo_cfg` 没有显式分值（默认 0），所以没有进入 MapGen，而不是模块建造失败。

## 12. MapGen 掉台复活点修复（2026-12-24）

- 反馈：`to_top` 掉下虚空后回来的位置不对。原因是 `mapgen/map/spawn.mcfunction` 的八条传送没有按 `fbo_slot` 判断，都会被执行，玩家最终被传到最后一条的坐标。
- 已为八条传送分别加上 `execute if score @s fbo_slot matches 1..8 run tp ...`，与 `classic49` 的八个槽位坐标一一对应。发车入图和 `to_top` 立即复活都调用该函数，因此每次都会送到 `fbo_slot` 对应的出生点。后续 `to_top` 已改为每次复活临时随机选槽位，见第 14 节。
- 通过静态检查与包外出生点守卫测试；更新后请在空闲时 `/reload` 再开新局验证。

## 13. 停用 classic49，只使用 MapGen（2026-12-24）

- 为满足“不要经典，用 mapgen 抽取”，已从 `tags/function/map/{meta,build,spawn,spectate,info}.json` 移除 `classic49` 的五个钩子，仅保留 `fbo:mapgen/map/*`；原 `maps/classic49/*` 文件留在磁盘上但不参与任何正式流程。
- `config/defaults` 将 `map` 的合法值限定为 `1..999`，旧存档中的 `0` 或越界值加载时自动设为 `1`。`map/resolve` 的越界和未注册回退目标也改为 `1=mapgen`，不会再回退到经典图。
- `fbo:map/list`、`help` 和文档同步更新。以后新增固定地图编号仍可沿用地图接口，但当前默认局只会使用 MapGen；要加入随机池，按 `FBO_mapgen.md` 在 `mapgen/arena/` 与 `modules.mcfunction` 注册。
- 更新后先 `/reload`，再用 `/function fbo:status` 或 `/function fbo:start` 查看，地图编号应为 `1`。静态检查通过（1908 函数、6851 引用、493 宏行、1175 JSON 命令行）。

## 14. to_top 随机复活（2026-12-24）

- 反馈“没有随机复活”。原实现 `mode/fall_top` 直接调用 `#fbo:map/spawn`，而 `fbo_slot` 是本局固定槽位，所以每次都会回到同一个出生点。
- 现在 `mode/fall_top` 在复活时先暂存玩家原来的 `fbo_slot`，用 `random value 1..8` 生成随机槽位后再调用当前地图的 `spawn` 钩子，传送后立刻恢复原 `fbo_slot`。因此每次掉到淘汰线以下都会独立随机传送到 MapGen 的八个出生点之一，同时保持本局身份和击落归因不被破坏，也不影响发车时的固定槽位分配。
- 每次随机相互独立，可能连续两次抽到同一出生点；八处等概率（各 1/8）。回城/结束后的 `fbo_slot` 仍供原来用途使用。
- 本次为静态检查，建议空闲时 `/reload` 后用 `to_top` 连续掉台数次，确认落点变化；若需要“每次必定换一个不同出生点”可再调整随机范围。

## 15. 开局饱和、短暂缓慢/失明与末影螨清理（2026-12-24）

- 反馈“效果还有饱和”并按补充要求调整：`player/equip` 现在在抗性 V、发光之后额外给 `minecraft:saturation`（放大器 0、无限时长、隐藏粒子），所以从开局起一直有饱和；to_top 每次复活重新执行 `equip` 也会补回持续饱和。`mode/fall_top` 原有的 1 秒高等级饱和保留用于复活瞬间回复，随后仍由 `equip` 提供持续饱和。
- `game/start` 在所有存活参赛者拿完装备后，额外给 2 秒 `minecraft:slowness`（放大器 3 = 缓慢 IV）和 2 秒 `minecraft:blindness`（放大器 0、隐藏粒子）。只在发车时施加一次；`equip` 与 `fall_top` 均不重复施加，因此 to_top 复活不会再次被缓慢/失明。
- 末影螨：原版末影珍珠落地有概率生成末影螨。`game/tick_in_arena` 在 state=1 守卫之后每 tick 执行 `kill @e[type=minecraft:endermite]`，`arena/clear_drops` 也追加同一清理；因此对局中不会留下末影螨，终局、中止和下次发车前清场也可清掉残留。珍珠的投掷传送不受影响；FBO 不提供关闭原版 5% 生成概率的开关，采用的是生成后立即清除。
- `help` 的开局提示同步更新。静态检查与新增的专项验证通过；本轮尚未在 Minecraft 客户端实机验证，更新后请 `/reload` 并复测：正式 to_death、to_top 与 `ministerstart` 三种发车入口的开局 2 秒缓慢 IV/失明和持续饱和；to_top 掉台复活的饱和仍在；多次投掷末影珍珠后确认场地里没有末影螨残留或攻击。

## 17. 2026-12-25 同步最新 dac6339 后的流程说明

- 报名/备场清场由最新 `rims:plan` 驱动。`start/*` 提交计划，`fbo:plan/admit_signup` 置 `state=2` 并设 `#signup=60`、`#wipe_done=0`；`fbo:plan/build` 启动 `arena/wipe_start`，`arena/wipe_step` 每 tick 清 28 层，完成时调 `rims:plan/ready`。倒计时在整秒由 `fbo:plan/countdown_tick` 更新 `#signup` 并直接调 `signup_announce`。倒计时结束后 `fbo:plan/enter_signup` 核对人数，合格才 `fbo:game/start`，不合格释放计划槽并保留候场。
- `ministerstart` 经 `req_mode=2/req_ticks=0` 计划，先进入 `state=3` 分 tick 清场，ready 后立即入场并恢复临时配置；`state=3` 是备场清场中。`fbo:stop` 在报名/清场时会取消自己的计划，对局中会中止并送回玩家；`/reload` 会调用 `fbo:on_reload` 回收孤立 state2/3，但不要在报名/清场/对局中依赖 reload，异常时用 `fbo:stop`。
- 更新存档后请 `/reload`，空闲时用 `/function fbo:status` 确认状态，再用 `start` 测试完整 60 秒报名+清场+发车流程；本次合并尚未在 Minecraft 26.3 中实机回归。
