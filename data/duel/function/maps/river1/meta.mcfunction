# Map 3：river1（6×6 区块自定义竞技场，Classic / BuildUHC / Archer 共用池）
execute unless score #map duel_tmp matches 3 run return 0
scoreboard players set #map_ok duel_tmp 1
scoreboard players set #fall_y duel_tmp 55
data modify storage duel:data map_name set value "river1"
