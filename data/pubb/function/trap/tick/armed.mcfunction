execute store result storage pubb:ext trigger.id int 1 run scoreboard players get @s rx_trap_id
execute store result storage pubb:ext trigger.radius int 1 run scoreboard players get @s rx_trap_radius
execute if score @s rx_trap_type matches 4 run function pubb:trap/tick/select_reveal with storage pubb:ext trigger
execute unless score @s rx_trap_type matches 4 run function pubb:trap/tick/select_any with storage pubb:ext trigger
execute if entity @a[tag=rims_trap_selected] run function pubb:trap/tick/trigger
