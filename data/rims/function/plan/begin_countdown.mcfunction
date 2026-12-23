# 备场完成 → 倒计时（没配倒计时就直接入场）
scoreboard players set plan_phase rims_plan 3
execute if score plan_ticks rims_plan matches 1.. run scoreboard players operation plan_timer rims_plan = plan_ticks rims_plan
execute if score plan_ticks rims_plan matches 1.. run function rims:plan/hook/countdown_start
execute if score plan_ticks rims_plan matches ..0 run function rims:plan/enter
