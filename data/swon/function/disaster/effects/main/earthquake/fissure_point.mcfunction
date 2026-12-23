# 裂谷需要中心四周各留 8 格；边界不足 17 格时由调用方改用普通投放坐标。
function swon:disaster/bounds
scoreboard players add #hazard_min swon_tmp 8
scoreboard players remove #hazard_max swon_tmp 8
execute store result storage swon:runtime current.min int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime current.max int 1 run scoreboard players get #hazard_max swon_tmp
function swon:disaster/random_point/roll with storage swon:runtime current
