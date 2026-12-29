# x 轴逐点步进（B 预测圈 near）：每个点单独发射，水平 delta=0，竖直 delta=0.3；循环内只处理小于终点的位置
execute store result storage pubb:zone/fx args.x double 0.001 run scoreboard players get #d_pos zone_calc
function pubb:zone/display/emit_b_near with storage pubb:zone/fx args
scoreboard players add #d_pos zone_calc 125
execute if score #d_pos zone_calc < #d_end zone_calc run function pubb:zone/display/line_x_step_b_near
