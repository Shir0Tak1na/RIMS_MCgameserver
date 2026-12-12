# 中心高光柱：方块中心 (bomb_x+0.5, bomb_z+0.5)，水平位置精确
data modify storage rims:bomb y set value "180"
data modify storage rims:bomb dx set value "0.0"
data modify storage rims:bomb dy set value "140"
data modify storage rims:bomb dz set value "0.0"
data modify storage rims:bomb s set value "3.0"
data modify storage rims:bomb count set value "80"
execute store result storage rims:bomb x int 1 run scoreboard players get #bomb_x safe_zone
execute store result storage rims:bomb z int 1 run scoreboard players get #bomb_z safe_zone
function rims:bomb_beam_emit_half with storage rims:bomb
