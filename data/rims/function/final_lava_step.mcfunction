# 每 3 秒把 3x3 DM 的岩浆层抬高 1 格
execute store result storage rims:final y int 1 run scoreboard players get #lava_y safe_zone
function rims:final_lava_fill with storage rims:final
scoreboard players add #lava_y safe_zone 1
execute if score #lava_y safe_zone matches ..319 run schedule function rims:final_lava_step 60t
