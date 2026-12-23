# 3x3 DM 地板掏空：从 y=65 开始，每 2 秒（40 tick）把一层替换为空气
# 与旧岩浆上涌相同的范围和起点，只把填充物从岩浆换成空气（下面是虚空）。
scoreboard players operation #lx1 safe_zone = size_x safe_zone
scoreboard players remove #lx1 safe_zone 1
scoreboard players operation #lx2 safe_zone = size_x safe_zone
scoreboard players add #lx2 safe_zone 1
scoreboard players operation #lz1 safe_zone = size_z safe_zone
scoreboard players remove #lz1 safe_zone 1
scoreboard players operation #lz2 safe_zone = size_z safe_zone
scoreboard players add #lz2 safe_zone 1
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
