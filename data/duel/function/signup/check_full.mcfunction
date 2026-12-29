# 报名期间每 tick 检查正常单挑位是否已满 2 人：满了就把倒计时拨到 1，由 rims:plan/tick 尽快入场发车。
function duel:signup/limits
function rims:signup/count
execute if score plan_game rims_plan matches 7 if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 if score #pending rims_signup matches 2.. run scoreboard players set plan_timer rims_plan 1
