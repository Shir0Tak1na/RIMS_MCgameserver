# 只作用于当前世界边界内（半径随阶段收缩）；原版边界只约束玩家，地形 fill 要自己收口
function swon:disaster/bounds
execute store result storage swon:runtime layer.x1 int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime layer.x2 int 1 run scoreboard players get #hazard_max swon_tmp
execute store result storage swon:runtime layer.z1 int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime layer.z2 int 1 run scoreboard players get #hazard_max swon_tmp
function swon:disaster/effects/main/flood/fill_layer_area with storage swon:runtime layer
