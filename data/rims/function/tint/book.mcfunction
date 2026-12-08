# 异色book：每层 +0.12，方块互动距离与实体互动距离同步加成，最多 30 层
execute if score #c rims_game matches 31.. run scoreboard players set #c rims_game 30
data modify storage rims:tint args set value {attr:"minecraft:block_interaction_range", id:"rims:tint_book"}
execute store result storage rims:tint args.value double 0.12 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function rims:tint/apply with storage rims:tint args
data modify storage rims:tint args set value {attr:"minecraft:entity_interaction_range", id:"rims:tint_book_entity"}
execute store result storage rims:tint args.value double 0.12 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function rims:tint/apply with storage rims:tint args
