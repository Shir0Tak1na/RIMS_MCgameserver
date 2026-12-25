function bridge:join/check_select
execute unless score #pick_ok br_tmp matches 1 run return 0
tag @s remove br_blue
tag @s add br_red
tellraw @s {"text":"[战桥] 已加入红队。","color":"red"}
