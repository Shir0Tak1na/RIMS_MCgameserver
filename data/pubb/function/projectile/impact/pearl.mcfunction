data modify storage pubb:ext pearl.x set from storage pubb:ext last_safe.x
data modify storage pubb:ext pearl.y set from storage pubb:ext last_safe.y
data modify storage pubb:ext pearl.z set from storage pubb:ext last_safe.z
scoreboard players operation #rx_cur_pid rx_roll = @s rx_pid
execute store result storage pubb:ext pearl.owner int 1 run scoreboard players get @s rx_owner
function pubb:projectile/impact/pearl_owner with storage pubb:ext pearl
particle minecraft:totem_of_undying ~ ~ ~ 0.1 0.1 0.1 0.02 5 normal
