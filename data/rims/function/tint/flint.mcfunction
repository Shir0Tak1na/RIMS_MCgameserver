# 异色flint：每层 +0.027（minecraft:attack_damage），最多 29 层
execute if score #c rims_game matches 30.. run scoreboard players set #c rims_game 29
data modify storage rims:tint args set value {attr:"minecraft:attack_damage", id:"rims:tint_flint"}
execute store result storage rims:tint args.value double 0.027 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function rims:tint/apply with storage rims:tint args
