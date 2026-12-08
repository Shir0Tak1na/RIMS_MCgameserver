# 大厅倒计时：每 tick 走一格
scoreboard players remove lobby_time rims_game 1
execute if score lobby_time rims_game matches 0.. store result bossbar phase_barwait value run scoreboard players get lobby_time rims_game

execute if score lobby_time rims_game matches ..0 run bossbar set phase_barwait name {"text":"- Lobby - 开始","color":"red","bold":true}
execute if score lobby_time rims_game matches ..0 run function rims:game/lobby_launch
execute if score lobby_time rims_game matches 1.. run schedule function rims:game/lobby_tick 1t
