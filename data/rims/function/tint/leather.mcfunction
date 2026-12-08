# 异色皮革：生命上限；只在层数变化时重设，避免每 tick 移除修饰器把当前血量夹到基础值
execute if score #c rims_game matches 30.. run scoreboard players set #c rims_game 29
execute if score #c rims_game = @s tint_hp run return 0
attribute @s minecraft:max_health modifier remove rims:tint_leather
scoreboard players operation @s tint_hp = #c rims_game
data modify storage rims:tint args set value {attr:"minecraft:max_health", id:"rims:tint_leather"}
execute store result storage rims:tint args.value double 0.55 run scoreboard players get #c rims_game
execute if score #c rims_game matches 1.. run function rims:tint/apply with storage rims:tint args
