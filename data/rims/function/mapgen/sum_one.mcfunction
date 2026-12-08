# 递归体：取队首权重累加后弹出，队列非空则继续
execute store result score #w mapgen run data get storage rims:mapgen sumq[0].w
execute if score #w mapgen matches 1.. run scoreboard players operation #mg_total mapgen += #w mapgen
data remove storage rims:mapgen sumq[0]
execute if data storage rims:mapgen sumq[0] run function rims:mapgen/sum_one
