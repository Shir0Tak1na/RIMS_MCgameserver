scoreboard players operation #sec cp_time = timer cp_time
scoreboard players operation #sec cp_time /= #20 cp_tmp

execute if score state cp_state matches 1 run execute store result bossbar colorparty:round max run scoreboard players get #n_chunks cp_tmp
execute if score state cp_state matches 1 run execute store result bossbar colorparty:round value run scoreboard players get #ti cp_tmp
execute if score state cp_state matches 1 run bossbar set colorparty:round name {"text":"生成场地  ","color":"aqua","extra":[{"score":{"name":"#ti","objective":"cp_tmp"}},{"text":" / 400"}]}

execute if score state cp_state matches 2 if score plan_phase rims_plan matches 1..5 run execute store result bossbar colorparty:round max run scoreboard players get plan_ticks rims_plan
execute if score state cp_state matches 2 unless score plan_phase rims_plan matches 1..5 run bossbar set colorparty:round max 60
execute if score state cp_state matches 2 run execute store result bossbar colorparty:round value run scoreboard players get #countdown cp_tmp
execute if score state cp_state matches 2 run bossbar set colorparty:round name {"text":"大厅等待 · 准备入场","color":"aqua"}

execute if score state cp_state matches 3 run execute store result bossbar colorparty:round max run scoreboard players get #max cp_tmp
execute if score state cp_state matches 3 run execute store result bossbar colorparty:round value run scoreboard players get timer cp_time
execute if score state cp_state matches 3 run bossbar set colorparty:round name {"text":"第 ","color":"aqua","extra":[{"score":{"name":"round","objective":"cp_round"}},{"text":" 回合   |   剩余 ","color":"gray"},{"score":{"name":"#sec","objective":"cp_time"}},{"text":" 秒","color":"yellow"}]}

execute if score state cp_state matches 4 run bossbar set colorparty:round name {"text":"方块消失中…","color":"red"}
execute if score state cp_state matches 5 run bossbar set colorparty:round name {"text":"回合结算…","color":"gray"}
bossbar set colorparty:round players @a
scoreboard players operation 回合 cp_hud = round cp_round
scoreboard players operation 存活 cp_hud = #alive cp_tmp
