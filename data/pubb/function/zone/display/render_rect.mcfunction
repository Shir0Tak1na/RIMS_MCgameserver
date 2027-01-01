execute if score #r_xmin zone_calc >= #r_xmax zone_calc if score #r_zmin zone_calc >= #r_zmax zone_calc run return 0
scoreboard players operation #r_edge zone_calc = #r_xmin zone_calc
function pubb:zone/display/clip_v
scoreboard players operation #r_edge zone_calc = #r_xmax zone_calc
function pubb:zone/display/clip_v
scoreboard players operation #r_edge zone_calc = #r_zmin zone_calc
function pubb:zone/display/clip_h
scoreboard players operation #r_edge zone_calc = #r_zmax zone_calc
function pubb:zone/display/clip_h
