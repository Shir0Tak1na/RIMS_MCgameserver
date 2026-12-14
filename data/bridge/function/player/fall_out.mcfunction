# 与 on_death 对齐：先清死亡标记，否则「落水」与「deathCount+1」同 tick 时复活后会再进一次复活流程
scoreboard players set @s br_death 0
execute if entity @s[tag=br_respawning] run return 0
tag @s remove br_alive
tag @s add br_respawning
gamemode spectator @s
execute if entity @s[tag=br_red] run execute in bridge:arena run tp @s 0.5 86 -27.5 0 0
execute if entity @s[tag=br_blue] run execute in bridge:arena run tp @s 0.5 86 28.5 180 0
scoreboard players operation @s br_respawn = respawn_delay br_cfg
title @s actionbar {"text":"VOID","color":"red","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"掉进了虚空","color":"gray"}]}
