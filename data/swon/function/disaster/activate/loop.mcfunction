execute if score #plan_index swon_tmp >= #plan_count swon_tmp run return 0
execute store result storage swon:runtime loop.index int 1 run scoreboard players get #plan_index swon_tmp
function swon:disaster/activate/entry with storage swon:runtime loop
scoreboard players add #plan_index swon_tmp 1
function swon:disaster/activate/loop
