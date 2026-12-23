# I/II：所有非空气方块 → 岩浆块。按当前边界计算范围
# fill 的 replace 只接受白名单，所以用 swon:lava_nonair 这个块标签装下除空气外的全部方块
function swon:disaster/bounds
execute store result storage swon:runtime layer.x1 int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime layer.x2 int 1 run scoreboard players get #hazard_max swon_tmp
execute store result storage swon:runtime layer.z1 int 1 run scoreboard players get #hazard_min swon_tmp
execute store result storage swon:runtime layer.z2 int 1 run scoreboard players get #hazard_max swon_tmp
function swon:disaster/effects/main/lava/fill_magma_area with storage swon:runtime layer
