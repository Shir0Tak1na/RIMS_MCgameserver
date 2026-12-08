# 铜锭刀：每个铜锭 +0.1（用 ×10 整数算），总攻击力封顶 20
scoreboard players set #per rims_game 1
execute store result score #b10 rims_game run clear @s minecraft:copper_ingot 0
scoreboard players operation #b10 rims_game *= #per rims_game
execute store result score #cur rims_game run attribute @s minecraft:attack_damage get
scoreboard players operation #allow rims_game = #const20 rims_game
scoreboard players operation #allow rims_game -= #cur rims_game
execute if score #allow rims_game matches ..0 run scoreboard players set #allow rims_game 0
scoreboard players operation #allow rims_game *= #const10 rims_game
execute if score #b10 rims_game > #allow rims_game run scoreboard players operation #b10 rims_game = #allow rims_game
execute if score #b10 rims_game matches 1.. run execute store result storage rims:ingot_sword v double 0.1 run scoreboard players get #b10 rims_game
execute if score #b10 rims_game matches 1.. run function rims:ingot_sword/apply with storage rims:ingot_sword
