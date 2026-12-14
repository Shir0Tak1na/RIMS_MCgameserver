# 每个 tick 把所有还在复核的点位往下挪一格；全部结束后统一点灯、放箱
execute as @e[type=armor_stand,tag=lscan] at @s run function pubb:loot/scan_step
execute as @e[type=armor_stand,tag=lscan] if score @s loot_scan >= #max loot_scan at @s run function pubb:loot/scan_fail
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=lscan] run schedule function pubb:loot/scan_tick 1t
execute in pubb:arena run execute unless entity @e[type=armor_stand,tag=lscan] run function pubb:loot/place_all
