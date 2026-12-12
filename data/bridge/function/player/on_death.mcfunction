scoreboard players set @s br_death 0
execute if entity @s[tag=br_respawning] run return 0
tag @s remove br_alive
tag @s add br_respawning
gamemode spectator @s
execute if entity @s[tag=br_red] run tp @s 1970.5 201 0.5 270 0
execute if entity @s[tag=br_blue] run tp @s 2030.5 201 0.5 90 0
scoreboard players operation @s br_respawn = respawn_delay br_cfg
title @s subtitle {"text":"稍后在出生点复活","color":"gray"}
title @s title {"text":"RESPAWNING","color":"red","bold":true}
