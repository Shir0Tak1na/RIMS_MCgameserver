# Map 1：arena_basic（33×33 封闭单挑竞技场，适配 Classic / BuildUHC / Archer）
execute unless score #map duel_tmp matches 1 run return 0
scoreboard players set #map_ok duel_tmp 1
scoreboard players set #fall_y duel_tmp 55
data modify storage duel:data map_name set value "基础竞技场"
