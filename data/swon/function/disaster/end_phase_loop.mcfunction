execute if score #event_index swon_tmp >= #event_count swon_tmp run return 0
execute store result storage swon:runtime loop.index int 1 run scoreboard players get #event_index swon_tmp
function swon:disaster/end_phase_entry with storage swon:runtime loop
scoreboard players add #event_index swon_tmp 1
function swon:disaster/end_phase_loop
