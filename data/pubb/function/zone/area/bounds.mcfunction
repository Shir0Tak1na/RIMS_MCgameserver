# 由权威 current(center/边长 ×1000) 计算含边界的判定矩形（×1000）
scoreboard players operation #half zone_calc = #z_s zone_state
scoreboard players operation #half zone_calc /= #c2 zone_calc
scoreboard players operation #z_xmin zone_state = #z_cx zone_state
scoreboard players operation #z_xmin zone_state -= #half zone_calc
scoreboard players operation #z_xmax zone_state = #z_cx zone_state
scoreboard players operation #z_xmax zone_state += #half zone_calc
scoreboard players operation #z_zmin zone_state = #z_cz zone_state
scoreboard players operation #z_zmin zone_state -= #half zone_calc
scoreboard players operation #z_zmax zone_state = #z_cz zone_state
scoreboard players operation #z_zmax zone_state += #half zone_calc
