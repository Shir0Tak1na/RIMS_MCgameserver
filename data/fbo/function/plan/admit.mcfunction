# rims:plan admit 钩子（非宏）：按 plan_mode 分发报名(1)或 ministerstart 调试直开(2)。
execute if score plan_mode rims_plan matches 1 run function fbo:plan/admit_signup
execute if score plan_mode rims_plan matches 2 run function fbo:plan/admit_minister
