data modify storage swon:runtime roll set value {max:11,cat:"main",expires:1}
execute store result storage swon:runtime roll.expires int 1 run scoreboard players get #phase swon_phase
function swon:disaster/plan/choose with storage swon:runtime roll
