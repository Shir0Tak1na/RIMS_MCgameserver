# 地面点位的垂直复核：按 cfg_roof 的比例决定哪些点下沉找「有顶空腔」（屋顶/树叶下），其余留在地表
scoreboard objectives add loot_scan dummy "Loot Scan"
scoreboard players operation #max loot_scan = cfg_roof_d rims_cfg
scoreboard players set #lscan_ok rims_game 0
scoreboard players set #loot_indoor_n rims_game 0
execute in pubb:arena run execute as @e[type=armor_stand,tag=loot_indoor] run scoreboard players add #loot_indoor_n rims_game 1
# 掷骰：1~cfg_roof 的点下沉，其余留在地表（地表点会直接放箱）
execute in pubb:arena run execute as @e[type=armor_stand,tag=loot_point,tag=!loot_indoor] store result score @s loot_scan run random value 1..100
execute in pubb:arena run execute as @e[type=armor_stand,tag=loot_point,tag=!loot_indoor] if score @s loot_scan <= cfg_roof rims_cfg run tag @s add lscan
execute in pubb:arena run execute as @e[type=armor_stand,tag=loot_point,tag=!loot_indoor] run scoreboard players set @s loot_scan 0
execute in pubb:arena run execute if entity @e[type=armor_stand,tag=lscan] run schedule function pubb:loot/scan_tick 1t
execute in pubb:arena run execute unless entity @e[type=armor_stand,tag=lscan] run function pubb:loot/place_all
