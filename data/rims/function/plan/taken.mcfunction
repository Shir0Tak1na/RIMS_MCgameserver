# 互斥表：七个玩法的「运行中」状态 + 自己这套是否允许强开
# 状态区间沿用各玩法自己的定义（rims_game 1..7 / br_state 1..5 / cp_state 1..6 / swon #state 1..6 / fbo #state 1..3 / pit #state 1 / duel #state 1..4）
scoreboard players set #busy rims_plan 0
scoreboard players set #busy_id rims_plan 0
# 别的玩法在跑：一律拒绝
execute unless score req_game rims_plan matches 1 if score state rims_game matches 1..7 run scoreboard players set #busy rims_plan 1
execute unless score req_game rims_plan matches 1 if score state rims_game matches 1..7 run scoreboard players set #busy_id rims_plan 1
execute unless score req_game rims_plan matches 2 if score state br_state matches 1..5 run scoreboard players set #busy rims_plan 1
execute unless score req_game rims_plan matches 2 if score state br_state matches 1..5 run scoreboard players set #busy_id rims_plan 2
execute unless score req_game rims_plan matches 3 if score state cp_state matches 1..6 run scoreboard players set #busy rims_plan 1
execute unless score req_game rims_plan matches 3 if score state cp_state matches 1..6 run scoreboard players set #busy_id rims_plan 3
execute unless score req_game rims_plan matches 4 if score #state swon_state matches 1..6 run scoreboard players set #busy rims_plan 1
execute unless score req_game rims_plan matches 4 if score #state swon_state matches 1..6 run scoreboard players set #busy_id rims_plan 4
execute unless score req_game rims_plan matches 5 if score #state fbo_state matches 1..3 run scoreboard players set #busy rims_plan 1
execute unless score req_game rims_plan matches 5 if score #state fbo_state matches 1..3 run scoreboard players set #busy_id rims_plan 5
execute unless score req_game rims_plan matches 6 if score #state pit_state matches 1 run scoreboard players set #busy rims_plan 1
execute unless score req_game rims_plan matches 6 if score #state pit_state matches 1 run scoreboard players set #busy_id rims_plan 6
execute unless score req_game rims_plan matches 7 if score #state duel_state matches 1..4 run scoreboard players set #busy rims_plan 1
execute unless score req_game rims_plan matches 7 if score #state duel_state matches 1..4 run scoreboard players set #busy_id rims_plan 7
# 自己这个玩法：只有 req_force=1（强制重开 / 从报名大厅立即发车）才允许
execute if score req_game rims_plan matches 1 unless score req_force rims_plan matches 1 if score state rims_game matches 1..7 run scoreboard players set #busy rims_plan 1
execute if score req_game rims_plan matches 1 unless score req_force rims_plan matches 1 if score state rims_game matches 1..7 run scoreboard players set #busy_id rims_plan 1
execute if score req_game rims_plan matches 2 unless score req_force rims_plan matches 1 if score state br_state matches 1..5 run scoreboard players set #busy rims_plan 1
execute if score req_game rims_plan matches 2 unless score req_force rims_plan matches 1 if score state br_state matches 1..5 run scoreboard players set #busy_id rims_plan 2
execute if score req_game rims_plan matches 3 unless score req_force rims_plan matches 1 if score state cp_state matches 1..6 run scoreboard players set #busy rims_plan 1
execute if score req_game rims_plan matches 3 unless score req_force rims_plan matches 1 if score state cp_state matches 1..6 run scoreboard players set #busy_id rims_plan 3
execute if score req_game rims_plan matches 4 unless score req_force rims_plan matches 1 if score #state swon_state matches 1..6 run scoreboard players set #busy rims_plan 1
execute if score req_game rims_plan matches 4 unless score req_force rims_plan matches 1 if score #state swon_state matches 1..6 run scoreboard players set #busy_id rims_plan 4
execute if score req_game rims_plan matches 5 unless score req_force rims_plan matches 1 if score #state fbo_state matches 1..3 run scoreboard players set #busy rims_plan 1
execute if score req_game rims_plan matches 5 unless score req_force rims_plan matches 1 if score #state fbo_state matches 1..3 run scoreboard players set #busy_id rims_plan 5
execute if score req_game rims_plan matches 6 unless score req_force rims_plan matches 1 if score #state pit_state matches 1 run scoreboard players set #busy rims_plan 1
execute if score req_game rims_plan matches 6 unless score req_force rims_plan matches 1 if score #state pit_state matches 1 run scoreboard players set #busy_id rims_plan 6
execute if score req_game rims_plan matches 7 unless score req_force rims_plan matches 1 if score #state duel_state matches 1..4 run scoreboard players set #busy rims_plan 1
execute if score req_game rims_plan matches 7 unless score req_force rims_plan matches 1 if score #state duel_state matches 1..4 run scoreboard players set #busy_id rims_plan 7
