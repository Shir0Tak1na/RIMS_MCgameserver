# 兼容旧入口：报名倒计时归零时 rims:plan/enter 实际调用的是 fbo:plan/enter_signup；这里只做阶段检查后转调，避免重复实现人数校验。
execute unless score plan_game rims_plan matches 5 run return 0
execute unless score plan_phase rims_plan matches 4 run return 0
execute unless score plan_mode rims_plan matches 1 run return 0
execute unless score #state fbo_state matches 2 run scoreboard players set plan_reject rims_plan 1
execute unless score #state fbo_state matches 2 run return 0
function fbo:plan/enter_signup
