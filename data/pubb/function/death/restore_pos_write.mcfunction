execute store result storage pubb:deadpos x int 1 run scoreboard players get @s rims_px
execute store result storage pubb:deadpos y int 1 run scoreboard players get @s rims_py
execute store result storage pubb:deadpos z int 1 run scoreboard players get @s rims_pz
function pubb:death/teleport with storage pubb:deadpos
