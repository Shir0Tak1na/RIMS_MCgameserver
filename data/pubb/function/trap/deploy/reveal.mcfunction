scoreboard players add #next rx_trap_id 1
execute store result storage pubb:ext deploy.id int 1 run scoreboard players get #next rx_trap_id
summon minecraft:marker ~ ~ ~ {Tags:["rims_trap","rims_trap_new","rims_trap_unarmed"]}
execute as @e[type=minecraft:marker,tag=rims_trap_new,distance=..2,sort=nearest,limit=1] run tag @s add rims_trap_bind
execute as @e[type=minecraft:marker,tag=rims_trap_bind] run scoreboard players operation @s rx_trap_id = #next rx_trap_id
execute as @e[type=minecraft:marker,tag=rims_trap_bind] run scoreboard players set @s rx_trap_age 0
execute as @e[type=minecraft:marker,tag=rims_trap_bind] run scoreboard players set @s rx_trap_type 4
execute as @e[type=minecraft:marker,tag=rims_trap_bind] run scoreboard players set @s rx_trap_radius 14
execute on origin run function pubb:trap/deploy/owner/reveal with storage pubb:ext deploy
tag @e[type=minecraft:marker,tag=rims_trap_bind] remove rims_trap_new
tag @e[type=minecraft:marker,tag=rims_trap_bind] remove rims_trap_bind
kill @s
