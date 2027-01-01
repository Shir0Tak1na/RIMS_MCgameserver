# 5×5 DM 地板掏空：从 y=65 开始，每2秒（40 tick）把一层替换为空气；范围=final_center ±2
execute store result score #fx2 safe_zone run data get storage pubb:zone/area final_center.x 1
execute store result score #fz2 safe_zone run data get storage pubb:zone/area final_center.z 1
scoreboard players operation #lx1 safe_zone = #fx2 safe_zone
scoreboard players remove #lx1 safe_zone 2
scoreboard players operation #lx2 safe_zone = #fx2 safe_zone
scoreboard players add #lx2 safe_zone 2
scoreboard players operation #lz1 safe_zone = #fz2 safe_zone
scoreboard players remove #lz1 safe_zone 2
scoreboard players operation #lz2 safe_zone = #fz2 safe_zone
scoreboard players add #lz2 safe_zone 2
execute store result storage pubb:final lx1 int 1 run scoreboard players get #lx1 safe_zone
execute store result storage pubb:final lx2 int 1 run scoreboard players get #lx2 safe_zone
execute store result storage pubb:final lz1 int 1 run scoreboard players get #lz1 safe_zone
execute store result storage pubb:final lz2 int 1 run scoreboard players get #lz2 safe_zone
scoreboard players set #air_y safe_zone 65
execute store result storage pubb:final y int 1 run scoreboard players get #air_y safe_zone
function pubb:final/air_fill with storage pubb:final
scoreboard players add #air_y safe_zone 1
schedule clear pubb:final/air_step
schedule function pubb:final/air_step 40t
