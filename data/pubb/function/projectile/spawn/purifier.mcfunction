scoreboard players add #next rx_pid 1
execute at @s run kill @e[type=minecraft:firework_rocket,distance=..4,sort=nearest,limit=1]
execute store result storage pubb:ext spawn_owner.owner int 1 run scoreboard players get #next rx_pid
function pubb:projectile/spawn/bind_owner with storage pubb:ext spawn_owner
execute at @s anchored eyes positioned ^ ^ ^0.1 run summon minecraft:item_display ~ ~ ~ {Tags:["rims_proj","rims_proj_new"],billboard:"center"}
data modify entity @e[type=minecraft:item_display,tag=rims_proj_new,distance=..2,sort=nearest,limit=1] Rotation set from entity @s Rotation
execute as @e[type=minecraft:item_display,tag=rims_proj_new,distance=..2,sort=nearest,limit=1] run scoreboard players operation @s rx_owner = #next rx_pid
execute as @e[type=minecraft:item_display,tag=rims_proj_new,distance=..2,sort=nearest,limit=1] run scoreboard players set @s rx_type 3
function pubb:projectile/spawn/visual_apply
function pubb:projectile/spawn/init_new
function pubb:item/rocket/consume
