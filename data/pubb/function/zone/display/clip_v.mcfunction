# 竖直边 x=r_edge：A 当前圈保留与玩家曼哈顿距离<=16格的 z 段，B 预测圈保留<=8格（保证欧氏距离也不超上限）
scoreboard players operation #r_d zone_calc = #r_edge zone_calc
scoreboard players operation #r_d zone_calc -= #p_px zone_calc
execute if score #r_d zone_calc matches ..-1 run scoreboard players operation #r_d zone_calc *= #cneg1 zone_calc
# 裁剪半径：A=16格（#c16000），B=8格（#c8000）
scoreboard players operation #r_range zone_calc = #c16000 zone_calc
execute if score #r_style zone_calc matches 1 run scoreboard players operation #r_range zone_calc = #c8000 zone_calc
execute if score #r_d zone_calc > #r_range zone_calc run return 0
scoreboard players operation #r_reach zone_calc = #r_range zone_calc
scoreboard players operation #r_reach zone_calc -= #r_d zone_calc
scoreboard players operation #r_lo zone_calc = #p_pz zone_calc
scoreboard players operation #r_lo zone_calc -= #r_reach zone_calc
scoreboard players operation #r_hi zone_calc = #p_pz zone_calc
scoreboard players operation #r_hi zone_calc += #r_reach zone_calc
execute if score #r_lo zone_calc < #r_zmin zone_calc run scoreboard players operation #r_lo zone_calc = #r_zmin zone_calc
execute if score #r_hi zone_calc > #r_zmax zone_calc run scoreboard players operation #r_hi zone_calc = #r_zmax zone_calc
execute if score #r_lo zone_calc > #r_hi zone_calc run return 0
scoreboard players operation #d_x zone_calc = #r_edge zone_calc
scoreboard players operation #d_z zone_calc = #r_lo zone_calc
scoreboard players operation #seg_len zone_calc = #r_hi zone_calc
scoreboard players operation #seg_len zone_calc -= #r_lo zone_calc
scoreboard players operation #d_style zone_calc = #r_style zone_calc
function pubb:zone/display/line_z
