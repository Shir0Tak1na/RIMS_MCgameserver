# 异色gunpowder：每层 +0.0266（minecraft:explosion_knockback_resistance），最多 30 层
execute if score #c rims_game matches 31.. run scoreboard players set #c rims_game 30
data modify storage rims:tint args set value {attr:"minecraft:explosion_knockback_resistance", id:"rims:tint_gunpowder"}
execute store result storage rims:tint args.value double 0.0266 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function rims:tint/apply with storage rims:tint args
