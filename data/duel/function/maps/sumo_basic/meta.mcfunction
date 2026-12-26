# Map 2：sumo_basic（11×11 悬浮八角虚空平台，适配 Sumo）
execute unless score #map duel_tmp matches 2 run return 0
scoreboard players set #map_ok duel_tmp 1
scoreboard players set #fall_y duel_tmp 58
data modify storage duel:data map_name set value "八角悬浮台"
