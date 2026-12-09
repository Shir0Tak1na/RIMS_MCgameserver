execute store result storage rims:deadpos x int 1 run scoreboard players get @s rims_px
execute store result storage rims:deadpos y int 1 run scoreboard players get @s rims_py
execute store result storage rims:deadpos z int 1 run scoreboard players get @s rims_pz
function rims:death/teleport with storage rims:deadpos
