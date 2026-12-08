# 异色feather：每层 +0.0027（minecraft:movement_speed），最多 29 层
execute if score #c rims_game matches 30.. run scoreboard players set #c rims_game 29
data modify storage rims:tint args set value {attr:"minecraft:movement_speed", id:"rims:tint_feather"}
execute store result storage rims:tint args.value double 0.0027 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function rims:tint/apply with storage rims:tint args
