# 四角在 25x25 方块区域的外边界：x = bomb_x-12 / bomb_x+13，z = bomb_z-12 / bomb_z+13
# 水平 delta 设为 0，四根柱子的 XZ 位置是精确的；实际落点中心 -11.5..+12.5 全在框内
data modify storage rims:bomb y set value "180"
data modify storage rims:bomb dx set value "0.0"
data modify storage rims:bomb dy set value "160"
data modify storage rims:bomb dz set value "0.0"
data modify storage rims:bomb s set value "2.5"
data modify storage rims:bomb count set value "60"

scoreboard players operation #bcx safe_zone = #bomb_x safe_zone
scoreboard players operation #bcz safe_zone = #bomb_z safe_zone
scoreboard players remove #bcx safe_zone 12
scoreboard players remove #bcz safe_zone 12
execute store result storage rims:bomb x int 1 run scoreboard players get #bcx safe_zone
execute store result storage rims:bomb z int 1 run scoreboard players get #bcz safe_zone
function rims:bomb_beam_emit with storage rims:bomb

scoreboard players operation #bcx safe_zone = #bomb_x safe_zone
scoreboard players operation #bcz safe_zone = #bomb_z safe_zone
scoreboard players add #bcx safe_zone 13
scoreboard players remove #bcz safe_zone 12
execute store result storage rims:bomb x int 1 run scoreboard players get #bcx safe_zone
execute store result storage rims:bomb z int 1 run scoreboard players get #bcz safe_zone
function rims:bomb_beam_emit with storage rims:bomb

scoreboard players operation #bcx safe_zone = #bomb_x safe_zone
scoreboard players operation #bcz safe_zone = #bomb_z safe_zone
scoreboard players remove #bcx safe_zone 12
scoreboard players add #bcz safe_zone 13
execute store result storage rims:bomb x int 1 run scoreboard players get #bcx safe_zone
execute store result storage rims:bomb z int 1 run scoreboard players get #bcz safe_zone
function rims:bomb_beam_emit with storage rims:bomb

scoreboard players operation #bcx safe_zone = #bomb_x safe_zone
scoreboard players operation #bcz safe_zone = #bomb_z safe_zone
scoreboard players add #bcx safe_zone 13
scoreboard players add #bcz safe_zone 13
execute store result storage rims:bomb x int 1 run scoreboard players get #bcx safe_zone
execute store result storage rims:bomb z int 1 run scoreboard players get #bcz safe_zone
function rims:bomb_beam_emit with storage rims:bomb
