# 奇食：吃完随机获得一个药水效果
advancement revoke @s only rims:food/mystic
execute store result score #r rims_game run random value 1..6
execute if score #r rims_game matches 1 run effect give @s minecraft:speed 30 0
execute if score #r rims_game matches 2 run effect give @s minecraft:regeneration 10 0
execute if score #r rims_game matches 3 run effect give @s minecraft:resistance 20 0
execute if score #r rims_game matches 4 run effect give @s minecraft:absorption 20 0
execute if score #r rims_game matches 5 run effect give @s minecraft:haste 30 0
execute if score #r rims_game matches 6 run effect give @s minecraft:jump_boost 30 0
