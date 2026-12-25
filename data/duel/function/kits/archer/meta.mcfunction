# Kit 4：Archer（弓箭对决）
execute unless score #kit duel_tmp matches 4 run return 0
scoreboard players set #kit_ok duel_tmp 1
scoreboard players set #map_pool duel_tmp 1
data modify storage duel:data kit_name set value "Archer"
