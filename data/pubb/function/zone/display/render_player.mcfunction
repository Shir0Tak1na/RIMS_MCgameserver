# @s = 存活参赛者（观察者不会进入此函数）
execute store result score #p_px zone_calc run data get entity @s Pos[0] 1000
execute store result score #p_pz zone_calc run data get entity @s Pos[2] 1000
function pubb:zone/display/render_area
execute if score #z_shrinking zone_state matches 0 if score #z_has_plan zone_state matches 1 run function pubb:zone/display/render_target
