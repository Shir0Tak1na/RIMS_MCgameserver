execute if score #slot rims_game matches 36.. run return 0
execute store result storage pubb:tracker slot int 1 run scoreboard players get #slot rims_game
function pubb:tracker/apply_container_line with storage pubb:tracker
scoreboard players add #slot rims_game 1
function pubb:tracker/apply_container
