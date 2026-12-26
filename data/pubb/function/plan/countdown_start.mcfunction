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
# 报名开始：通用候场/报名模块负责播报、按钮与人数，PUBB 只负责进度条和音乐
function pubb:signup/limits
function rims:signup/announce
# cue 0：大厅等待随机曲
function rims:music/lobby
