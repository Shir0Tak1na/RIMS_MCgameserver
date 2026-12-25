# Kit 2：Sumo（悬浮小台空手互推，击落虚空判胜）
execute unless score #kit duel_tmp matches 2 run return 0
scoreboard players set #kit_ok duel_tmp 1
scoreboard players set #map_pool duel_tmp 2
data modify storage duel:data kit_name set value "Sumo"
