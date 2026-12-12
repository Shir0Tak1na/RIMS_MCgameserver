# 终局空投：标记在圈心；实际投放由 final_target 在 3x3 DM 内随机选格，首发 8 秒后开始，60 秒内线性加速到 1 秒一发
# 权重：TNT / 蓝凋零头 / 龙息各 20%，其余五种各 8%
function rims:final_center
function rims:final_lava_start
title @a actionbar {"text":"终局空投：3x3 内开始持续落下威胁","color":"red"}
function rims:final_marker with storage rims:final
scoreboard players set #final_interval safe_zone 160
scoreboard players set #final_elapsed safe_zone 0
scoreboard players set #final_160 safe_zone 160
scoreboard players set #final_140 safe_zone 140
scoreboard players set #final_1200 safe_zone 1200
schedule clear rims:final_tick
schedule function rims:final_tick 1t
execute store result storage rims:final t int 1 run scoreboard players get #final_interval safe_zone
function rims:final_schedule with storage rims:final
