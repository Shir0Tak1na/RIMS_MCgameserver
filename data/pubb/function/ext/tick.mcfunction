execute in pubb:arena as @e[type=minecraft:item_display,tag=rims_proj_flying] at @s run function pubb:projectile/tick/fly
execute in pubb:arena as @e[type=marker,tag=rims_trap_unarmed] at @s run function pubb:trap/tick/unarmed
execute in pubb:arena as @e[type=marker,tag=rims_trap_armed] at @s run function pubb:trap/tick/armed
execute in pubb:arena as @e[type=item,tag=!rims_ext_observed] at @s run function pubb:trap/tick/scan_item
execute in minecraft:overworld as @e[type=minecraft:item_display,tag=rims_proj_flying] at @s run function pubb:projectile/tick/fly
execute in minecraft:overworld as @e[type=marker,tag=rims_trap_unarmed] at @s run function pubb:trap/tick/unarmed
execute in minecraft:overworld as @e[type=marker,tag=rims_trap_armed] at @s run function pubb:trap/tick/armed
execute in minecraft:overworld as @e[type=item,tag=!rims_ext_observed] at @s run function pubb:trap/tick/scan_item
execute in minecraft:the_nether as @e[type=minecraft:item_display,tag=rims_proj_flying] at @s run function pubb:projectile/tick/fly
execute in minecraft:the_nether as @e[type=marker,tag=rims_trap_unarmed] at @s run function pubb:trap/tick/unarmed
execute in minecraft:the_nether as @e[type=marker,tag=rims_trap_armed] at @s run function pubb:trap/tick/armed
execute in minecraft:the_nether as @e[type=item,tag=!rims_ext_observed] at @s run function pubb:trap/tick/scan_item
execute in minecraft:the_end as @e[type=minecraft:item_display,tag=rims_proj_flying] at @s run function pubb:projectile/tick/fly
execute in minecraft:the_end as @e[type=marker,tag=rims_trap_unarmed] at @s run function pubb:trap/tick/unarmed
execute in minecraft:the_end as @e[type=marker,tag=rims_trap_armed] at @s run function pubb:trap/tick/armed
execute in minecraft:the_end as @e[type=item,tag=!rims_ext_observed] at @s run function pubb:trap/tick/scan_item
execute as @a run tag @s remove rims_invisible
execute as @a if data entity @s {active_effects:[{id:"minecraft:invisibility"}]} run tag @s add rims_invisible
execute as @a[tag=rims_knock_active] at @s run function pubb:projectile/player_knock_tick
