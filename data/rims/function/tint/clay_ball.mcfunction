# 异色clay_ball：每层 +0.0333（minecraft:water_movement_efficiency），最多 30 层
execute if score #c rims_game matches 31.. run scoreboard players set #c rims_game 30
data modify storage rims:tint args set value {attr:"minecraft:water_movement_efficiency", id:"rims:tint_clay"}
execute store result storage rims:tint args.value double 0.0333 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function rims:tint/apply with storage rims:tint args
