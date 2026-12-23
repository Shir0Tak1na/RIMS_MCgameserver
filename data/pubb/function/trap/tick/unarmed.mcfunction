scoreboard players add @s rx_trap_age 1
execute if score @s rx_trap_age matches 20.. run tag @s remove rims_trap_unarmed
execute if score @s rx_trap_age matches 20.. run tag @s add rims_trap_armed
