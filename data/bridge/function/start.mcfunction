# 开始战桥：交给通用开场计划管理器（rims:plan）
#   普通模式：开启 lobby_time 秒报名，后台同时建桥，倒计时结束人数达标自动发车
#   start/test：置 #test=1，#test 清除前仍走直开（mode 2）并放行单人测试
scoreboard players set req_game rims_plan 2
execute if score #test br_tmp matches 1 run scoreboard players set req_mode rims_plan 2
execute unless score #test br_tmp matches 1 run scoreboard players set req_mode rims_plan 1
execute if score req_mode rims_plan matches 1 run scoreboard players set req_parallel rims_plan 1
execute if score req_mode rims_plan matches 2 run scoreboard players set req_parallel rims_plan 0
scoreboard players operation req_ticks rims_plan = lobby_time br_cfg
scoreboard players operation req_ticks rims_plan *= #20 br_tmp
scoreboard players set req_hold_max rims_plan 400
scoreboard players set req_force rims_plan 0
function rims:plan/open
