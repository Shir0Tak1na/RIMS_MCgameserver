# A/B 边界：A=青蓝 dust，B=紫红 dust；每10tick更新，仅通过显式 viewers=@s 发给存活参赛者。
# B 预测圈与中心柱只在非缩圈阶段渲染；缩圈开始（#z_shrinking=1）立即停止绘制，完成后再显示新预测。
# 中心柱独立每5tick更新一次，更亮更粗更密，作为最显眼的目标中心提示。
scoreboard players add #z_centre_t zone_state 1
execute if score #z_centre_t zone_state >= #c5 zone_calc run scoreboard players set #z_centre_t zone_state 0
execute if score #z_centre_t zone_state matches 0 if score #z_run zone_state matches 1 if score #z_shrinking zone_state matches 0 if score #z_has_plan zone_state matches 1 if score #z_plan_fb zone_state matches 0 run function pubb:zone/display/render_centre_all
scoreboard players add #z_disp_t zone_state 1
execute if score #z_disp_t zone_state < #c10 zone_calc run return 0
scoreboard players set #z_disp_t zone_state 0
execute if score #z_run zone_state matches 0 run return 0
execute in pubb:arena run execute as @a[tag=alive,distance=0..] at @s if dimension pubb:arena run function pubb:zone/display/render_player
