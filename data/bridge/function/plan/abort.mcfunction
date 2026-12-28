# 计划取消钩子：报名阶段说清楚未发车/名单保留；人数不足等已给出原因时保持静默
execute if score plan_mode rims_plan matches 1 if score #abort_silent rims_signup matches 0 run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"报名/备场已取消，未发车；候场名单保留。","color":"red"}]
execute if score plan_mode rims_plan matches 1 run scoreboard players set #abort_silent rims_signup 1
function bridge:stop_impl
scoreboard players set #abort_silent rims_signup 0
