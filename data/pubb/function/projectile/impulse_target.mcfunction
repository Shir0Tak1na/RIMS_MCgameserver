# Called as each living target after the impact source coordinates and caps are stored in rx_vec fake players.
execute store result score #rx_dx rx_vec run data get entity @s Pos[0] 1000
execute store result score #rx_dz rx_vec run data get entity @s Pos[2] 1000
scoreboard players operation #rx_dx rx_vec -= #rx_src_x rx_vec
scoreboard players operation #rx_dz rx_vec -= #rx_src_z rx_vec
scoreboard players operation #rx_dx rx_vec *= #rx_mult rx_vec
scoreboard players operation #rx_dz rx_vec *= #rx_mult rx_vec
execute if score #rx_dx rx_vec matches 0 if score #rx_dz rx_vec matches 0 run scoreboard players set #rx_dx rx_vec 650
execute if score #rx_dx rx_vec > #rx_cap_x rx_vec run scoreboard players operation #rx_dx rx_vec = #rx_cap_x rx_vec
execute if score #rx_dx rx_vec < #rx_negcap rx_vec run scoreboard players operation #rx_dx rx_vec = #rx_negcap rx_vec
execute if score #rx_dz rx_vec > #rx_cap_x rx_vec run scoreboard players operation #rx_dz rx_vec = #rx_cap_x rx_vec
execute if score #rx_dz rx_vec < #rx_negcap rx_vec run scoreboard players operation #rx_dz rx_vec = #rx_negcap rx_vec
data modify storage pubb:ext motion set value [0.0d,0.0d,0.0d]
execute store result storage pubb:ext motion[0] double 0.001 run scoreboard players get #rx_dx rx_vec
execute store result storage pubb:ext motion[1] double 0.001 run scoreboard players get #rx_cap_y rx_vec
execute store result storage pubb:ext motion[2] double 0.001 run scoreboard players get #rx_dz rx_vec
execute unless entity @s[type=minecraft:player] run data modify entity @s Motion set from storage pubb:ext motion
execute if entity @s[type=minecraft:player] run function pubb:projectile/player_knock_start
