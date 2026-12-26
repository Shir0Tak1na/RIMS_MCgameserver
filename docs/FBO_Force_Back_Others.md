# Force Back Others（FBO）说明

> 状态：双模式开发版（2026-12-24，含天空周期掉落的箭与末影珍珠、效率 V 剪刀、约 5 秒自动消失的临时羊毛、60 秒聊天报名自动发车、可点击报名与三模式菜单、可按编号注册/选择新地图的地图接口、仿 PUBB 的 MapGen、开局持续饱和与 2 秒缓慢 IV/失明及末影螨即时清理）。新命名空间 `fbo`、新维度 `fbo:arena`，数据包静态检查与地图接口契约检查通过。原有玩法、点击报名、三模式菜单与临时羊毛/末影珍珠已由用户实机验证；**MapGen、地图接口与最新状态效果/清理调整仍以实机复测为准**。
>
> 基线：`main` v0.9.1（`c700240`）；开发分支 `feature/fbo`。本功能只新增/修改 `data/fbo/**`、`tools/check_pack.py` 中 FBO 静态检查兼容改动和 `docs/FBO_*.md`，不修改原有函数、标签、维度、计分板、规则或资源。新增地图请从 [FBO 地图接口与新增地图指南](FBO_地图接口.md) 开始。
> **2026-12-26 统一报名更新**：FBO 的候场/报名名单已并入 `rims:signup`（`rims_signup_pending` + `rims_signup_game=5`）；`fbo:signup/limits` 把 FBO 的 `min_players..max_players` 交给统一校验，`rims:plan` 倒计时期间由 `rims:signup/announce|tick` 统一播报，归零走 `rims:signup/admit_check`，仅在线 `pending(5)` 转为 `fbo_participant` 并消费；`fbo:plan/admit_minister` 自动把调用者登记为统一 pending5（若已报名其他玩法则拒绝），取消/人数不足保留统一名单。旧 `fbo_pending` 仅由 `fbo:on_reload` 清理，不再参与任何流程。下文第 2、3、4 节及文末 `lobby/signup_*`、`fbo_pending` 等涉及旧实现的历史描述以本段和 [报名流程](报名流程.md) 为准。 **2026-12-26 晚补充**：`fbo:join`/`fbo:leave` 不再要求主世界维度（天坑对局中也可报名候场）；大厅倒计时统一使用顶部 `rims:lobby` BossBar 与随机 cue 0 音乐（由 `rims:plan/begin_countdown` 启动、`rims:plan/enter|cancel|release` 停止）；入场 `fbo:player/prepare` 保存回城点前若报名者仍在天坑对局，会先经 `rims:transfer/leave_pit` 退出天坑回主世界再继续清包/传送。

## 1. 隔离方式

- 所有命令都在新命名空间 `fbo`，入口是 `function fbo:<函数名>`（Minecraft 的函数 ID 用冒号，不是斜杠）。
- 新维度 `fbo:arena` 是独立的空岛维度；擂台只在这里用 `fill` 生成。
- 没有挂 `minecraft:load` / `minecraft:tick` 标签，不随原数据包自动启动；第一次调用 FBO 函数时由 `fbo:load` 懒初始化自己的计分板和默认配置。
- 不执行任何 `gamerule`、`difficulty`、`worldborder` 或原玩法开关命令。FBO 自己的 `forceload` 票据只加在 `fbo:arena`，终局/中止后释放。
- 计分板目标全部以 `fbo_` 开头；玩家标签全部以 `fbo_` 开头。
- FBO 对局中不用死亡机制：掉到淘汰线就转旁观，因此不需要改 `doImmediateRespawn` 等全局规则。

## 2. 使用方法

新增自定义维度通常需要让世界重新加载注册表，因此第一次装入（或更新维度 JSON）后请**退出重进世界 / 重启服务器**；只执行 `/reload` 不一定能注册新维度。之后可用 `/reload` 重载函数。

1. 玩家在任意维度执行 `/function fbo:join`（或点击 `help`/广播里的 `[点击加入候场]`）加入候场；`help` 和 `join` 成功提示也提供可点击的 `[退出候场]`。
2. 管理员执行 `/function fbo:start` 打开可点击的模式菜单（`[随机模式]`、`[to_death]`、`[to_top]`），也可直接执行 `/function fbo:start/random`、`/function fbo:start/to_death`、`/function fbo:start/to_top`。选中/直达后经通用开场计划 `rims:plan` 开启 60 秒聊天报名并全服广播；广播里的 `[点击报名]`/`[退出报名]` 可直接执行 `join`/`leave`，报名期间其他在线玩家（不限维度）可继续使用聊天按钮或命令，已候场者自动计入人数。
3. 倒计时归零后自动统计报名人数：`min_players ≤ 人数 ≤ max_players` 才调用 `game/start` 自动建台并发车；random 在本局发车时随机解析为 to_death 或 to_top 并广播实际规则；人数不足或超上限时广播原因，不发车并保留候场名单。倒计时期间重复 `start` 或任一 `start/*` 不会重置或延长，也不会改变已锁定模式。
4. 报名或对局中执行 `/function fbo:status` 查看状态；`/function fbo:stop` 在报名阶段取消本次报名并发通知，在对局阶段中止并送回所有参赛者。
5. 空闲时 `/function fbo:leave` 退出候场；`/function fbo:help` 查看游戏内命令索引（含点击加入/退出、`start` 菜单、三个 `start/*` 直达入口）。

管理员调试时，在主世界、空闲状态（报名进行中会拒绝）执行 `/function fbo:ministerstart`（按当前 `mode`；当前为 random 时会先随机再调试），或直接执行 `/function fbo:ministerstart/to_death` / `/function fbo:ministerstart/to_top` 先选择模式再发车：调用者会自动加入候场，本次发车跳过 `min_players` 门槛（临时按 1 处理，发车后恢复）；debug 专用规则为 **to_death 固定 10 秒后调用者获胜；to_top 固定 20 秒、调用者自动 1 分且只有调用者能得分**。若已有其他候场玩家会一起带入；正式 `start` 规则不受影响，具体规则见第 3、5 节。

也可以从命令方块或其他函数调用：`function fbo:start/random`、`function fbo:join` 等，不需要额外的入口包装。注意根 `function fbo:start` 现在是面向聊天点击的模式菜单，若由服务端/命令方块调用，其模式菜单按钮发给命令源而不是玩家；自动发车请用 `start/*`。

## 3. 玩法

本版把名字理解为“用击退手段把其他人送下擂台”的最多 8 人小游戏，支持 **to_death（最后存活者获胜，默认）** 与 **to_top（限时最高分获胜）**，并可用 **random** 在发车时随机抽取这两种实际模式之一：

- **报名→发车（2026-12-25 同步 `dac6339` 的 `rims:plan` 接入）**：根 `fbo:start` 只显示模式菜单；`start/random|to_death|to_top` 把请求模式写入 `#req_mode fbo_tmp` 并提交 `req_game=5 / req_mode=1 / req_parallel=1 / req_ticks=1200 / req_force=0` 调 `rims:plan/open`。受理进入 `fbo:plan/admit_signup` 后才把请求模式写入 `mode fbo_cfg`，并置 `#state=2`、`#signup=60`、`#wipe_done=0`。`fbo:plan/build` 启动分 tick 清场 `fbo:arena/wipe_start`（每 tick 清 28 层）；清场完成由 `arena/wipe_step` 调 `rims:plan/ready`，倒计时与清场并行，倒计时归零仍未完成则进入计划阶段 5 等待。`fbo:plan/countdown_start` 只负责广播；`fbo:plan/countdown_tick` 每 tick 读取 `plan_timer`，仅整秒更新 `#signup` 并直接调用 `fbo:lobby/signup_announce`。阶段 4 `fbo:plan/enter_signup` 把 `#state` 置 0 并核对报名人数：在 `[min_players,max_players]` 内调用 `fbo:game/start` 消费清场完成标志、解析地图、建图并发车；人数不足或超上限时置 `plan_reject=1` 与 `#abort_silent=1`，由 `rims:plan/enter` 走取消释放槽位并保留候场。`ministerstart` 经 `ministerstart/open` 以 `req_mode=2/req_ticks=0/req_parallel=0` 提交计划：`fbo:plan/admit_minister` 临时改 `min_players=1`、`top_duration=20` 并进入 `state=3` 清场，清完 ready 后立即入场，`enter_minister` 发车后恢复配置；清场失败也走 abort 回滚。`fbo:stop` 若发现 FBO 自己的计划仍在阶段 1..5，先 `rims:plan/cancel` 走 `fbo:plan/abort`，不再继续停局；对局中则走 `fbo:game/stop`。`fbo:game/start` 也允许空闲时直接调用，但会先做 `rims:plan/taken` 互斥检查，并在 `#wipe_done≠1` 时进入 `state=3` 清场、完成后经 wipe 回调重新调用；state 1..3 均拒绝。
- **模式选择与 random**：空闲时管理员在聊天栏用 `fbo:start` 的三个可点击按钮（或运行三个 `start/*` 子命令）直接设定模式并开启报名，`mode fbo_cfg` 可取值 0=to_death、1=to_top、2=random；注意根 `start` 是聊天点击菜单，服务器/命令方块/自动调用请用 `start/*`。空闲时玩家/管理员也可用 `mode/to_death`、`mode/to_top`、`mode/random` 仅预选下一局，报名期间它们均被拒绝。`fbo:plan/countdown_start` 与 `lobby/signup_announce` 按 `mode fbo_cfg` 显示对应规则；进入 `game/start` 后把配置快照 `#mode fbo_tmp = mode fbo_cfg`，若为 2 则 `execute if score #mode fbo_tmp matches 2 store result score #mode fbo_tmp run random value 0..1` 仅解析一次；之后淘汰、计分、复活、标题、HUD 全部读实际 `#mode`（0/1）。报名本身不修改玩家所在维度、背包、效果或已候场的标签。
- **地图接口（2026-12-24；2026-12-25 补充）**：`fbo_cfg` 新增 `map` 配置；**当前只启用 `1=mapgen`**，旧 `0=classic49` 已停用并从地图函数标签移除（文件仅作参考）。`config/defaults` 把 `0` 或越界值统一改回 `1`；`game/start` 先调 `fbo:map/resolve` 快照 `#map fbo_tmp`、初始化 `#map_ok=0/#fall_y=56` 并调用 `#fbo:map/meta`，未注册或越界提示后回退 `1=mapgen`。最新流程先用 `arena/wipe_start` 分 tick 清空管理区（每 tick 清 28 层，完成后置 `#wipe_done=1`），再在 `game/start` 中 `reserve_chunks → map/resolve → #fbo:map/build`；地图 build 必须置 `#build_ok=1`，失败会 `abort_start`，不再进入发车流程。MapGen 位于 `mapgen/`，正式流程不再直接调用旧的 `arena/build`、`lobby/enter` 坐标或 `mode/fall_top` 坐标。地图契约、模板、复制/登记步骤和验收以 [FBO 地图接口与新增地图指南](FBO_地图接口.md) 为准。
- 当前每次正式发车由 `1=mapgen` 抽一张 49×49 随机整图：`pillars`（四柱，权重 40）、`moat`（环形护城河，权重 30）、`ziggurat`（阶梯神庙，权重 30），顶面 y=64、人站在 y=65。原经典图 `classic49` 文件保留但已停用，不再进入正式流程。其他地图的形状/高度/出生点/淘汰线由对应模块定义（管理区见第 4 节 `map` 与接口指南）。
- 空闲时可用 `function fbo:mode/to_death`、`function fbo:mode/to_top` 或 `function fbo:mode/random` 预选模式；报名期间（state=2）及对局中模式命令均拒绝，要改模式先 `stop` 取消报名再用 `start/*` 或 `mode/*` 选择。正式发车时 `game/start` 快照并解析 random，对局中不可切换。
- 新装备配套场地：四角各有一个 5×5 的贯通缺口（可直接击落、可用羊毛搭桥/封口，都不压出生点），内圈有四根 3×3×2 的深板岩砖掩体柱（挡住平射箭线、可绕柱近战，柱子顶面可垫羊毛上去捡箭）。场地不上屋顶，避免天降箭落在无法到达的顶上。
- 最多 8 个随机分配、面向中心的出场点，默认图围在台面上；新图在 `spawn` 钩子中按 `fbo_slot` 1..8 提供各自出生点。
- 入场清空背包、清效果，设冒险模式；每人发一组 64 个白色羊毛（带 `minecraft:can_place_on: {}`，因此冒险模式也能放置来搭桥/挡箭，但仍不能破坏擂台）、一根击退 I 木棍、一把冲击 II 且无法破坏的弓、一把效率 V 且无法破坏的剪刀，并给抗性提升 V（放大器 4、无限、隐藏粒子）避免被意外打死；同时给发光（`minecraft:glowing`，放大器 0、无限、隐藏粒子），让所有存活参赛者隔着方块也能看见彼此。剪刀带 `fbo_kit:"shears"` 标记，附魔效率 V、`minecraft:unbreakable: {}`，冒险模式可通过 `minecraft:can_break` 只破坏 `minecraft:white_wool`（不能破坏擂台、掩体柱或其他方块）。
- **开局饱和与短暂负面效果**：`player/equip` 在抗性 V、发光之后额外给持续饱和（`minecraft:saturation`，放大器 0、无限时长、隐藏粒子），因此从开局起整局拥有饱和；to_top 每次复活重新调用 `equip`，也会补回持续饱和。`game/start` 在给所有 `fbo_alive` 发装之后，再分别以 `effect give @s minecraft:slowness 2 3 true` 给 2 秒缓慢 IV（amplifier 3）、以 `effect give @s minecraft:blindness 2 0 true` 给 2 秒失明；这两条只在发车函数里执行一次，`equip`/`fall_top` 不含它们，所以复活不会再次被缓慢或失明。`help` 的装备提示同步说明。
- 木棍、弓和剪刀分别带 `fbo_kit:"stick"` / `fbo_kit:"bow"` / `fbo_kit:"shears"` 自定义数据，补装时只数这三件初始装备，不会把普通木棍/弓/剪刀误当成补装目标。FBO 羊毛也带 `fbo_kit:"wool"` 标记，供放置成就精确识别。
- **临时羊毛**：对局中在 `fbo:arena` 用 FBO 白色羊毛放下的每块羊毛，都会被 `placed_block` 成就奖励函数（`advancement/blocks/place.json` → `blocks/on_place`）捕获；它从玩家眼睛沿视线以 0.05 格步进、最远 5.0 格找白羊毛，在方块坐标召唤带 `fbo_wool_tracked` 的 marker，并把 `fbo_wool_age` 设为 100。`game/tick_in_arena` 每 tick 调 `blocks/tick`，marker 扣 1；到 0 时若该格仍是白色羊毛就 `setblock ... air`，随后删除 marker，所以正常追踪时是**放置后约 100 tick（5 秒）自动消失**，每块独立计时。若羊毛被其他方式提前拆掉，marker 发现自己下方不是白羊毛就删除，不再清除该格后来的方块。`game/start` 发车前的 `arena/wipe` 会整区清空（所有方块和非玩家实体），因此也清掉旧地图、旧羊毛与旧 marker；`game/cleanup` 与 `game/stop` 仍调 `blocks/clear_all`：先删除仍有效的标记，再对 forceload 的 4×4 区块（x/z=-32..31）从 y=-64 到 y=319 逐段执行 `minecraft:air replace minecraft:white_wool`（55 段、每段最多 28672 格，不超过默认修改上限）。终局/中止清理不依赖 marker 是否命中，整个已加载游戏区的白色羊毛都会被清掉，包括漏标的临时羊毛；计时到期仍使用 marker 路线。
- 对局中默认每 100 tick（5 秒）在随机一名存活玩家上方 30 格生成一支可拾取的箭；箭落在 `fbo:arena`，持续到本局结束。频率可由 `arrow_interval` 调整。旧版默认 40 tick 会在更新后首次加载 FBO 配置时由 `fbo:config/defaults` 一次性迁移为 100 tick（用 `fbo_meta` 的 `#arrow_default_100` 记录迁移已完成），其他合法自定义值不覆盖。
- 对局中默认每 200 tick（10 秒）再在随机一名存活玩家上方 30 格生成一颗末影珍珠，`PickupDelay:10s`，落在 `fbo:arena`，捡起后可投掷传送；频率由 `pearl_interval` 调整（默认 200，范围 100..7200 tick）。`game/start` 把 `#arrow_timer`、`#pearl_timer`、`#kit_timer` 清零；`kit/tick` 分别累计，达到阈值后调用 `kit/drop_arrow`、`kit/drop_pearl` 或 `kit/refill_all` 并把对应计时清零。终局与中止时 `arena/clear_drops` 还会清除投掷出去的 `minecraft:ender_pearl` 实体。原版末影珍珠落地有 5% 概率生成末影螨；FBO 不使用末影螨机制，`game/tick_in_arena` 在 state=1 守卫之后每 tick 执行 `kill @e[type=minecraft:endermite]`，`arena/clear_drops` 也追加同一清理，因此 FBO 对局中珍珠仍可传送但不会留下末影螨，终局/中止/下次发车前会清掉残留。
- 默认每 1200 tick（1 分钟）检查所有存活玩家的整套装备：白色羊毛少于 64 个时补回 64 个；初始木棍、弓或剪刀缺失时各补一件。检测覆盖整背包（含副手），不动箭和其他物品；补装间隔可由 `refill_interval` 调整。
- **to_death**：每 tick 经 `player/probe_height` 读取存活玩家 Y 并与当前局 `#fall_y fbo_tmp` 比较；**Y ≤ `#fall_y` 即淘汰**（当前 MapGen 三种图均为 56，其他地图可在 `meta` 声明）：移出存活名单、清包清效果、改旁观并调用 `#fbo:map/spectate`（默认图送到擂台上空俯视）。两人及以上参赛（`#participants ≥ 2`）时，只剩 1 名存活者则该玩家获胜并加 1 胜场；0 人存活则平局。单人测试局（`#participants = 1`）：存活 1 人时不结算并继续自调度，掉箭/补装计时照常；玩家落台后存活 0 人，按平局调用 `finish` 并送回。管理员可随时 `stop`。
- **to_top**：同一动态高度线 `Y ≤ #fall_y`（当前 MapGen 为 56），但掉台玩家不淘汰：立即清背包/效果，调用 `#fbo:map/spawn` 随机传送到八个出生点之一（核心临时将 `fbo_slot` 换成 `random value 1..8`，传送后恢复），重新 `player/equip`（其中包含发光、剪刀、羊毛与持续饱和）并发持续生命恢复 V（amplifier 4），再用 `player/probe_height` 将 `fbo_py` 重置为实际 Y（不再写死 65）。`fbo_alive` 从不缩减；每 tick 继续自调度直到 `#elapsed >= #top_total`，与剩余人数无关。普通伤害用抗性 V + 再生 V 抑制，核心是积分而非耗血。复活不会再次施放开局 2 秒缓慢/失明。
- **to_top 归因**：`fbo:mode/hurt` 由自定义 `entity_hurt_player` 成就奖励触发，每次先 `advancement revoke @s only fbo:mode/hurt`，仅在 to_top 进行中把当前 `execute on attacker` 的有效存活参赛者槽位写入 `#hit_att fbo_tmp`，再以受害者 `@s` 调 `mode/record_hit`；自伤忽略，记录 victim 的 `fbo_last_hit=攻击者槽位` 与 `fbo_hit_time=#elapsed`。掉台时 `fall_top` 若发现 `0 ≤ #elapsed - fbo_hit_time ≤ top_score_window fbo_cfg` 且 `fbo_last_hit≥1`，则给该槽位参赛者 `fbo_score +1`，然后清空受害者记录。超时/环境/自己导致的掉台不得分；同一次掉台只计一次。
- **to_top 结算**：时间到取 participant 的最高 `fbo_score`；最高分≥1 时所有同分者成为 `fbo_winner` 并 `fbo_wins +1`，1 人/多人分别显示胜者/并列胜者标题与广播；全为 0 分则平局。`scoreboard objectives setdisplay sidebar fbo_score` 在开局显示积分榜，结算或 `stop` 时按 `colorparty`/`bridge` 的既有权衡恢复 `scoreboard objectives setdisplay sidebar rims_hud`；actionbar 由 `mode/tick` 展示向上取整的剩余秒数。若单独使用 FBO、没有 `rims_hud`，恢复命令失败但分数清除后侧栏自然为空。
- **管理员调试分支**（仅 `ministerstart` 设置 `#debug fbo_tmp=1`，并给调用者 `fbo_debug_admin` 标签；正式 `start` 时 `#debug=0`）：`ministerstart` 调用期间临时设置 `min_players=1`、`top_duration=20` 供 `game/start` 快照，返回后还原。to_death 在 `tick_in_arena` 中改为 `#elapsed>=200` 即调 `finish`，`finish_to_death` 把 `fbo_debug_admin` 直接标为 `fbo_winner` 并 `fbo_wins +1`，忽略存活人数；to_top 的 `start_top` 把调用者的 `fbo_score` 设为 1（其他人为 0），`give_point` 对非调用者提前 `return 0`，使调用者保持唯一最高分并在 `#top_total=400` 时正常结算。`game/cleanup` / `game/stop` 清除调试标签并把 `#debug` 归零；`ministerstart` 发车失败也会回滚。调试发车同样经地图接口解析/建图（当前只启用 `map=1`，每次随机抽一张 MapGen 整图；设 `0` 会被改回 `1`）。
- 两种模式最终都由 `game/finish` 调对应 `mode/finish_to_*`、`event/on_finish` 及 `game/cleanup`；清理负责取消调度、送回主世界原坐标、恢复生存、移除 FBO 装备/标签/分数、清掉落物、调用 `#fbo:map/cleanup`、清掉残留的临时羊毛与追踪 marker，并释放 forceload。

注意：入场会清空背包与效果，离场统一变生存模式，**不还原入场前的背包、装备、模式和具体状态**（与现有小游戏常见的统一入场/离场做法一致）。to_top 每次复活也清背包和效果后重发装备，因此该模式不保留玩家捡到的额外箭、末影珍珠或临时物品。需要原样保留物品时必须先扩展存档/归还逻辑。

## 4. 配置

共九项，保存在 FBO 自己的 `fbo_cfg` 计分板：

| 键 | 默认 | 合法范围 | 说明 |
| --- | ---: | ---: | --- |
| `min_players` | 2 | 1..8 | 发车所需最少候场人数 |
| `max_players` | 8 | 2..8 | 最多入场人数，也是 `join` 的候场上限 |
| `arrow_interval` | 100 | 10..1200 | 每多少 tick 掉一支箭（默认 5 秒一支；旧默认 40 自动迁移一次） |
| `pearl_interval` | 200 | 100..7200 | 每多少 tick 掉一颗末影珍珠（默认 10 秒一颗，独立于掉箭计时） |
| `refill_interval` | 1200 | 200..72000 | 每多少 tick 检查并补装一次（默认 1 分钟） |
| `mode` | 0 | 0..2 | 0=to_death，1=to_top，2=random（发车时随机解析）；空闲时可用 `mode/*` 预选，或由 `start/*` 设置后开启报名 |
| `top_duration` | 180 | 10..3600 | to_top 限时秒数；发车时 ×20 后快照到 `#top_total` |
| `top_score_window` | 200 | 20..1200 | 掉台时最后一次玩家伤害的有效追溯窗口（tick） |
| `map` | 1 | 1..999 | 发车使用的地图编号；当前只启用 `1=mapgen`（每次发车随机抽取整图模块）。`0=classic49` 已停用，加载时 `0`/越界值改回 `1`；其他编号须在 `tags/function/map/*.json` 注册，未注册编号发车时回退 `1=mapgen` |

在游戏内修改：

```mcfunction
scoreboard players set min_players fbo_cfg 2
scoreboard players set max_players fbo_cfg 8
scoreboard players set arrow_interval fbo_cfg 100
scoreboard players set pearl_interval fbo_cfg 200
scoreboard players set refill_interval fbo_cfg 1200
scoreboard players set top_duration fbo_cfg 180
scoreboard players set top_score_window fbo_cfg 200
scoreboard players set map fbo_cfg 1
```

`function fbo:load` 只给缺失或越界的键补默认值（`mode` 合法范围 0..2，旧存档的 0/1 合法保留；`map` 合法范围 1..999，缺失补 1，若为旧 `0` 或越界值则改回 1），不会覆盖其他合法配置；还会在旧存档缺少 `#signup` 时补 0。现在由管理员 `start` 菜单或 `start/*` 开启固定的 60 秒聊天报名倒计时（不是配置项），倒计时结束才可能自动发车；报名阶段可继续 `join`/`leave`、调整人数阈值，但不能用 `mode/*` 改已经锁定的模式，要换模式先 `stop`。`mode` 和 `map` 都在 `game/start` 发车时快照（`map` 由 `fbo:map/resolve` 写入 `#map fbo_tmp` 并调用元数据钩子，失败回退 `1=mapgen`；`config/defaults` 每次加载把 `0` 或越界值统一设为 `1`，不再保留 classic49 的旧 0），`top_duration` 开局快照，`top_score_window` 每次掉台读取当前值，建议开局前配置好。`map` 用 `/function fbo:map/list` 查看已注册条目后，`/scoreboard players set map fbo_cfg <编号>` 选择。

## 5. 玩家可见入口

| 函数 | 作用 |
| --- | --- |
| `fbo:join` | 任意维度玩家（包括天坑对局中的玩家）加入统一报名候场（`rims_signup_pending` + `rims_signup_game=5`）；报名中由 `rims:signup` 统一播报人数；对局中、清场中、满员或重复报名会拒绝。正式入场时若仍在天坑对局中，会先退出天坑再继续 FBO 候场转场 |
| `fbo:leave` | 空闲或 FBO 报名/备场阶段退出统一候场（只退 FBO 的 pending5）；对局中不可退出 |
| `fbo:start` | 管理员空闲时在聊天栏显示模式菜单：`[随机模式]`、`[to_death]`、`[to_top]` 三个可点击按钮；报名中重复调用只提示，不重置；对局中拒绝 |
| `fbo:start/random` | 管理员空闲时设 `mode=2`（发车时随机解析 to_death/to_top）并开启 60 秒报名（state 2、#signup=60）；报名中拒绝且不重置 |
| `fbo:start/to_death` | 管理员空闲时设 `mode=0` 并开启 60 秒报名；报名中拒绝且不重置 |
| `fbo:start/to_top` | 管理员空闲时设 `mode=1` 并开启 60 秒报名；报名中拒绝且不重置 |
| `fbo:ministerstart` | 管理员空闲调试发车：按当前 `mode`（random 会先随机解析），主世界调用者自动加入候场，临时 `min_players=1` / `top_duration=20` 通过并发车；to_death 10 秒后调用者胜，to_top 固定 20 秒、调用者自动 1 分且仅调用者得分；原配置返回后恢复；报名中拒绝 |
| `fbo:ministerstart/to_death` | 先选择 to_death 再调用 `ministerstart`；对局中或报名中拒绝 |
| `fbo:ministerstart/to_top` | 先选择 to_top 再调用 `ministerstart`；对局中或报名中拒绝 |
| `fbo:mode/to_death` | 仅空闲时选择 to_death；报名中或对局中拒绝 |
| `fbo:mode/to_top` | 仅空闲时选择 to_top；报名中或对局中拒绝 |
| `fbo:mode/random` | 仅空闲时选择 random（发车时随机解析）；报名中或对局中拒绝 |
| `fbo:stop` | 报名中：取消 `rims:plan` 开场计划并退出报名（不发车、保留候场、释放计划槽）；对局中：中止、清调度并送回全部参赛者（入场时计划槽已释放，不再调用 `release`，不触碰其他玩法正在使用的计划与音乐） |
| `fbo:status` | 只读显示状态（空闲/报名中/对局中）；空闲/报名中显示配置模式（random 显示发车时抽取），对局显示已解析的实际模式；报名中还显示剩余秒数与已报名人数，对局中显示存活/参赛人数、已进行 tick 与 to_top 剩余秒数 |
| `fbo:map/list` | 所有人；当前只列出启用的 `1 mapgen（随机模块）` 及将来新登记的固定图，并提示用 `map fbo_cfg` 选图与阅读接口文档；`0 classic49` 已停用 |
| `fbo:help` | 显示命令与配置说明；加入候场、退出入口、`start` 菜单及三个 `start/*` 直达入口、模式三项均为可点击聊天按钮 |
| `fbo:load` | 幂等初始化计分板和默认配置；每个入口及 `start` 都会调用 |

## 6. 文件索引

```text
data/fbo/
├─ advancement/
│  ├─ blocks/place.json              # 临时羊毛放置触发器（placed_block）
│  └─ mode/hurt.json                 # to_top 玩家受伤归因触发器（entity_hurt_player）
├─ dimension/arena.json              # 新维度 fbo:arena，全空气 flat，无结构/湖/特性
├─ dimension_type/arena.json         # 384 高度，独立默认时钟 fbo:arena，自定义天空/雾色
├─ world_clock/arena.json            # {}
├─ loot_table/kit/
│  ├─ stick.json                     # 击退 I 木棍 + fbo_kit 标记
│  ├─ bow.json                       # 冲击 II、无法破坏的弓 + fbo_kit 标记
│  ├─ shears.json                    # 效率 V、无法破坏的剪刀，冒险模式仅可拆白羊毛
│  └─ wool.json                      # 64 个白色羊毛，带 fbo_kit:"wool" 与冒险放置许可
└─ function/
   ├─ load.mcfunction                # FBO 计分板 + 默认值（幂等）
   ├─ plan/                          # rims:plan 钩子：admit/build/countdown_*/hold/enter/abort
   ├─ blocks/
   │  ├─ on_place.mcfunction         # placed_block 回调：撤销成就，沿视线找新放的白羊毛
   │  ├─ track_here.mcfunction       # 在羊毛坐标生成追踪 marker，设置 100 tick
   │  ├─ tick.mcfunction             # 每 tick 驱动所有追踪 marker
   │  ├─ tick_one.mcfunction         # 单块计时；羊毛已不在则删 marker
   │  ├─ expire.mcfunction           # 到点清除仍为白羊毛的方块并删 marker
   │  └─ clear_all.mcfunction        # 删除 marker，并分段扫描 4×4 区块全高度兜底清白色羊毛
   ├─ join / leave / start / stop / status / help.mcfunction
   ├─ start/                         # 三个模式直达入口（均在空闲时设 mode 并开 60 秒报名）
   │  ├─ random.mcfunction           # mode=2；发车时随机解析为 to_death 或 to_top
   │  ├─ to_death.mcfunction         # mode=0；设置后报名、锁定本局模式
   │  └─ to_top.mcfunction           # mode=1；设置后报名、锁定本局模式
   ├─ ministerstart.mcfunction       # 管理员调试发车：跳过 min_players；登记调用者；设置调试计时/判胜
   ├─ ministerstart/
   │  ├─ to_death.mcfunction         # 直接选择 to_death 并调试发车（10 秒调用者胜）
   │  └─ to_top.mcfunction           # 直接选择 to_top 并调试发车（20 秒、调用者 1 分最高）
   ├─ config/defaults.mcfunction     # 只补缺省，不覆盖合法值
   ├─ arena/
   │  ├─ reserve_chunks.mcfunction   # forceload add -32 -32 16 16
   │  ├─ wipe_start/wipe_step/wipe_step_one/wipe_cancel.mcfunction  # 分 tick 清场（每 tick 28 层），完成后置 wipe_done 并回调计划 ready / 预览 / 直调重入
   │  ├─ wipe.mcfunction             # 兼容入口：转调 wipe_start
   │  ├─ build.mcfunction            # 兼容别名：用已解析的 #map 转调 #fbo:map/build
   │  ├─ clear_drops.mcfunction      # 清 fbo:arena 内残留的物品/箭矢/末影珍珠/末影螨实体
   │  └─ release_chunks.mcfunction   # forceload remove -32 -32 16 16
   ├─ map/
   │  ├─ resolve.mcfunction          # 快照 map 配置、校验注册、初始化 #fall_y/#map_ok，失败回退1=mapgen
   │  └─ list.mcfunction             # 列出已登记地图（调用 #fbo:map/info）
   ├─ maps/
   │  ├─ classic49/                  # 原经典图(0)参考：已停用，不再登记到标签
   │  └─ _template/                  # 新图模板：meta/build/spawn/spectate/info/tick/cleanup，编号999且未登记
   ├─ lobby/
   │  ├─ signup_start.mcfunction     # 兼容入口：统一路由到 rims:plan/open，避免绕过全局互斥
   │  ├─ signup_tick.mcfunction      # 旧报名链遗留（最新 rims:plan 不调用）；保留仅为兼容，不参与当前计时/发车
   │  ├─ signup_announce.mcfunction  # 由 plan/countdown_tick 在整秒节点调用：广播剩余秒数、人数及可点击报名/退出
   │  ├─ signup_finish.mcfunction    # 旧报名链接遗留（最新 rims:plan 不调用）；当前人数检查在 plan/enter_signup
   │  ├─ signup_cancel.mcfunction    # game/stop 在 state2..3 或旧兼容入口调用：归零报名/清理备场并释放 FBO 自己的计划槽
   │  ├─ assign_slot.mcfunction      # 按随机顺序发 1..8 号
   │  └─ enter.mcfunction            # 对 fbo_alive 调用 #fbo:map/spawn（出生点已迁入各图模块）
   ├─ player/
   │  ├─ prepare.mcfunction          # 记录坐标、清包清效果、冒险
   │  ├─ equip.mcfunction            # 羊毛/木棍/弓/剪刀 + 抗性提升 V + 发光 + 持续饱和
   │  ├─ probe_height.mcfunction     # 写入 fbo_py
   │  ├─ eliminate.mcfunction        # 淘汰 → 旁观并调用 #fbo:map/spectate
   │  └─ release.mcfunction          # 回主世界原坐标、清 FBO 状态、生存
   ├─ game/
   │  ├─ start.mcfunction
   │  ├─ stop.mcfunction
   │  ├─ tick.mcfunction             # 调度入口：execute in fbo:arena
   │  ├─ tick_in_arena.mcfunction    # 清末影螨 → 测高/淘汰或复活 → 事件/kit/羊毛 tick → 终局判定 → 自调度
   │  ├─ finish.mcfunction           # 按模式调 finish_to_* → on_finish → cleanup
   │  └─ cleanup.mcfunction          # 取消调度、送回、调 #fbo:map/cleanup、清标签/分数/掉落物、释放区块票据
   ├─ mode/
   │  ├─ to_death.mcfunction         # 选择 to_death
   │  ├─ to_top.mcfunction           # 选择 to_top
   │  ├─ random.mcfunction           # 空闲预选 random（发车时随机抽取实际模式）
   │  ├─ prepare_player.mcfunction   # 每人初始化 fbo_score/fbo_last_hit/fbo_hit_time
   │  ├─ start_top.mcfunction        # 限时换算、侧栏显示、持续再生
   │  ├─ tick.mcfunction             # to_top actionbar 剩余秒数
   │  ├─ hurt.mcfunction             # 成就回调：撤销成就、捕获攻击者槽位
   │  ├─ record_hit.mcfunction       # 写受害者的最后攻击者与时间
   │  ├─ fall_top.mcfunction         # 掉台计分 + 立即清包回 #fbo:map/spawn 槽位、probe_height
   │  ├─ award_top.mcfunction        # 按槽位找到攻击者并发分
   │  ├─ give_point.mcfunction       # 攻击者 fbo_score +1 与反馈
   │  ├─ finish_to_death.mcfunction  # to_death 胜/平与标题
   │  └─ finish_to_top.mcfunction    # to_top 最高分/并列/平局与恢复 rims_hud 侧栏
   ├─ kit/
   │  ├─ tick.mcfunction             # 累计三个计时，到期调用掉箭/掉珍珠/补装
   │  ├─ drop_arrow.mcfunction       # 随机存活玩家上方 30 格掉一支箭
   │  ├─ drop_pearl.mcfunction       # 随机存活玩家上方 30 格掉一颗末影珍珠
   │  ├─ refill_all.mcfunction       # 清零补装计时并遍历存活玩家
   │  └─ refill_one.mcfunction       # 逐项检查并补齐羊毛、初始木棍、初始弓、初始剪刀
   └─ event/
      ├─ on_start.mcfunction
      ├─ tick.mcfunction             # 调用 #fbo:map/tick 后 return 0
      ├─ on_eliminate.mcfunction
      └─ on_finish.mcfunction
```

`zone/`、`stats/`、`ui/` 仍用 `.gitkeep` 预留为空目录；`kit/` 已存放装备与周期性掉箭/掉珍珠/补装逻辑。地图函数标签位于 `data/fbo/tags/function/map/`：`meta/build/spawn/spectate/info` 当前只登记 `mapgen`（1，每次随机抽整图），`classic49` 已停用，`tick/cleanup` 默认空数组；模板不登记。接口契约、复制模板、改编号和追加标签的完整步骤见 [FBO 地图接口与新增地图指南](FBO_地图接口.md)。

## 7. 状态与标签约定

- `fbo_state`：`#state` 为 0 空闲、1 对局中、2 报名中、3 备场分 tick 清场中（由计划 admit/build 或直接 start 的初次清场设置；清场回调再置 ready/入场或重入 start）；报名/清场只做开场准备，不运行对局 tick。
- `fbo_meta`：仅保存一次性迁移标记；`#arrow_default_100=1` 表示已将旧默认掉箭间隔迁移为 100 tick。该标记只增不清，避免重复覆盖管理员后来设置的值。
- `fbo_tmp`：`#pending`、`#alive`、`#participants`、`#slot`、`#elapsed` 等运行期临时/计数；**报名相关为 `#signup`（剩余秒数，0..60；旧存档由 `fbo:load` 补 0）**；装备相关为 `#kit_timer`、`#arrow_timer`、`#pearl_timer`、`#kit_wool`、`#kit_stick`、`#kit_bow`、`#kit_shears`；模式相关为 `#mode`（本局实际模式快照：`game/start` 从 `mode fbo_cfg` 复制，配置为 2=random 时在该处用 `random value 0..1` 解析为 0/1，后续只读实际 0/1）、`#20`、`#top_total`、`#top_left`、`#top_att`、`#top_age`、`#top_best`、`#top_winner_count`、`#hit_att`；地图相关为 `#map`（发车解析后的地图编号快照）、`#map_ok`（0/1，`map/resolve` 每次清零后由 `meta` 钩子置 1 表示注册成功）、`#fall_y`（当前局淘汰线，`map/resolve` 先置默认 56 再由 `meta` 钩子覆盖）；调试相关为 `#debug`（1=管理员调试局，默认/清理为 0）、`#dev_min_backup`、`#dev_top_backup`（仅 `ministerstart` 暂存原 `min_players` / `top_duration`，发车返回后还原）。掉箭、末影珍珠、补装三个周期计时在开局清零，并在各自触发时归零；`cleanup` 会清理本局掉落物、临时羊毛与 marker，但不会修改报名状态；报名取消/完成由 `lobby/signup_cancel`、`lobby/signup_finish` 清掉 `schedule` 并归零 `#signup`。`#participants` 每 tick 与 `#alive` 一起重算；正常 to_death 用它区分正常对局和单人局，to_top 完全不靠存活人数判断结束；调试 to_death 忽略存活人数按 200 tick 到点判调用者胜。
- `fbo_alive`：玩家当前存活；`fbo_slot`：1..8 出生点/槽位。
- `fbo_wins`：玩家累计胜场（to_top 并列胜者也按规则各 +1）；`fbo_py`：本 tick 高度取整；`fbo_rx/ry/rz`：入场前坐标 ×100；`fbo_score`：本局 to_top 得分（玩家目标，亦作为侧栏显示目标）；`fbo_last_hit`：最后攻击者槽位；`fbo_hit_time`：最后被玩家伤害的 `#elapsed` 时刻。
- 玩家标签：`fbo_pending` 候场、`fbo_participant` 本局参赛（含已淘汰旁观者）、`fbo_alive` 存活、`fbo_out` 已淘汰、`fbo_winner` 结算瞬间的胜者（送回前移除）、`fbo_debug_admin` 本局管理员调试发起者（仅 `ministerstart` 添加，cleanup/stop 移除）。
- 临时羊毛目标 `fbo_wool_age`（dummy，marker 上的剩余 tick，初始 100；随 marker 删除自动移除对应实体分数）。追踪 entity 是 `minecraft:marker`，带 `fbo_wool_tracked`；仅在生成瞬间短暂带 `fbo_wool_new` 供批量初始化分数，随后移除该标签。

对局循环由 `schedule function fbo:game/tick 1t` 自维持，每 tick 显式 `execute in fbo:arena` 后执行。正常 to_death：存活 ≥2 人时每 tick 调度；存活 1 人且参赛 1 人（单人局）也继续调度；存活 1 人且参赛 ≥2 人、或存活 0 人时调用 `finish`。调试 to_death（`#debug=1`）：`#elapsed<=199` 持续调度，`>=200` 调用 `finish` 并由 `finish_to_death` 直接判调用者胜。to_top（含调试）：仅按 `#elapsed < #top_total` 继续调度，到点 finish；玩家掉台只触发复活。终局、中止、平局都会 `schedule clear fbo:game/tick`。`player/release` 还会 reset `fbo_score`、`fbo_last_hit`、`fbo_hit_time`，`cleanup` 会去掉 `fbo_fall_victim`、`fbo_debug_admin` 标签并把 `#debug` 置 0。

报名期间不会启动 `game/tick`。倒计时由 `rims:plan` 推进：`fbo:plan/countdown_tick` 在整秒更新 `#signup` 并调用 `lobby/signup_announce`。清场由 `arena/wipe_step` 每 tick 推进 28 层；完成后按 `#wipe_mode` 回调：1 调 `rims:plan/ready`，2 回 `mapgen/all` 预览，3 重入 `game/start`。`fbo:plan/enter_signup` 人数不合格时置 `plan_reject`/`#abort_silent` 交给 `rims:plan/enter` 取消；`fbo:plan/abort` 清理清场调度、报名/调试状态与区块票据并释放侧栏。`fbo:stop` 在计划仍属 FBO 且处于阶段 1..5 时先调 `rims:plan/cancel`，对局中走 `fbo:game/stop`；对局入场后计划槽已释放，`stop` 不会按 `plan_game` 误释放其他玩法的槽位。`fbo:game/start` 在空闲时也可直调，但会做互斥检查并先进入 state3 分 tick 清场，不能用于绕过已有计划/报名。

## 8. 给后续功能的扩展点

**地图作者优先使用 `#fbo:map/*` 函数标签**，完整契约、执行上下文与模板见 [FBO 地图接口与新增地图指南](FBO_地图接口.md)；每张地图的钩子（`meta` 外）必须用 `execute unless score #map fbo_tmp matches <自己的编号> run return 0` 守卫，`info` 不需要守卫。`meta` 在 `map/resolve` 中运行，仅能用计分板/storage 写 `#map_ok` 与 `#fall_y`；`build`/`tick`/`cleanup` 在 `fbo:arena` 无固定 `@s`；`spawn`/`spectate` 以对应玩家为 `@s`；`info` 以查询者为 `@s`。当前唯一启用的 `1=mapgen`、已停用的 `classic49` 参考与模板 `_template` 均提供示例。下面的 `fbo:event/*` 是 FBO 更底层的事件钩子，目前仍是只有 `return 0` 的空函数，由核心流程自动调用，新增地图通常不需要改它们：

| 钩子 | 调用时机与上下文 |
| --- | --- |
| `fbo:event/on_start` | 开局布置完成后调用一次；正式报名发车时由 `rims:plan/enter` → `fbo:plan/enter` → `fbo:plan/enter_signup` → `fbo:game/start` 触发，执行者是服务端/命令源（不再是报名时的管理员玩家）；`ministerstart` 调试局仍继承调用者上下文。不要假定执行者、位置或在 FBO 维度 |
| `fbo:event/tick` | 对局中每 tick 调用；上下文在 `fbo:arena`，执行者是服务端/命令源 |
| `fbo:event/on_eliminate` | 刚淘汰一名玩家时调用；执行者/位置是该淘汰者，所在维度 `fbo:arena` |
| `fbo:event/on_finish` | 已判定胜者/平局、尚未送回玩家时调用一次；上下文在 `fbo:arena` |

往这些函数里加逻辑时，保留所需的执行上下文判断；不要把无条件 `return 0` 放在新逻辑之前。可扩展位置：

- `kit/`：已实现初始装备、掉箭、掉末影珍珠与补装，可在这里继续扩展新道具/技能；
- `zone/`：缩圈、障碍、机关、区域事件（在 `event/tick` 调用）；
- `stats/`：to_top 的 `fbo_score`/`fbo_wins` 已内置；连杀、击飞者统计等可扩展 `mode/give_point`（每次给分时 `@s` 为得分者）或 `on_finish`；to_death 仍可在 `event/on_eliminate` 记最近伤害，再在 `on_finish` 结算；
- `ui/`：to_top 已使用 `fbo_score` 侧栏与 actionbar，收尾恢复默认 `rims_hud`；Boss 条、音效、粒子等可继续扩展（注意不要影响其他玩法的侧栏）。

根目录的公开函数名（join/leave/start/stop/status/help）和 `map/list` 尽量保持不变；`ministerstart` 是管理员调试入口，`ministerstart/to_death`、`ministerstart/to_top` 是直接选模式并调试发车的包装函数。新功能优先放到对应子目录，旧入口只增加调用。新增地图不要改 `game/start`、`lobby/enter`、`tick_in_arena` 等核心文件，而是新建 `function/maps/<名字>/*` 并在 `tags/function/map/*.json` 登记（5 个必需/推荐标签 + 可选 `tick`/`cleanup`）。

## 9. 验证与已知边界

- 同步最新 `dac6339` 并保留本地修复后，`python tools/check_pack.py` 静态检查通过：函数总数 **1936**、被检查引用 **6936** 条、宏 **500** 处、JSON 命令行 **1215** 条；`git diff --check` 通过。FBO 分 tick 清场、建图结果校验、计划互斥、侧栏所有权与旧 FBO 功能共存；下列历史验收记录中的旧计数与旧流程描述仅代表当时版本，最新流程以上文为准。
- **2026-12-24 点击报名与 `start` 三模式改造（尚未实机验证，静态检查通过）**：根 `start` 变为聊天栏三按钮菜单（`[随机模式]`/`[to_death]`/`[to_top]`），新增 `start/random`、`start/to_death`、`start/to_top` 三个子函数（空闲设 `mode fbo_cfg=2/0/1` 后调用 `signup_start`；报名中拒绝且不重置），新增 `mode/random`（仅空闲预选），`mode/to_death`、`mode/to_top` 改为 state1..2 都拒绝，`config/defaults` 接受 mode 0..2，`game/start` 在快照后把配置 2 用 `random value 0..1` 解析为实际 `#mode` 0/1（后续逻辑只读实际值），`status` 空闲/报名可显示 random，`lobby/signup_start`、`signup_announce`、`join`、`help` 加入可点击的 `[点击报名]`、`[退出报名]`、菜单及三个 `start/*` 入口，开场/倒计时广播带对应模式说明。静态预期流程：玩家候场→管理员 `start` 点模式（或直接 `start/*`）→state=2、`#signup=60`、模式锁定→报名中点击报名/退出与 `join`/`leave` 同样生效且广播实时人数→到点人数达标调用 `game/start`，random 只解析一次为 0/1→TAB/计时/计分/结算使用实际模式。报名中 `start`/`start/*` 不重置不算错误，`mode/*` 应失败，人数不足/超上限保留候场。尚未实机确认 tellraw 的 `click_event.run_command`/`hover_event.show_text` 在现代客户端可点击、按钮文字显示、random 解析与旧存档 mode 迁移正常。
- 管理员调试入口未实机运行；静态审查时的预期：`ministerstart` 在主世界空闲时清理/登记 `fbo_debug_admin`、置 `#debug=1`、临时保存并设置 `min_players=1` / `top_duration=20`，调用 `game/start` 后都恢复并在启动失败时回滚；to_death 调试局第 200 tick 由 `finish_to_death` 判调用者获胜；to_top 调试局 `start_top` 在 `prepare_player` 清零后把调用者设为 1 分，`give_point` 对非调用者直接返回，`#top_total=400` 到点由正常 `finish_to_top` 判调用者胜；结束后 `cleanup` 清掉调试标签与开关，下一局正式 `start` 不受影响。建议实机按使用说明第 6 节逐项走查，并额外验证“调试局结束后再开正式局”。
- 未启动 Minecraft，未做实际发车、击落、回城、旁观或新维度注册测试；实机验收时应至少走一遍：加入→发车→检查新场地（四角缺口/四根掩体柱/出生点不卡墙）与全套初始装备（木棍、弓、羊毛、剪刀）→用羊毛在缺口搭桥和垫柱并观察约 5 秒自动消失→用剪刀提前拆掉羊毛→等待约 5 秒看到箭并从天上拾取→等待约 10 秒确认末影珍珠生成并落地、拾取并投掷确认传送→等待 1 分钟确认缺失装备（含剪刀）被补齐→击落→淘汰→最后一人→回城；以及管理员中途 `stop`。
- 本轮新增内容还需实机确认：`loot_table/kit` 的组件与附魔能被 26.3 接受、`fbo_kit` 物品标记能按预期计数、箭与末影珍珠物品实体能在擂台上方生成并在冒险模式下拾取、`refill_interval`/`arrow_interval`/`pearl_interval` 到点触发、终局/中止后地面掉落物和投掷出去的末影珍珠被清理。**双模式还需重点实机验证**：自定义 `entity_hurt_player` 成就奖励是否在每次受伤时触发且 `advancement revoke` 后可重新触发；`execute on attacker` 在近战与弹射物下是否都能取到攻击者并正确写槽位；`top_score_window` 边界；to_top 掉台当 tick 是否能立即在随机出生点复活且恢复满状态；侧栏 `fbo_score` 显示/排序与结束恢复 `rims_hud` 是否生效；到点最高分/并列/全 0 平局及 `stop` 在 to_top 中的清理。若只做函数/JSON 资源（含 advancement）改动可用 `/reload`；修改维度注册相关 JSON 后仍需重启世界。
- **本轮新增的剪刀与临时羊毛尚未实机验证**：需确认 Minecraft 26.3 接受 `loot_table/kit/shears.json` 的 `minecraft:unbreakable`、`minecraft:can_break`（本次写法为 `{"blocks":"minecraft:white_wool"}`）与 `minecraft:efficiency:5`，冒险模式下剪刀能且只能拆白羊毛，耐久不消耗，丢失后能由 `kit/refill_one` 补发。临时羊毛需确认：`placed_block` 成就奖励在每次放置后触发且 `advancement revoke @s only fbo:blocks/place` 可再次触发；`on_place` 在玩家出生点/实际放置时的上下文、眼睛锚点与朝向步进能命中平放、贴墙、朝上/朝下等放置方式；marker 在 100 tick 后清除且只清仍为白羊毛的方块；提前拆除不会误删同格后来的方块；`start` 发车前、`stop` 与终局 `cleanup` 后无残留羊毛/marker。若未命中，优先检查成就条件、回调执行位置与方块坐标对齐；终局/中止清理已由全区域兜底覆盖，不依赖射线命中。
- **2026-12-24 实机反馈后的修复**：玩家反馈三处问题，均已定位到代码并修复。① 淘汰/复活线从 `fbo_py=..58` 下移两格为 `..56`，同步修改两模式的开局提示与文档。② `mode/fall_top` 第 5 行原先把 `if score @s fbo_last_hit fbo_tmp matches` 与 `operation ... = @s fbo_last_hit fbo_tmp` 写错，实际日志报 `Failed to load function fbo:mode/fall_top ... 错误的命令参数 at position 33: ..._last_hit <--[HERE]`，导致 to_top 落台后不结算/不复活；现改为 `if score @s fbo_last_hit matches 1..` 与 `operation ... = @s fbo_last_hit`。③ 同时从实机日志发现 `kit/refill_one` 5 条 `if score ... < 数字` 不是合法比较语法（变量比较需另一记分项，常量应使用 `matches`），报 `Failed to load function fbo:kit/refill_one ... 错误的命令参数 at position 44: ... < 64 run <--[HERE]`；现改为 `matches ..63`（羊毛少于64）或 `matches ..0`（初始装备数为0），恢复周期补装。羊毛残留方面，`blocks/clear_all` 原来仅清 marker 命中的方块，当时改为在删除 marker 之外，对整个 forceload 3×3 区块（x/z=-16..31）的 y=-64..319 分 28 段过滤清白色羊毛，独立于放置射线追踪；即使自动5秒计时漏标，终局/stop/下一局start都会兜底清除。该清理区后来随擂台扩大更新为 4×4 区块 55 段，见本条之后的最新变更；仍建议用最新文件 `/reload` 后在游戏内复测，以上为静态复核及日志确认，不是我自己在客户端实测通过。
- 静态检查通过不等同于实机通过：`advancement` 的触发器条件、`@s`/`execute on attacker` 的上下文、`loot give`/`effect`/title 等命令的实际运行结果，以及 to_top 伤害归因和紧邻边界 tick，都需要在 Minecraft 26.3 中验证；本开发环境未启动游戏/服务器。
- 新维度第一次注册可能需要重启世界；`start` 先由 `arena/reserve_chunks` 对 `forceload` 4×4 区块（x/z=-32..31），`arena/wipe` 再分 55 段清空 x/z=-32..31、y=-64..319（每段最多 28672 格，低于原版 `max_block_modifications` 默认上限 32768）并清非玩家实体，然后 `#fbo:map/build` 建当前图；不依赖其他数据包调高该规则。
- 回城依赖把入场前坐标写入玩家实体 `Pos` 再传送到主世界；若实机发现坐标同步/精度问题，优先改为宏传送或固定安全回城点，不要改主世界规则。
- 当前报名/候场不限维度（`fbo:join`/`fbo:leave` 不再检查主世界；管理员 `fbo:ministerstart` 仍要求主世界，天坑对局中报名的玩家会在 FBO 入场清包/传送前自动退出天坑）；不支持队伍、对局中途加入、断线重连恢复或服务器重启后的对局/报名自动恢复；管理员 `stop` 可清理卡住的对局或报名。`fbo:on_reload` 会在 `/reload` 时清理孤立的 state2/3（报名或清场）并释放票据，但正在运行的对局 tick 仍可能被 reload 打断，建议只在对局空闲时 reload；异常时用 `fbo:stop` 收尾。
- 报名/清场/对局中执行 `/reload` 仍可能清掉已调度的函数；`fbo:on_reload` 负责回收孤立的报名/清场状态，进行中的对局异常时用 `fbo:stop` 收尾。最新 `dac6339` 改用 `arena/wipe_step` 每 tick 清 28 层，不再依赖单条巨大 fill 链。
- **2026-12-24 擂台扩大（尚未实机验证）**：默认地图 `classic49` 由旧 27×27 扩为 49×49，加载/清理区为 4×4 区块；四角缺口由 3×3 扩为 5×5，四根掩体柱由 2×2×2 改为 3×3×2，中心标点改为 5×5，出生点外扩至半径约 21 格（8 个槽位坐标现已位于 `maps/classic49/spawn.mcfunction`，`lobby/enter` 与 `mode/fall_top` 不再内嵌坐标）。`blocks/clear_all` 仍扫描 x/z=-32..31 全高度（55 段、每段 64×64×7=28672<32768）。实机需复测新尺寸、出生点是否卡方块及大范围填充表现；旧存档需在非报名/对局时 `/reload` 后重新发车以重建擂台。
- **2026-12-24 地图接口（尚未实机验证，静态检查/契约检查通过）**：`map fbo_cfg` 默认0、合法0..999；新增 `map/resolve`、`map/list`、`arena/wipe`、`maps/classic49/*`、`maps/_template/*`（未登记）及 `tags/function/map/*`。`game/start` 现按序 reserve→wipe→`#fbo:map/build`；`lobby/enter` 调 `#fbo:map/spawn`；`tick_in_arena` 用 `#fall_y`；`fall_top` 调 `#fbo:map/spawn` 后 `probe_height`；`eliminate` 调 `#fbo:map/spectate`；`event/tick` 调 `#fbo:map/tick`；`cleanup`/`stop` 调 `#fbo:map/cleanup`。需要实机重点验证：函数标签在 26.3 中加载/调用、模板新图（示例 9×9 石台）完整可发车、非 default 图 `#fall_y` 淘汰/复活、切成新图时旧图清理与 `arena/wipe` 清空无残留、未注册/越界回退、`map/list` 输出，以及 `/reload` 后标签更新。验收清单见接口指南第 6 节和使用说明第 6 节第 14–15 条。

- **2026-12-24 后续修复：冲击 II 与 MapGen 默认启用**：`loot_table/kit/bow.json` 的 `minecraft:punch` 由 1 改为 2，`player/equip` 注释与 `help` 同步为冲击 II；已发放的旧弓不会追溯修改，需补装或下一局重新发放，更新后先 `/reload`。`config/defaults` 的 `map` 缺失默认改为 `1`，越界回退仍为 `0`；旧存档在 `map=0` 且 `fbo_meta` 的 `#mapgen_default_1` 未写入时一次性迁移为 `1` 并写入标记，之后显式设的 `0` 不再被覆盖。`map/list`、`help` 与文档同步默认编号。MapGen 的 `run` 已改为把 `sel.fn` 写入 `args.fn` 后调用 `build_selected with storage`，修复了宏 `$(fn)` 不展开导致 `ministerstart`/正式发车未进入随机模块的问题。此前实机日志无 `[FBO MapGen]` 广播的直接原因是存档 `map fbo_cfg` 当时仍为 0（现场解析 `scoreboard.dat` 确认），并非模块建造报错。
- **2026-12-24 MapGen 复活点修复**：玩家反馈 `to_top` 掉下虚空后回到的位置不对。`mapgen/map/spawn.mcfunction` 原先的八条 `tp` 没有 `fbo_slot` 守卫，每次调用会依次执行并把玩家落在最后一个坐标；现在每条都加 `execute if score @s fbo_slot matches 1..8 run tp`，坐标与 `maps/classic49/spawn.mcfunction` 逐槽位一致。发车进入地图和 `to_top` 立即复活共用该钩子，因此同一局每次复活都会回到自己的原出生点。静态检查通过；包外 `verify_fbo_mapgen.py` 增加了槽位 1..8 守卫与坐标对照检查。
- **2026-12-24 停用 classic49，仅用 MapGen**：按“不用经典，用 mapgen 抽取”，从 `tags/function/map/{meta,build,spawn,spectate,info}.json` 删去 `fbo:maps/classic49/*`，当前只登记 `fbo:mapgen/map/*`；`maps/classic49/*` 文件保留为参考，不再执行。`config/defaults` 把 `map` 限制为 `1..999`，旧 `0` 或越界值加载时统一改回 `1`；`map/resolve` 的无效/未注册回退也改为 `1=mapgen`。`map/list`、`help`、`FBO_使用说明.md`、`FBO_地图接口.md`、`FBO_mapgen.md` 已同步；`check_pack.py` 与 `verify_fbo_mapgen.py` 通过。旧存档更新后先 `/reload`，空闲时运行 `status` 确认为地图 1；进入正式局应按日志 `[FBO MapGen]` 广播抽查三种随机整图、8 个出生点与 `to_top` 复活，再验证清理。此项尚未实机验证。
- **2026-12-24 to_top 随机复活**：反馈“没有随机复活”。`mode/fall_top` 现先暂存 `@s fbo_slot`，用 `execute store result score @s fbo_slot run random value 1..8` 选本次复活槽位，调用 `#fbo:map/spawn` 后恢复原 `fbo_slot`。每次掉台独立随机到八个出生点之一；本局固定槽位与击落归因不变；发车初始槽位分配不变。可能连续抽到同一点。更新后 `/reload` 用 `to_top` 连续掉台验证。
- **2026-12-24 开局饱和、缓慢 IV/失明与末影螨清理（尚未实机验证，静态与专项检查通过）**：按“饱和开始就要，开始再添加 2s 缓慢 4 和失明，末影珍珠不要生成末影螨”调整。`player/equip` 新增 `effect give @s minecraft:saturation infinite 0 true`，从开局整局保留并在每次 to_top 复活发装时补回；`mode/fall_top` 原 1 秒高等级饱和仍负责复活瞬间回饱食度，随后由 `equip` 的持续饱和接续。`game/start` 在发装之后对 `fbo_alive` 各执行一次 `effect give @s minecraft:slowness 2 3 true` 与 `effect give @s minecraft:blindness 2 0 true`，只影响开局 2 秒，复位不重施。`game/tick_in_arena` 在 state=1 守卫之后每 tick 清 `fbo:arena` 内末影螨，`arena/clear_drops` 也清末影螨实体；不修改原版 5% 生成概率，只保证生成后立即清除、不残留不攻击。`help` 同步更新；静态检查通过，包外专项测试核对上述函数位置/顺序与范围。实机请 `/reload` 后观察开局饱和、2 秒缓慢/失明，再用末影珍珠落地及终局检查无末影螨。

**2026-12-25 同步最新 `dac6339`（尚未实机验证）**：FBO 的开场完全由最新 `rims:plan` 驱动（`req_game=5`）；`admit_signup`/`admit_minister`、`countdown_start`/`countdown_tick`、`hold`、`enter_signup`/`enter_minister`、`abort` 见 `data/fbo/function/plan/`。`fbo:plan/build` 启动分 tick 清场并在完成时调 `rims:plan/ready`；`game/start` 要求 `#build_ok=1`，失败会 `abort_start`；`fbo:on_reload` 和侧栏所有权服务一并合入。此前本地工作区的审查修复（`rims:plan/open` 先互斥再写槽、`fbo:stop` 不误停其他玩法音乐、`probe:anomaly` 的 FBO 检查等）保留。离线检查当前为 1936 个函数、6936 条引用、500 条 macro、1215 条 JSON 命令行；合并后的 60 秒报名、清场回调、人数不足释放、管理员直开与异常恢复仍需在 Minecraft 26.3 实机验证。
