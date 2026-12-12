# 3x3 DM 岩浆上涌：从 y=65 开始，每 3 秒 +1 格
scoreboard players operation #lx1 safe_zone = size_x safe_zone
scoreboard players remove #lx1 safe_zone 1
scoreboard players operation #lx2 safe_zone = size_x safe_zone
scoreboard players add #lx2 safe_zone 1
scoreboard players operation #lz1 safe_zone = size_z safe_zone
scoreboard players remove #lz1 safe_zone 1
scoreboard players operation #lz2 safe_zone = size_z safe_zone
scoreboard players add #lz2 safe_zone 1
execute store result storage rims:final lx1 int 1 run scoreboard players get #lx1 safe_zone
execute store result storage rims:final lx2 int 1 run scoreboard players get #lx2 safe_zone
execute store result storage rims:final lz1 int 1 run scoreboard players get #lz1 safe_zone
execute store result storage rims:final lz2 int 1 run scoreboard players get #lz2 safe_zone
scoreboard players set #lava_y safe_zone 65
execute store result storage rims:final y int 1 run scoreboard players get #lava_y safe_zone
function rims:final_lava_fill with storage rims:final
scoreboard players add #lava_y safe_zone 1
schedule clear rims:final_lava_step
schedule function rims:final_lava_step 60t
