# 每 2 秒（40 tick）把 3x3 DM 的一层填充为空气
execute store result storage pubb:final y int 1 run scoreboard players get #air_y safe_zone
function pubb:final/air_fill with storage pubb:final
scoreboard players add #air_y safe_zone 1
execute if score #air_y safe_zone matches ..319 run schedule function pubb:final/air_step 40t
