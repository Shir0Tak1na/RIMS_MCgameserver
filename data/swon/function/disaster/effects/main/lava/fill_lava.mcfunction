# I/II：空气 → 岩浆（keep）。按当前边界计算范围；必须在 fill_magma 之后跑
# 否则刚填进空气的岩浆会被下一步当成非空气转成岩浆块
function swon:disaster/bounds
execute store result storage swon:runtime layer.x1 int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime layer.x2 int 1 run scoreboard players get #hazard_max swon_tmp
execute store result storage swon:runtime layer.z1 int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime layer.z2 int 1 run scoreboard players get #hazard_max swon_tmp
function swon:disaster/effects/main/lava/fill_lava_area with storage swon:runtime layer
