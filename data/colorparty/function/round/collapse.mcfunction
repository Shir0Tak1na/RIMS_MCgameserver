execute unless score state cp_state matches 3 run return 0
scoreboard players set state cp_state 4
scoreboard players operation #fall cp_tmp = fall_delay cp_cfg
execute as @a[tag=cp_alive] run item replace entity @s hotbar.4 with minecraft:air
title @a subtitle {"text":"没有站在目标颜色上","color":"gray"}
title @a title {"text":"掉落！","color":"red","bold":true}
execute in colorparty:arena run playsound minecraft:entity.generic.explode master @a 0 201 0 0.7 1
execute in colorparty:arena run particle minecraft:explosion 0 201 0 0 0 0 0 1
execute in colorparty:arena run execute unless score #target cp_tmp matches 1 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:white
execute in colorparty:arena run execute unless score #target cp_tmp matches 2 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:light_gray
execute in colorparty:arena run execute unless score #target cp_tmp matches 3 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:gray
execute in colorparty:arena run execute unless score #target cp_tmp matches 4 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:black
execute in colorparty:arena run execute unless score #target cp_tmp matches 5 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:brown
execute in colorparty:arena run execute unless score #target cp_tmp matches 6 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:red
execute in colorparty:arena run execute unless score #target cp_tmp matches 7 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:orange
execute in colorparty:arena run execute unless score #target cp_tmp matches 8 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:yellow
execute in colorparty:arena run execute unless score #target cp_tmp matches 9 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:lime
execute in colorparty:arena run execute unless score #target cp_tmp matches 10 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:green
execute in colorparty:arena run execute unless score #target cp_tmp matches 11 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:cyan
execute in colorparty:arena run execute unless score #target cp_tmp matches 12 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:light_blue
execute in colorparty:arena run execute unless score #target cp_tmp matches 13 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:blue
execute in colorparty:arena run execute unless score #target cp_tmp matches 14 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:purple
execute in colorparty:arena run execute unless score #target cp_tmp matches 15 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:magenta
execute in colorparty:arena run execute unless score #target cp_tmp matches 16 run fill -30 200 -30 29 200 29 minecraft:air replace #colorparty:pink
