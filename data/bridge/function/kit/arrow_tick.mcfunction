execute store result score @s br_arrows run clear @s minecraft:arrow 0
execute if score @s br_arrows matches 4.. run function bridge:kit/cap_arrows
scoreboard players remove @s br_arrow 1
execute if score @s br_arrow matches 1.. run return 0
scoreboard players operation @s br_arrow = arrow_regen br_cfg
execute if score @s br_arrows matches ..2 run give @s minecraft:arrow 1
