# 用 size_x / size_z 重设世界中心。圈心取「方块中心」= 整数坐标 + 0.5
# 配合奇数直径（479/239/149/99/39/5），半宽为 .5，边界才会落在整数方块边界上，而不是把方块切成两半
# 做法：(2x + 1) * 0.5 = x + 0.5，用 store 的 scale 参数完成
scoreboard players operation #cx safe_zone = size_x safe_zone
scoreboard players operation #cx safe_zone *= #two safe_zone
scoreboard players add #cx safe_zone 1
scoreboard players operation #cz safe_zone = size_z safe_zone
scoreboard players operation #cz safe_zone *= #two safe_zone
scoreboard players add #cz safe_zone 1
execute store result storage pubb:zone/args x double 0.5 run scoreboard players get #cx safe_zone
execute store result storage pubb:zone/args z double 0.5 run scoreboard players get #cz safe_zone
function pubb:zone/set_border with storage pubb:zone/args
execute in pubb:arena run execute as @e[type=armor_stand,tag=zonez_centre,limit=1,sort=nearest] run function pubb:zone/move_centre with storage pubb:zone/args
