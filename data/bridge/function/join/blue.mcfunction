execute unless score state br_state matches 0 run tellraw @s {"text":"[战桥] 对局进行中不能换队，等本局结束。","color":"red"}
execute unless score state br_state matches 0 run return 0
tag @s remove br_red
tag @s add br_blue
tellraw @s {"text":"[战桥] 已加入蓝队。","color":"blue"}
