data modify storage pubb:ext last_safe.x set from entity @s Pos[0]
data modify storage pubb:ext last_safe.y set from entity @s Pos[1]
data modify storage pubb:ext last_safe.z set from entity @s Pos[2]
execute at @s if block ~ ~ ~ #pubb:projectile_passable if score @s rx_type matches 6 run tp @s ^ ^ ^0.1
execute at @s if block ~ ~ ~ #pubb:projectile_passable unless score @s rx_type matches 6 run tp @s ^ ^ ^0.05
execute at @s if entity @s[tag=rims_proj_flying] unless block ~ ~ ~ #pubb:projectile_passable run function pubb:projectile/impact/block_hit
execute if entity @s[tag=rims_proj_flying] unless score @s rx_type matches 6 run scoreboard players operation #rx_step_pid rx_roll = @s rx_pid
execute if entity @s[tag=rims_proj_flying] unless score @s rx_type matches 6 store result storage pubb:ext step.owner int 1 run scoreboard players get @s rx_owner
execute at @s if entity @s[tag=rims_proj_flying] unless score @s rx_type matches 6 run function pubb:projectile/collision/query with storage pubb:ext step
