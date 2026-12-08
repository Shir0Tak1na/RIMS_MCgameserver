# 异色amethyst_shard：每层 +0.2666（minecraft:max_absorption），最多 30 层
execute if score #c rims_game matches 31.. run scoreboard players set #c rims_game 30
data modify storage rims:tint args set value {attr:"minecraft:max_absorption", id:"rims:tint_amethyst"}
execute store result storage rims:tint args.value double 0.2666 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function rims:tint/apply with storage rims:tint args
