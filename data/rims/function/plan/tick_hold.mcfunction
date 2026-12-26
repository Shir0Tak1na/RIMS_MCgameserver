# 等场地（倒计时已归零）：提示与判定交给玩法钩子，这里只管推进
scoreboard players add plan_hold rims_plan 1
function rims:plan/hook/hold
# 等场地也有 2 分钟兜底（并行模式的倒计时先结束会进这里；SWON 的 hold_max=0 靠它，防永久卡在阶段 5）
# plan_hold_stop=1（建图失败，PUBB）不走这条：按原约定停在大厅等管理员处理
execute if score plan_age rims_plan matches 2400.. if score plan_ready rims_plan matches 0 if score plan_hold_stop rims_plan matches 0 run tellraw @a {"text":"[RIMS] 备场超过 2 分钟仍未就绪，已取消本次开场。","color":"red"}
execute if score plan_age rims_plan matches 2400.. if score plan_ready rims_plan matches 0 if score plan_hold_stop rims_plan matches 0 run scoreboard players set plan_reject rims_plan 1
# hold 钩子可以拒绝（没人报名）或置 plan_hold_stop（建图失败，永不强推）
execute if score plan_reject rims_plan matches 1 run function rims:plan/cancel
execute unless score plan_phase rims_plan matches 5 run return 0
execute if score plan_phase rims_plan matches 5 run function rims:lobby/tick
execute if score plan_ready rims_plan matches 1 run function rims:plan/enter
execute unless score plan_phase rims_plan matches 5 run return 0
# 超时强推：配了上限、且玩法没有喊停（建图失败）时才强推
execute if score plan_hold_max rims_plan matches 1.. if score plan_hold rims_plan >= plan_hold_max rims_plan if score plan_hold_stop rims_plan matches 0 run function rims:plan/force_enter
