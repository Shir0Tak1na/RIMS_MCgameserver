# 终局蓝凋零头：只在终局/死斗期间工作；命中/穿过时清掉周围 7x7x7
# 黑曜石、哭泣黑曜石、末地传送门框架、附魔台
execute in pubb:arena run execute unless score state rims_game matches 5..7 run kill @e[type=minecraft:wither_skull,tag=rims_final_skull]
execute in pubb:arena run execute unless score state rims_game matches 5..7 run kill @e[type=minecraft:wither_skull,tag=rims_final_black_skull]
execute unless score state rims_game matches 5..7 run return 0
execute in pubb:arena run execute unless entity @e[type=minecraft:wither_skull,tag=rims_final_skull,limit=1] run return 0
execute as @e[type=minecraft:wither_skull,tag=rims_final_skull] at @s run fill ~-3 ~-3 ~-3 ~3 ~3 ~3 minecraft:air replace minecraft:obsidian
execute as @e[type=minecraft:wither_skull,tag=rims_final_skull] at @s run fill ~-3 ~-3 ~-3 ~3 ~3 ~3 minecraft:air replace minecraft:crying_obsidian
execute as @e[type=minecraft:wither_skull,tag=rims_final_skull] at @s run fill ~-3 ~-3 ~-3 ~3 ~3 ~3 minecraft:air replace minecraft:end_portal_frame
execute as @e[type=minecraft:wither_skull,tag=rims_final_skull] at @s run fill ~-3 ~-3 ~-3 ~3 ~3 ~3 minecraft:air replace minecraft:enchanting_table
