function swon:disaster/bounds
execute store result storage swon:runtime current.min int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime current.max int 1 run scoreboard players get #hazard_max swon_tmp
function swon:disaster/random_point/roll with storage swon:runtime current
