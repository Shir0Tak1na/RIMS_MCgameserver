# 入场钩子（战桥）：mode 2（含 start/test）保持原直开流程；mode 1 先校验报名再分队入场
execute if score plan_mode rims_plan matches 2 run function bridge:game/go
execute if score plan_mode rims_plan matches 2 run return 0
execute unless score plan_mode rims_plan matches 1 run return 0
function bridge:plan/enter_signup
