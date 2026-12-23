# 按权重抽一个模块，结果进 storage swon:arena sel（队列在 pick_one 里被消耗）
data modify storage swon:arena queue set from storage swon:arena modules
scoreboard players set #hit swon_map 0
execute store result storage swon:arena rng.n int 1 run scoreboard players get #mg_total swon_map
execute if score #mg_total swon_map matches 1.. run function swon:arena/roll with storage swon:arena rng
execute if score #mg_total swon_map matches 1.. run function swon:arena/pick_one
