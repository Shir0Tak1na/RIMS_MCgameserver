function bridge:join/check_select
execute unless score #pick_ok br_tmp matches 1 run return 0
tag @s remove br_red
tag @s add br_blue
tellraw @s {"text":"[战桥] 已加入蓝队。","color":"blue"}
