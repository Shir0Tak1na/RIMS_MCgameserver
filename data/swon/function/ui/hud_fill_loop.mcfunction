execute if score #hud_i swon_tmp >= #hud_n swon_tmp run return 0
execute store result storage swon:ui one.i int 1 run scoreboard players get #hud_i swon_tmp
function swon:ui/hud_fill_entry with storage swon:ui one
scoreboard players add #hud_i swon_tmp 1
function swon:ui/hud_fill_loop
