# 当前默认水线为 y=107（PUBB 场地标准地面）；可在开局前改 #swon_waterline。
scoreboard players operation #flood_y swon_tmp = #swon_waterline swon_tmp
scoreboard players set #flood_clock swon_tmp 0
scoreboard players set #flood_wither swon_tmp 0
execute store result storage swon:runtime layer.y int 1 run scoreboard players get #flood_y swon_tmp
function swon:disaster/effects/main/flood/fill_layer with storage swon:runtime layer
