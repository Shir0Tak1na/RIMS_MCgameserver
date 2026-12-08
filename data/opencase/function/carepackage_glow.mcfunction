# 落地后的红色发光标记：隐形盔甲架，挂在 cp_red 队伍上
# 位置与箱子完全一致：整数方块坐标 bx/by/bz，居中偏移交给宏里的 .5（不能再用 store scale 0.5——那是"乘 0.5"，会把光框放到坐标的一半处）
execute store result storage opencase:glow x int 1 run scoreboard players get bx drop_info
execute store result storage opencase:glow y int 1 run scoreboard players get by drop_info
execute store result storage opencase:glow z int 1 run scoreboard players get bz drop_info
function opencase:glow_summon with storage opencase:glow
team join cp_red @e[type=armor_stand,tag=cp_glow]
execute as @e[type=armor_stand,tag=cp_glow] at @s run particle minecraft:glow ~ ~0.5 ~ 0.4 0.6 0.4 0.01 20 normal
