execute if score #loot_i swon_map >= #loot_n swon_map run return 0
execute store result storage swon:arena loot.x int 1 run random value 8..231
execute store result storage swon:arena loot.z int 1 run random value 8..231
# 品质权重 10:5:2；与 PUBB 真容器一致，使用完整根战利品表而非单个子池
execute store result score #loot_pick swon_map run random value 1..17
data modify storage swon:arena loot.tbl set value "pubb:poor"
execute if score #loot_pick swon_map matches 11..15 run data modify storage swon:arena loot.tbl set value "pubb:medium"
execute if score #loot_pick swon_map matches 16..17 run data modify storage swon:arena loot.tbl set value "pubb:rich"
function swon:arena/loot_place with storage swon:arena loot
scoreboard players add #loot_i swon_map 1
function swon:arena/loot_loop
