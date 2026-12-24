# ISSUE-002：对局结束把 gamerule 写成固定值，而不是恢复服主原设置

**优先级：P2 / 类型：兼容性**
**状态：待办。**

## 现象

多个玩法修改全服共享 gamerule，结束时写死默认值：

- PUBB：`zone/start/begin.mcfunction:6`、`load.mcfunction:25-26` 改 `keep_inventory`；`game/stop.mcfunction:86` 与 `game/settle.mcfunction:26` 写 `keep_inventory false`。`load.mcfunction:28` 写 `immediate_respawn true`。
- 战桥：`game/start_build.mcfunction:39-41` 等写 `keep_inventory true`、`pvp true`、`immediate_respawn true`；`stop_impl.mcfunction:28-30` 固定写 `keep_inventory false`、`pvp true`、`immediate_respawn true`。
- 色盲派对：`game/prepare.mcfunction:15-16` 按配置改 `pvp`；`stop_impl.mcfunction:14` 写死 `pvp true`。
- 天弃之子：`game/start.mcfunction:58` 写 `keep_inventory true`，`game/finish.mcfunction:7` 写 false；`swon:load.mcfunction:3` 写 `immediate_respawn true`；灾害 necro_contract 已自行快照恢复 immediate_respawn，说明该模式可行。

如果服主原本开了 `keep_inventory true`、`pvp false`、`immediate_respawn false` 等，玩完一局会被改回包默认值；`/reload` 的 PUBB load 还会按内部 state 再写一次。

## 建议修复

开局第一次改写前用 `execute store result score #old_* … run gamerule <rule>` 快照到持久存储/计分板，结束和 `/reload` 仅当本包确实改过时恢复快照并清标记；不要每个玩法各自想当然恢复默认值。要覆盖异常取消、强制重开、其他玩法互斥，避免把另一局正在用的值还原。可复用 SWON `reset_world` 已保存的天气/难度/自然恢复思路。
