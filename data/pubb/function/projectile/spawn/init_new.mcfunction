execute as @e[type=minecraft:item_display,tag=rims_proj_new] run scoreboard players operation @s rx_pid = #next rx_pid
execute as @e[type=minecraft:item_display,tag=rims_proj_new] run scoreboard players set @s rx_age 0
execute as @e[type=minecraft:item_display,tag=rims_proj_new] run scoreboard players set @s rx_life 600
execute as @e[type=minecraft:item_display,tag=rims_proj_new] run tag @s add rims_proj_flying
execute as @e[type=minecraft:item_display,tag=rims_proj_new] run tag @s remove rims_proj_new
