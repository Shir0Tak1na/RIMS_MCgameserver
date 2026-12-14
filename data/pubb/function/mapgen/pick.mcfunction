# 按权重抽取一个模块：结果写 storage pubb:mapgen sel，并把 tpl/y 同步到 args
# 前置：pubb:mapgen/modules 已执行，#mg_total > 0
data modify storage pubb:mapgen queue set from storage pubb:mapgen modules
scoreboard players set #hit mapgen 0
execute store result storage pubb:mapgen rng.n int 1 run scoreboard players get #mg_total mapgen
execute if score #mg_total mapgen matches 1.. run function pubb:mapgen/roll with storage pubb:mapgen rng
execute if score #mg_total mapgen matches 1.. run function pubb:mapgen/pick_one
