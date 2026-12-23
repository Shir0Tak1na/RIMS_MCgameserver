execute if score #fc_index swon_tmp >= #fc_count swon_tmp run return 0
execute store result storage swon:runtime loop.index int 1 run scoreboard players get #fc_index swon_tmp
function swon:disaster/phase/forecast_entry with storage swon:runtime loop
scoreboard players add #fc_index swon_tmp 1
function swon:disaster/phase/forecast_loop
