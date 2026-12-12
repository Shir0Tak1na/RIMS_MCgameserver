# 变更记录

## 0.6.1 — 2026-12-12 · 游戏总流程修复

合并「第二轮流程审查报告」与会话内实机日志审计的结论。日志证据：2026-12-12 19:28:40 的 `/reload` 有 5 个函数加载失败，随后 19:31 那局退化（无 zsetup / 无物资 / 靠兜底空投起身 / 结算后又被空投拉回 state 4）。

### 严重

- **结算不再让空投复活状态机**：`game/settle`、`win`、`draw` 会先 `rims:drop/stop` 并清掉 `skydiving` / 鞘翅 / 烟花 / 缓降 / 饱和；`drop/end` 增加「只认 state 3」守卫，杜绝结算后 `state = 4` 的幽灵局。
- **建图必须通过验收才算就绪**：`mapgen/finish` 硬校验「首次成功 + 重试成功 = 25 且失败 = 0」，否则走新增的 `mapgen/fail`：不挖地下、不标 `#map_ready`、不自动开局，并播报失败统计。
- **建图失败时大厅不再强推入场**：`lobby_launch` 的「超时 20 秒强制入场」在 `#map_failed = 1` 时失效。

### 流程时序

- **首次缩圈改为串行**：准备结束 → `shrink0`(479→239) → `zphase0` 显示进度条并等它跑完 → 才进阶段1。原来是与阶段1倒计时并行，`zphase0` 的接力分支也补了「第 0 段」的判断。
- 因此每局总时长增加 `cfg_s0`（默认 45 秒）；想保持原节奏请把 `cfg_s0` 调小（见 `docs/游戏流程与状态机.md`）。

### 建图健壮性

- `mapgen/all` 变为安全入口：开新局先清整条 mapgen schedule、清 `job/retry/failed`、重置计数器。
- 引入建图令牌 `mg_gen` / `mg_gen_pending`：`done` 只接受本轮回调，陈旧回调不再改状态机。
- `retry_one` 二次失败计数 `mg_failed` 并把失败的 `tpl/x/y/z` 追加到 `storage rims:mapgen failed`。
- `game/stop` 递增 `mg_gen` 作废旧轮次。

### 其它

- `flow`：重生点钉死从 state 3..7 收窄到 4..7（跳伞中摔死不再「空中原地复活→反复摔死」）。
- `flow`：对局中途加入的玩家自动补 `alive` 与 `#match_players`，不再「打不死也不计入胜负」。
- `flow`：开场保险按 `mg_autostart` 分流，/run 与 /start 两条入场链不再可能互相抢；空投保险加 `cfg_drop = 1`。
- `opencase:loot/clear` 取消还在排队的 `summon_point/scan_tick/place_all/ensure/settle`，清场后不会再往场里放箱。
- `zonez:zrestrict`：最终缩圈后 `size_r` 由 2 修正为 3（7 格边界半径 3.5）。
- `rims:diag` / `rims:game/status` 增加模块验收数、失败数、失败标记、建图令牌、最近失败模板坐标。
- `rims:load` 提前创建 `mapgen` 计分板，`flow` 首局不会再读空目标。
