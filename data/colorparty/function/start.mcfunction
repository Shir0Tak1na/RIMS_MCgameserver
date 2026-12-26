# 开始色盲派对：交给通用开场计划管理器（rims:plan）
#   普通模式：开启 lobby_time 秒报名；备场先生成棋盘，就绪后才开始倒计时（parallel=0）
#   start/test：置 #test=1，#test 清除前走直开（mode 2），跳过报名并放行单人测试
scoreboard players set req_game rims_plan 3
execute if score #test cp_tmp matches 1 run scoreboard players set req_mode rims_plan 2
execute unless score #test cp_tmp matches 1 run scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 0
scoreboard players operation req_ticks rims_plan = lobby_time cp_cfg
scoreboard players operation req_ticks rims_plan *= #20 cp_tmp
scoreboard players set req_hold_max rims_plan 400
scoreboard players set req_force rims_plan 0
function rims:plan/open
