# 铺路鸡蛋：每 tick 在蛋所在格铺一块砖（只替换可替换方块）
execute as @e[type=minecraft:egg,tag=rims_pave_egg] at @s run function rims:item/paving_egg/trail
