execute unless score state cp_state matches 3 run return 0
scoreboard players set state cp_state 4
scoreboard players operation #fall cp_tmp = fall_delay cp_cfg
execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:air
title @a subtitle {"text":"没有站在目标颜色上","color":"gray"}
title @a title {"text":"掉落！","color":"red","bold":true}
execute in colorparty:arena run playsound minecraft:entity.generic.explode master @a[distance=0..] 0 201 0 0.7 1
execute in colorparty:arena run particle minecraft:explosion 0 201 0 0 0 0 0 1
# 只保留目标那一类方块，其余 31 类全部清掉
execute in colorparty:arena run execute unless score #target cp_tmp matches 1 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:white_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 2 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:light_gray_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 3 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:gray_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 4 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:black_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 5 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:brown_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 6 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:red_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 7 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:orange_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 8 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:yellow_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 9 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:lime_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 10 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:green_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 11 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:cyan_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 12 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:light_blue_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 13 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:blue_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 14 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:purple_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 15 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:magenta_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 16 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:pink_concrete
execute in colorparty:arena run execute unless score #target cp_tmp matches 17 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:white_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 18 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:light_gray_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 19 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:gray_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 20 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:black_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 21 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:brown_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 22 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:red_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 23 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:orange_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 24 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:yellow_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 25 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:lime_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 26 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:green_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 27 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:cyan_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 28 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:light_blue_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 29 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:blue_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 30 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:purple_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 31 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:magenta_terracotta
execute in colorparty:arena run execute unless score #target cp_tmp matches 32 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:pink_terracotta
