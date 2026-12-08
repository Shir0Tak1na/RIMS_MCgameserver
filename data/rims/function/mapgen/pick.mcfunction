# 按权重抽取一个模块：结果写 storage rims:mapgen sel，并把 tpl/y 同步到 args
# 前置：rims:mapgen/modules 已执行，#mg_total > 0
data modify storage rims:mapgen queue set from storage rims:mapgen modules
scoreboard players set #hit mapgen 0
execute store result storage rims:mapgen rng.n int 1 run scoreboard players get #mg_total mapgen
execute if score #mg_total mapgen matches 1.. run function rims:mapgen/roll with storage rims:mapgen rng
execute if score #mg_total mapgen matches 1.. run function rims:mapgen/pick_one
