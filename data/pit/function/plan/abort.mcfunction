# 计划取消钩子：报名阶段说明未发车/候场保留；已建会话则正常收尾（人数不足时保持静默避免重复提示）
execute if score plan_mode rims_plan matches 1 if score #abort_silent rims_signup matches 0 run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"报名/备场已取消，未发车；候场名单保留。","color":"red"}]
function pit:session/stop
scoreboard players set #abort_silent rims_signup 0
