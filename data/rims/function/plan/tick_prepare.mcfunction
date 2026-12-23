# 备场：等玩法把 plan_ready 置 1（玩法在「场地就绪」处调 rims:plan/ready）
# 备场超时兜底：建图链被 reload / 模板缺失打断时不会有 ready，也不能永久占着全局槽位
execute if score plan_age rims_plan matches 2400.. run tellraw @a {"text":"[RIMS] 备场超过 2 分钟仍未就绪，已取消本次开场。","color":"red"}
execute if score plan_age rims_plan matches 2400.. run scoreboard players set plan_reject rims_plan 1
execute if score plan_age rims_plan matches 2400.. run function rims:plan/cancel
execute if score plan_age rims_plan matches 2400.. run return 0
execute if score plan_ready rims_plan matches 0 run return 0
function rims:plan/begin_countdown
