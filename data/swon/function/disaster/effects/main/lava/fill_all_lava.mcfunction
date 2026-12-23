# III：整层覆盖为岩浆（空气与非空气都变岩浆），按当前边界计算范围
function swon:disaster/bounds
execute store result storage swon:runtime layer.x1 int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime layer.x2 int 1 run scoreboard players get #hazard_max swon_tmp
execute store result storage swon:runtime layer.z1 int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime layer.z2 int 1 run scoreboard players get #hazard_max swon_tmp
function swon:disaster/effects/main/lava/fill_all_lava_area with storage swon:runtime layer
