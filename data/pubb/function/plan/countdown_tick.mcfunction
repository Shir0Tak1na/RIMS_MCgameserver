# 倒计时显示钩子（PUBB）：由 rims:plan 逐 tick 调用；镜像到 lobby_time 供 status/diag 读取
function pubb:signup/limits
function rims:signup/tick
scoreboard players operation lobby_time rims_game = plan_timer rims_plan
execute if score plan_timer rims_plan matches 0.. store result bossbar phase_barwait value run scoreboard players get lobby_time rims_game
execute if score plan_timer rims_plan matches ..0 run bossbar set phase_barwait name {"text":"- Lobby - 开始","color":"red","bold":true}
