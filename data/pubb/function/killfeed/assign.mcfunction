scoreboard players add #pid rims_kf 1
scoreboard players operation @s rims_pid = #pid rims_kf
# 通用伤害追溯的编号（trace 用它配对，不认 pubb 自己的 rims_pid）
scoreboard players operation @s trace_id = #pid rims_kf
