scoreboard players set #flood_clock swon_tmp 0
scoreboard players add #flood_y swon_tmp 1
execute if score #flood_y swon_tmp matches ..319 store result storage swon:runtime layer.y int 1 run scoreboard players get #flood_y swon_tmp
execute if score #flood_y swon_tmp matches ..319 run function swon:disaster/effects/main/flood/fill_layer with storage swon:runtime layer
