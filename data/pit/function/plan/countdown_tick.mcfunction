# 报名倒计时每 tick 的通用聊天播报（剩余 50/40/30/20/10/5/4/3/2/1 秒）；mode 2 不走这里
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run function pit:signup/limits
execute if score plan_phase rims_plan matches 3 if score plan_mode rims_plan matches 1 run function rims:signup/tick
