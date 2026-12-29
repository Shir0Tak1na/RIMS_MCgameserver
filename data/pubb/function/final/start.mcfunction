# 终局空投：标记在 final_center；实际投放由 final/target 在全地图随机选格，首发 8 秒后开始，180 秒内线性加速到 1 秒一发
# 权重：TNT / 蓝凋零头 / 龙息各 20%，其余五种各 8%
function pubb:final/center
function pubb:final/air_start
title @a actionbar {"text":"终局空投：全地图随机落点开始持续落下威胁","color":"red"}
function pubb:final/marker with storage pubb:final
scoreboard players set #final_interval safe_zone 160
scoreboard players set #final_elapsed safe_zone 0
scoreboard players set #final_160 safe_zone 160
scoreboard players set #final_140 safe_zone 140
scoreboard players set #final_3600 safe_zone 3600
schedule clear pubb:final/tick
schedule function pubb:final/tick 1t
execute store result storage pubb:final t int 1 run scoreboard players get #final_interval safe_zone
function pubb:final/schedule with storage pubb:final
