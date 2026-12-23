# 受理钩子（天弃之子）：报名大厅（mode 1）与立即发车（mode 2）分开处理
execute if score plan_mode rims_plan matches 1 run function swon:plan/admit_lobby
execute if score plan_mode rims_plan matches 2 run function swon:plan/admit_start
