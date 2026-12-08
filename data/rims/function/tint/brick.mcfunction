# 异色brick：每层 +0.25（minecraft:armor），最多 40 层
execute if score #c rims_game matches 41.. run scoreboard players set #c rims_game 40
data modify storage rims:tint args set value {attr:"minecraft:armor", id:"rims:tint_brick"}
execute store result storage rims:tint args.value double 0.25 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function rims:tint/apply with storage rims:tint args
