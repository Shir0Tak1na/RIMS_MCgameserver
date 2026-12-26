# 入场钩子：mode 2 直开沿用旧路径（只送入玩家调用者）；mode 1 按报名名单入场
execute if score plan_mode rims_plan matches 2 run function pit:plan/enter_direct
execute if score plan_mode rims_plan matches 2 run return 0
execute unless score plan_mode rims_plan matches 1 run return 0
function pit:plan/enter_signup
