# as the struck entity: bind its exact projectile PID, exclude caster collisions.
# 只允许存活、生存模式的参赛者触发弹道；旁观/创造观察者即使被 query 命中也不会引爆
execute if entity @s[type=minecraft:player] unless entity @s[tag=alive,gamemode=survival] run return 0
tag @s add rims_proj_target
scoreboard players operation #rx_hit_pid rx_roll = #rx_step_pid rx_roll
execute as @e[type=minecraft:item_display,tag=rims_proj_flying] if score @s rx_pid = #rx_hit_pid rx_roll run tag @s add rims_proj_direct
execute as @e[type=minecraft:item_display,tag=rims_proj_flying] if score @s rx_pid = #rx_hit_pid rx_roll run function pubb:projectile/impact/begin
tag @e[tag=rims_proj_target] remove rims_proj_target
