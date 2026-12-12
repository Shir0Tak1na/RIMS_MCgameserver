# 东西两条边：z 从 bomb_z-11 到 bomb_z+12（24 个内部点），x = bomb_x-12 / bomb_x+13
execute if score #fi safe_zone matches 24.. run return 0
scoreboard players operation #pz safe_zone = #bomb_z safe_zone
scoreboard players remove #pz safe_zone 11
scoreboard players operation #pz safe_zone += #fi safe_zone
scoreboard players operation #px safe_zone = #bomb_x safe_zone
scoreboard players remove #px safe_zone 12
execute store result storage rims:bomb x int 1 run scoreboard players get #px safe_zone
execute store result storage rims:bomb z int 1 run scoreboard players get #pz safe_zone
function rims:bomb_beam_emit with storage rims:bomb
scoreboard players operation #px safe_zone = #bomb_x safe_zone
scoreboard players add #px safe_zone 13
execute store result storage rims:bomb x int 1 run scoreboard players get #px safe_zone
function rims:bomb_beam_emit with storage rims:bomb
scoreboard players add #fi safe_zone 1
function rims:bomb_frame_z
