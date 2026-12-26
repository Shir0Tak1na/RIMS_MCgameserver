# rims:plan enter 钩子（非宏）：报名归零发车(1)或调试直开(2)。
execute if score plan_mode rims_plan matches 1 run function fbo:plan/enter_signup
execute if score plan_mode rims_plan matches 2 run function fbo:plan/enter_minister
