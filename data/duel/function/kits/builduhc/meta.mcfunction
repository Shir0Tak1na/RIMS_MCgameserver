# Kit 3：BuildUHC（钻套 + 剑斧镐 + 弓箭 + 金苹果 + 方块/水岩浆）
execute unless score #kit duel_tmp matches 3 run return 0
scoreboard players set #kit_ok duel_tmp 1
scoreboard players set #map_pool duel_tmp 1
data modify storage duel:data kit_name set value "BuildUHC"
