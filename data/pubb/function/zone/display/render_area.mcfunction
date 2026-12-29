# A：当前生效区域的四条边（实时值）
scoreboard players operation #r_xmin zone_calc = #z_xmin zone_state
scoreboard players operation #r_xmax zone_calc = #z_xmax zone_state
scoreboard players operation #r_zmin zone_calc = #z_zmin zone_state
scoreboard players operation #r_zmax zone_calc = #z_zmax zone_state
scoreboard players set #r_style zone_calc 0
function pubb:zone/display/render_rect
