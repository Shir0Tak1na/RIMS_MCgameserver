# 递归体：r <= 队首权重则命中，否则 r -= w 并弹出队首
execute store result score #w mapgen run data get storage rims:mapgen queue[0].w
execute if score #mg_r mapgen <= #w mapgen run function rims:mapgen/pick_hit
execute if score #hit mapgen matches 0 run scoreboard players operation #mg_r mapgen -= #w mapgen
execute if score #hit mapgen matches 0 run data remove storage rims:mapgen queue[0]
execute if score #hit mapgen matches 0 if data storage rims:mapgen queue[0] run function rims:mapgen/pick_one
