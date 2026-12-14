gamerule keep_inventory true
execute as @a[tag=br_respawning] run function bridge:player/respawn_tick
execute as @a[tag=br_alive] store result score @s br_y run data get entity @s Pos[1]
execute as @a[tag=br_alive,scores={br_y=..63}] run function bridge:player/fall_out
execute as @a[tag=br_alive,scores={br_death=1..}] run function bridge:player/on_death
scoreboard players remove #reset br_tmp 1
execute if score #reset br_tmp matches ..0 run function bridge:round/reset
scoreboard players add #ui br_tmp 1
execute if score #ui br_tmp matches 10.. run function bridge:ui/update
execute if score #ui br_tmp matches 10.. run scoreboard players set #ui br_tmp 0
