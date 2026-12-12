# 战桥 / 色盲派对 使用说明

两个独立命名空间：`bridge:` 与 `colorparty:`。不依赖 `pubb:`，只共用 RIMS 的 load/tick 注册。

## 启动

先 `/reload`（新增了 load/tick 注册和函数）。

### 战桥
- `/function bridge:start`：自动把主世界非旁观玩家分成红/蓝两队并开始。
- `/function bridge:start/test`：单人测试（1 人也能进球）。
- `/function bridge:join/red`、`bridge:join/blue`、`bridge:join/leave`：开局前手动选队（**对局中会被拒绝**）。
- 分队规则：`bridge:start` 对每个非旁观玩家 **随机**分边，随后自动拉平人数（两队差 ≤ 1）；对局中途加入的玩家自动进观战，下一局才可参赛。
- `/function bridge:stop`：中止并回到准备区。
- `/function bridge:status`、`/function bridge:help`。

默认：先到 5 分；10 分钟上限；平分加时（先得分者胜）；进球后还原场地并补满物品；死亡 3 秒复活 + 3 秒出生保护（Resistance II，40% 减伤，期间仍可交战）。
Kit：64 队伍色羊毛、击退 I 木剑、弓 + 3 箭（每 3.5 秒自动补 1 支，背包最多 3 支）、剪刀、16 雪球、8 金苹果、皮革护甲。

### 色盲派对
- `/function colorparty:start`：所有主世界非旁观玩家参加。
- `/function colorparty:start/test`：单人测试。
- `/function colorparty:stop`、`/function colorparty:status`、`/function colorparty:help`。

默认：60x60 场地、3x3 方格、16 色混凝土/陶瓦随机；第 1 回合 10 秒，每回合 -1 秒，最低 3 秒；塌陷后 2 秒结算；最后 1 人获胜；PvP 关闭。

## 调试

- `/function bridge:debug/build`：把**当前现场**建立为备份并快照（不再生成方块，会先等 1 tick 加载区块）。改过场地后必须跑一次。
- `/function bridge:debug/restore`：手动还原场地（会先自动加载战场与备份区区块，1 tick 后执行；对局中拒绝执行）。
- `/function bridge:debug/target1`：目标分改为 1，快速验证胜负。
- `/function bridge:debug/score_red` / `score_blue`：模拟进球。
- `/function bridge:debug/kit`：给自己发 kit。
- `/function colorparty:debug/build`：立即生成一次地板并快照（会先等 1 tick）。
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
- `arrow_regen` 默认 70 tick（每 3.5 秒检查一次补箭）
- `dc_grace` 默认 200 tick（10 秒断线宽限：一队在线人数归零后先等这么久，期间有人回来就取消判负）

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

- 战桥：`x -870..-834`，`z -311..-199`，`y 64..98`（水面 64，最高方块 98）；备份在独立区域 `x -617..-581`，`z -262..-150`，`y 64..98`（与战场同尺寸，需常驻 forceload）。
  - 红队出生 `-852 85 -291`（朝 +z，yaw 0），蓝队出生 `-852 85 -219`（朝 -z，yaw 180）
  - 蓝队进攻目标（红方洞）`-853 81 -295 ~ -851 84 -293`；红队进攻目标（蓝方洞）`-853 81 -217 ~ -851 84 -215`（判定盒统一 4 格高：`y81..84`）
  - 掉出判定：`Pos[1] <= 63`（y=63 是水面，落水即出局）
- 色盲派对：x 2309..2370，y=200，z -31..30；备份在正上方 y=300。
- 战桥已搬到主地图西南侧，与 RIMS 主地图（x -239..0，z -239..0）不重叠；色盲派对仍在高空。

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
- `rims:game/run`、`rims:game/lobby`、`rims:game/stop` 顶部加了反向守卫：`br_state`/`cp_state` 非 0 时拒绝执行。
- 小游戏之间也互斥。
- `/reload` 后，UI 与 `keep_inventory` 会在 10 tick 内自愈；如果侧边栏被 RIMS 抢回，等下一次 UI 刷新即可。

## 建议的首次验证

1. `/reload`，看聊天栏是否有加载报错。
2. `/function bridge:debug/build`，等 1 tick，确认聊天栏提示「已按当前现场建立备份」。
3. `/function bridge:start/test`，`/function bridge:debug/target1`，走到蓝队洞口验证得分/还原/胜负。
4. `/function bridge:stop`。
5. `/function colorparty:debug/build`，等生成完成，检查 400 格地板。
6. `/function colorparty:start/test`，`/function colorparty:debug/skip` 验证塌陷；站错颜色验证淘汰；正确颜色验证胜利。
7. `/function colorparty:stop`。
