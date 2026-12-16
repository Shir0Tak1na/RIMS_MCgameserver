# 战桥 / 色盲派对 使用说明

两个独立命名空间：`bridge:` 与 `colorparty:`。不依赖 `pubb:`；初始化由 `minecraft:tags/function/load.json` 里的 `bridge:load` / `colorparty:load` 完成，每 tick 由 `rims:tick` 分发到各自维度（`execute in bridge:arena run function bridge:tick`，色盲派对同理），公共环境（如 `max_block_modifications`）由框架层 `rims:load` 负责。

## 伤害追溯

战桥接的是通用层 `trace:`（和大逃杀同一套），所以对局中每次掉血都会给出双方构成：

- 每击 actionbar：打的人看 `命中 <对方> 4.0 ╱攻 7.0 基1.0 剑5.0 锭0.0 燧0.0 力0.0 余1.0`，挨打的人看 `受到 4.0 近战 ╱敌攻 7.0 甲8.5 抗I 吸0.0 预计5.1`
- 面板：`/trigger trace_panel set 1`（自己的攻/防加成 + 本局输出/承伤/命中 + 交锋）、`set 2`（最近一次伤害的完整追溯）
- 自检：`/function trace:probe`

战桥的装备是**木剑（击退 II）+ 冲击 I 弓**，没有锭剑 / 异色燧石，所以面板里那两行恒为 0，钱都在「基 / 剑 / 余」上。
全程 **抗性提升 I** 会让受击侧的「抗 I −20%」一直挂着，推演里也扣掉这 20%。

已知边界：

- **箭矢命中不归因**（原版 `player_hurt_entity` 只在近战触发），所以远程那一下显示 `受到 X 箭矢（环境）`，数值对、但拿不到对方的加成
- **没有飘字**：飘字那套 text_display 绑在 `pubb:arena` 里，战桥不共用（通用层不提供飘字）
- **没有淘汰公示**：战桥死了 3 秒复活，不做淘汰播报
- 「本局」在**一局**内累计，进球复位不清零

## 启动

先 `/reload`（新增了 load/tick 注册和函数）。

### 战桥
- `/function bridge:start`：把主世界「生存 / 冒险」玩家分成红/蓝两队并开始。
- `/function bridge:start/test`：单人测试（1 人也能进球，无视人数门槛）。
- `/function bridge:join/red`、`bridge:join/blue`、`bridge:join/leave`：开局前手动选队（**对局中会被拒绝**）。
- `/function bridge:join/auto`：不想选边就用它，自动补进**人少的那队**。
- 分队规则（2026-12-13 重写）：
  1. **已经带队标的人保留原队**（手动 `join/red|blue`、上一局残留），不会被重新随机；
  2. 没队标的人**随机**补进人少的那队（`sort=random` 一个个挑）—— 谁去哪队是随机的，人数又不会出现「一边 0 人」：2 人随机 1v1、3 人 2v1、5 人 3v2、7 人 4v3；
  3. 默认再拉平到两队差 ≤ 1（`auto_balance 1`）；把 `auto_balance` 调成 `0` 就**允许两队人数不等**（手动的 3v2 原样保留），但仍然保证两边都有人；
  4. 结果与实体遍历顺序无关：先把所有人已有的队标数完，再用 `sort=random` 随机挑人分配（旧版边数边分 + 固定顺序，会变成「第一个进服的人永远红队」）；
  5. 创造模式 / 旁观算观众：清掉陈旧队标、不计人数、不自动分队，也不会被拉进赛场。
- 人数门槛 `min_players`（默认 2）：调成 `1` 就能单人直接 `bridge:start` 开局。
- 中途加入：默认进观战（切旁观并送到 `bridge:arena` 中央上空 `0.5 140 0.5` 的观战点）、下一局参赛；`late_join 1` 时改为**自动补进人少的那队**（对局中会立刻送到己方出生点并发 kit）。
- 裁决用的两个旗子（`#test` / `#n`）在 `/reload` 与 `bridge:stop` 时都会压回初值 —— 旧版 `#test` 一旦卡在 1，「至少 2 人」守卫、分队拉平、判负三件事会一起静默失效（两人开局全进同一队也不判负）。
- `/function bridge:stop`：中止并回到准备区。
- `/function bridge:status`、`/function bridge:help`。

默认：先到 5 分；10 分钟上限；平分加时（先得分者胜）；进球后还原场地并补满物品；死亡 3 秒复活；**全程抗性提升 I**（Resistance I，20% 减伤，不给额外出生保护）；复活另有 3 秒抗火。
Kit：64 队伍色羊毛、击退 II 木剑、**冲击 I 弓** + 3 箭（补箭阶梯：离目标 3 支每差 1 支快 2 秒 —— **3 支 15 秒 / 2 支 13 秒 / 1 支 11 秒 / 0 支 9 秒**；背包上限 3 支）、剪刀、**4 面包**、**1 金苹果**、**队伍色皮革甲**（红 `#FF2D00` / 蓝 `#00E5FF`，头胸腿脚整套染色）。
状态：每次**进球复位**、**开局出生**、**复活**都会清空药水效果并补满血量与饱食度（`bridge:player/refresh`）。

### 色盲派对
- `/function colorparty:start`：所有主世界非旁观玩家参加。
- `/function colorparty:start/test`：单人测试。
- `/function colorparty:stop`、`/function colorparty:status`、`/function colorparty:help`。

默认：60x60 场地、3x3 方格、16 色混凝土/陶瓦随机；第 1 回合 10 秒，每回合 -1 秒，最低 3 秒；塌陷后 2 秒结算；最后 1 人获胜；PvP 关闭。

## 调试

- `/function bridge:debug/build`：按 5 段模板重建 `bridge:arena` 战场并建立备份快照（会先等 1 tick 加载区块）。改过结构模板或落点后跑一次。
- `/function bridge:debug/restore`：手动还原场地（会先自动加载战场与备份区区块，1 tick 后执行；对局中拒绝执行）。
- `/function bridge:debug/target1`：目标分改为 1，快速验证胜负。
- `/function bridge:debug/score_red` / `score_blue`：模拟进球。
- `/function bridge:debug/kit`：给自己发 kit。
- `/function bridge:debug/where`：站在洞口里执行，自检队伍标签与「这个盒子会给哪一队加分」。
- `/function colorparty:debug/build`：立即重铺一次棋盘（会先等 1 tick；不再拍快照，每回合本来就会重铺）。
- `/function colorparty:debug/skip`：跳过当前回合等待。
- `/function colorparty:debug/collapse`：强制塌陷。
- `/function colorparty:debug/next`：跳过回合间隔。

## 配置

用 `/scoreboard players set <项> <板> <值>`：

战桥 `br_cfg`：
- `target_goals` 默认 5（0 = 不限目标分）
- `time_limit` 默认 600 秒（0 = 不限时；与 target 同时为 0 会强制回到 5 分）
- `respawn_delay` 默认 60 tick
- `restore_goal` 默认 1（1 = 每次进球还原场地）
- `arrow_max` 默认 3（补箭目标 = 背包上限；超过就每 tick 收走 1 支）
- `arrow_base` 默认 300 tick（**满额时**的补箭间隔 = 15 秒）
- `arrow_step` 默认 40 tick（**每离目标差 1 支**，间隔减 2 秒）
- `arrow_min` 默认 20 tick（间隔下限 1 秒）
  - 换算（目标 3 支）：3 支 15 秒、2 支 13 秒、1 支 11 秒、0 支 9 秒

  - 两支的间隔都在**数量变化的那一 tick 重算**：射空后立刻按「差 3 支 = 9 秒」倒数，不用等满那个 15 秒
- `dc_grace` 默认 200 tick（10 秒断线宽限：一队在线人数归零后先等这么久，期间有人回来就取消判负）
- `min_players` 默认 2（开局人数门槛；1 = 允许单人开局，`bridge:start/test` 不看这一项）
- `auto_balance` 默认 1（1 = 分队后拉平到两队差 ≤ 1；0 = 允许两队人数不等，只保证两边都有人）
- `late_join` 默认 0（0 = 中途加入进观战；1 = 中途加入自动补进人少的那队）

色盲派对 `cp_cfg`：
- `wait_start` 默认 200 tick
- `wait_step` 默认 20 tick（每回合减少）
- `wait_min` 默认 60 tick
- `min_tiles` 默认 8（目标色至少保留的格子数）
- `fall_delay` 默认 40 tick
- `round_gap` 默认 20 tick
- `pvp` 默认 0
- `regen_floor` 默认 1（每局重新随机；0 = 复用上一局地板）

## 场地坐标

两个玩法各自在独立维度里（`bridge:arena` / `colorparty:arena`），与主世界等待区（`-361 92 -307`）分开；下面是维度内坐标。

- 战桥：`x -18..18`，`z -56..56`，`y 64..111`；备份区 `x -18..18`，`y 64..98`，`z 200..312`（与战场同尺寸，由 `arena/forceload_on` 加载）。
  - **还原范围**：备份只盖 `y 64..98`，所以 `arena/restore` 在 `clone` 之后还会把 `y 99..119` 用 `fill … air` 清空（3 条，每条 7 层；`fill` 单条上限 32768 格，每层 37×113 = 4181 格）——玩家在顶上堆的方块不会留到下一回合。想清更高就照注释每 7 层加一条。
  - 清理盒（`kill @e[type=!player]`）同步覆盖 `y 63..119`，站在塔顶的人、射上去的箭和掉落物都被一起清掉。
  - 红队出生 `0.5 86 -27.5`（朝 +z，yaw 0），蓝队出生 `0.5 86 28.5`（朝 -z，yaw 180）
  - 蓝队进攻目标（红方洞）`x -1..1 / y 81..84 / z -40..-38`；红队进攻目标（蓝方洞）`x -1..1 / y 81..84 / z 38..40`（判定盒统一 4 格高：`y81..84`）
- 掉出判定：`Pos[1] <= 63`（水面占 y=64 这一层，脚部计分到 63 即判落水出局）
- 色盲派对：`colorparty:arena`，`x -30..29`，`z -30..29`（60×60），地板 `y=200`，站立层 `y=201`；每回合原地重铺（**不先清空整层**：新棋盘逐块 `fill replace` 覆盖旧块，玩家脚下的旧目标色块会一直垫到被新块替换，避免重铺 3~40 tick 的间隙里全员坠落）。v0.7.9 起不再有 y=300 的备份/快照层。

## 退出点

目前写死在：
- `bridge/player/to_lobby.mcfunction`
- `colorparty/player/to_lobby.mcfunction`

坐标 `-361 92 -307`。建好新等待点后改这两个文件里的 `tp` 与 `spawnpoint` 即可。

## gamerule 约定

战桥按「全服小游戏」处理：`keep_inventory` / `pvp` / `immediate_respawn` 不做保存/恢复，
开始设 `true / true / true`，停止恢复 `false / true / true`。
如果这台服务器还要跑原版生存，请自行改 `data/bridge/function/game/start_build.mcfunction` 与
`data/bridge/function/stop_impl.mcfunction` 里的这三条（或改造成进入时保存原值）。

## 与 RIMS 的互斥

- 小游戏启动前检查 `rims_game state` 必须为 0。
- `pubb:game/run`、`pubb:game/lobby`、`pubb:game/stop` 顶部加了反向守卫：`br_state`/`cp_state` 非 0 时拒绝执行。
- 小游戏之间也互斥。
- `/reload` 后，`keep_inventory` 与 bossbar 会在 10 tick 内自愈；侧边栏也不会被顶掉 —— `pubb:hud/setup` 顶部有守卫，小游戏进行中不会把 `rims_hud` 切回来。

## 建议的首次验证

1. `/reload`，看聊天栏是否有加载报错。
2. `/function bridge:debug/build`，等 1 tick，确认聊天栏提示「场地已重建并快照」。
3. `/function bridge:start/test`，`/function bridge:debug/target1`，走到蓝队洞口验证得分/还原/胜负。
4. 分队自检：两人（都生存模式）`/function bridge:start` → 聊天栏应播报「分队完成：红 1 人 / 蓝 1 人」，两人各收到「你在红队 / 你在蓝队」；`/function bridge:status` 的「红队在线 / 蓝队在线」应为 1 / 1。
5. 单人 `/function bridge:start` → 应提示「至少需要 2 名玩家」（`min_players` 默认 2）。
6. `/function bridge:stop` → 再 `/function bridge:status`，比分与队标应清零。
7. `/function colorparty:debug/build`，等生成完成，检查 400 格地板。
8. `/function colorparty:start/test`，`/function colorparty:debug/skip` 验证塌陷；站错颜色验证淘汰；正确颜色验证胜利。
9. `/function colorparty:stop`。
