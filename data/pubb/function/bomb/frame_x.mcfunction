# 南北两条边：x 从 bomb_x-12 到 bomb_x+13（26 个点），z = bomb_z-12 / bomb_z+13
execute if score #fi safe_zone matches 26.. run return 0
scoreboard players operation #px safe_zone = #bomb_x safe_zone
scoreboard players remove #px safe_zone 12
scoreboard players operation #px safe_zone += #fi safe_zone
scoreboard players operation #pz safe_zone = #bomb_z safe_zone
scoreboard players remove #pz safe_zone 12
execute store result storage pubb:bomb x int 1 run scoreboard players get #px safe_zone
execute store result storage pubb:bomb z int 1 run scoreboard players get #pz safe_zone
function pubb:bomb/beam_emit with storage pubb:bomb
scoreboard players operation #pz safe_zone = #bomb_z safe_zone
scoreboard players add #pz safe_zone 13
execute store result storage pubb:bomb z int 1 run scoreboard players get #pz safe_zone
function pubb:bomb/beam_emit with storage pubb:bomb
scoreboard players add #fi safe_zone 1
function pubb:bomb/frame_x
