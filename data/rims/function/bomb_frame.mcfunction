# 25x25 方块区域的外边界方框：用精确点绘制，不用 delta 扩散
# 边界：x = bomb_x-12 .. bomb_x+13，z = bomb_z-12 .. bomb_z+13
data modify storage rims:bomb y set value "180"
data modify storage rims:bomb dx set value "0.0"
data modify storage rims:bomb dy set value "0.0"
data modify storage rims:bomb dz set value "0.0"
data modify storage rims:bomb s set value "2.5"
data modify storage rims:bomb count set value "2"

scoreboard players set #fi safe_zone 0
function rims:bomb_frame_x
scoreboard players set #fi safe_zone 0
function rims:bomb_frame_z
