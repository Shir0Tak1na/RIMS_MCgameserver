# as the struck entity: bind its exact projectile PID, exclude caster collisions.
tag @s add rims_proj_target
scoreboard players operation #rx_hit_pid rx_roll = #rx_step_pid rx_roll
execute as @e[type=minecraft:item_display,tag=rims_proj_flying] if score @s rx_pid = #rx_hit_pid rx_roll run tag @s add rims_proj_direct
execute as @e[type=minecraft:item_display,tag=rims_proj_flying] if score @s rx_pid = #rx_hit_pid rx_roll run function pubb:projectile/impact/begin
tag @e[tag=rims_proj_target] remove rims_proj_target
