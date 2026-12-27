scoreboard players operation #sec cp_time = timer cp_time
scoreboard players operation #sec cp_time /= #20 cp_tmp

execute if score state cp_state matches 1 run execute store result bossbar colorparty:round max run scoreboard players get #n_chunks cp_tmp
execute if score state cp_state matches 1 run execute store result bossbar colorparty:round value run scoreboard players get #ti cp_tmp
execute if score state cp_state matches 1 run bossbar set colorparty:round name {"text":"生成场地  ","color":"aqua","extra":[{"score":{"name":"#ti","objective":"cp_tmp"}},{"text":" / 400"}]}
execute if score state cp_state matches 1 run bossbar set colorparty:round visible true

# 大厅倒计时（state2）不再管理顶部条：由 rims:lobby 独占显示剩余时间与报名人数，旧回合条保持隐藏
execute if score state cp_state matches 2 run bossbar set colorparty:round visible false

execute if score state cp_state matches 3 run execute store result bossbar colorparty:round max run scoreboard players get #max cp_tmp
execute if score state cp_state matches 3 run execute store result bossbar colorparty:round value run scoreboard players get timer cp_time
execute if score state cp_state matches 3 run bossbar set colorparty:round name {"text":"第 ","color":"aqua","extra":[{"score":{"name":"round","objective":"cp_round"}},{"text":" 回合   |   剩余 ","color":"gray"},{"score":{"name":"#sec","objective":"cp_time"}},{"text":" 秒","color":"yellow"}]}

execute if score state cp_state matches 4 run bossbar set colorparty:round name {"text":"方块消失中…","color":"red"}
execute if score state cp_state matches 5 run bossbar set colorparty:round name {"text":"回合结算…","color":"gray"}
execute if score state cp_state matches 3..5 run bossbar set colorparty:round visible true
bossbar set colorparty:round players @a
scoreboard players operation 回合 cp_hud = round cp_round
scoreboard players operation 存活 cp_hud = #alive cp_tmp
