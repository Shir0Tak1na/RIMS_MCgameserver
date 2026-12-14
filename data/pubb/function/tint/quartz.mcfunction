# 异色quartz：每层 +0.2（minecraft:armor_toughness），最多 30 层
execute if score #c rims_game matches 31.. run scoreboard players set #c rims_game 30
data modify storage pubb:tint args set value {attr:"minecraft:armor_toughness", id:"rims:tint_quartz"}
execute store result storage pubb:tint args.value double 0.2 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function pubb:tint/apply with storage pubb:tint args
