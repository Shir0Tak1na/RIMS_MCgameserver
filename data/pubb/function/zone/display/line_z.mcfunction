# 沿 z 边界逐点发射粒子带：仅绘制玩家周围8格内（曼哈顿裁剪），每0.125格一个采样点（8粒/格）
# 水平 delta=0 避免高斯散布越界；竖向 delta=0.3（上下约0.6格）
# 入口：#d_x/#d_z 为线段起点（×1000），#seg_len 为长度（×1000），#d_style 0=A/1=B
data modify storage pubb:zone/fx args set value {}
execute store result storage pubb:zone/fx args.x double 0.001 run scoreboard players get #d_x zone_calc
scoreboard players operation #d_pos zone_calc = #d_z zone_calc
scoreboard players operation #d_end zone_calc = #d_z zone_calc
scoreboard players operation #d_end zone_calc += #seg_len zone_calc
# 视野已裁剪到8格内，全部为 near；样式在整条线段上固定，只分派一次
execute if score #d_style zone_calc matches 0 run function pubb:zone/display/line_z_step_a_near
execute if score #d_style zone_calc matches 1 run function pubb:zone/display/line_z_step_b_near
# 精确补发终点（步长不整除长度时也不遗漏）
scoreboard players operation #d_pos zone_calc = #d_end zone_calc
execute if score #d_style zone_calc matches 0 run function pubb:zone/display/line_z_step_a_near
execute if score #d_style zone_calc matches 1 run function pubb:zone/display/line_z_step_b_near
