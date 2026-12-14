# 宏：把刚召唤的待落位标记送到 $(x) 320 $(z)，再让它沉到自然地表
# 注意：不要用 execute positioned over <heightmap> —— 26.3 里它**不带坐标参数**，
#   只按「当前位置的 x/z」取高；再写 ~ ~ ~ 会被判语法错误，整条命令失效（上一版就是这么挂的）
$execute in pubb:arena run tp @e[type=armor_stand,tag=loot_new,limit=1,sort=nearest] $(x) 320 $(z)
execute as @e[type=armor_stand,tag=loot_new] at @s run function pubb:loot/sink

# 沉完转正：先清深度分，再打 loot_point，最后摘掉临时标签（顺序不能反）
execute in pubb:arena run execute as @e[type=armor_stand,tag=loot_new] run scoreboard players reset @s loot_scan
execute in pubb:arena run execute as @e[type=armor_stand,tag=loot_new] run tag @s add loot_point
execute in pubb:arena run execute as @e[type=armor_stand,tag=loot_new] run tag @s remove loot_new
