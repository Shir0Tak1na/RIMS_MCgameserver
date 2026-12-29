# B：已提交/等待中的下一圈目标边框（plan 的整数方块中心 + 0.5）
scoreboard players operation #t_cx zone_calc = #z_plan_bx zone_state
scoreboard players operation #t_cx zone_calc *= #c2 zone_calc
scoreboard players add #t_cx zone_calc 1
scoreboard players operation #t_cx zone_calc *= #c500 zone_calc
scoreboard players operation #t_cz zone_calc = #z_plan_bz zone_state
scoreboard players operation #t_cz zone_calc *= #c2 zone_calc
scoreboard players add #t_cz zone_calc 1
scoreboard players operation #t_cz zone_calc *= #c500 zone_calc
scoreboard players operation #t_half zone_calc = #z_plan_s zone_state
scoreboard players operation #t_half zone_calc *= #c500 zone_calc
scoreboard players operation #r_xmin zone_calc = #t_cx zone_calc
scoreboard players operation #r_xmin zone_calc -= #t_half zone_calc
scoreboard players operation #r_xmax zone_calc = #t_cx zone_calc
scoreboard players operation #r_xmax zone_calc += #t_half zone_calc
scoreboard players operation #r_zmin zone_calc = #t_cz zone_calc
scoreboard players operation #r_zmin zone_calc -= #t_half zone_calc
scoreboard players operation #r_zmax zone_calc = #t_cz zone_calc
scoreboard players operation #r_zmax zone_calc += #t_half zone_calc
scoreboard players set #r_style zone_calc 1
function pubb:zone/display/render_rect
