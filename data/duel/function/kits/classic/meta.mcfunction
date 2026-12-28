# Kit 1：Classic（经典剑盾斧 + 牛排 + 铁套）
execute unless score #kit duel_tmp matches 1 run return 0
scoreboard players set #kit_ok duel_tmp 1
scoreboard players set #map_pool duel_tmp 1
data modify storage duel:data kit_name set value "Classic"
