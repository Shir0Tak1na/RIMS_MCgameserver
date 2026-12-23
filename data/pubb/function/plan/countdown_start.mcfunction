# 倒计时开始钩子（PUBB）：大厅进度条 + 播报
# 旧 game/lobby 的后半段搬到这里；逐 tick 的显示在 countdown_tick
bossbar add phase_barwait {"text":"- Lobby -","color":"green","bold":true}
bossbar set phase_barwait style progress
bossbar set phase_barwait color green
bossbar set phase_barwait name {"text":"- Lobby -","color":"green","bold":true}
execute store result bossbar phase_barwait max run scoreboard players get plan_timer rims_plan
execute store result bossbar phase_barwait value run scoreboard players get plan_timer rims_plan
bossbar set phase_barwait players @a
bossbar set phase_barwait visible true
tellraw @a {"text":"[Game] 大厅等待开始，倒计时结束后入场。","color":"aqua"}
# cue 0：大厅等待随机曲
function rims:music/lobby
