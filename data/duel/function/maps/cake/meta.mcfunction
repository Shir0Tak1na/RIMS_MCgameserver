# Map 4：cake（Sumo 蛋糕悬浮平台，Sumo 专用池）
execute unless score #map duel_tmp matches 4 run return 0
scoreboard players set #map_ok duel_tmp 1
scoreboard players set #fall_y duel_tmp 61
data modify storage duel:data map_name set value "cake"
