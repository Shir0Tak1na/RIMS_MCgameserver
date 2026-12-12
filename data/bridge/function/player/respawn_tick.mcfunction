scoreboard players remove @s br_respawn 1
execute if score @s br_respawn matches ..0 run function bridge:player/respawn_done
