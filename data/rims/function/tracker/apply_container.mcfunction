execute if score #slot rims_game matches 36.. run return 0
execute store result storage rims:tracker slot int 1 run scoreboard players get #slot rims_game
function rims:tracker/apply_container_line with storage rims:tracker
scoreboard players add #slot rims_game 1
function rims:tracker/apply_container
