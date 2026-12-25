# 按 7 层切片从 #cb_y 扫到 #wool_max_y，兜底清除可能漏标的白色羊毛。
execute if score #cb_y fbo_tmp > #wool_max_y fbo_tmp run return 0
scoreboard players operation #cb_y1 fbo_tmp = #cb_y fbo_tmp
scoreboard players add #cb_y1 fbo_tmp 6
execute if score #cb_y1 fbo_tmp > #wool_max_y fbo_tmp run scoreboard players operation #cb_y1 fbo_tmp = #wool_max_y fbo_tmp
execute store result storage fbo:blocks slice.y0 int 1 run scoreboard players get #cb_y fbo_tmp
execute store result storage fbo:blocks slice.y1 int 1 run scoreboard players get #cb_y1 fbo_tmp
function fbo:blocks/clear_slice with storage fbo:blocks slice
scoreboard players add #cb_y fbo_tmp 7
execute if score #cb_y fbo_tmp <= #wool_max_y fbo_tmp run function fbo:blocks/clear_band_step
