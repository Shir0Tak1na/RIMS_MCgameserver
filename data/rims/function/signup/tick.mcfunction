# 报名倒计时逐 tick 维护（由各玩法 countdown_tick 钩子在 plan_phase=3 时调用）
execute unless score plan_phase rims_plan matches 3 run return 0
execute unless score plan_mode rims_plan matches 1 run return 0
function rims:signup/count
scoreboard players operation #sec rims_signup = plan_timer rims_plan
scoreboard players operation #sec rims_signup /= #20 rims_signup
execute if score #sec rims_signup = #last_sec rims_signup run return 0
scoreboard players operation #last_sec rims_signup = #sec rims_signup
execute if score #sec rims_signup matches 50 run function rims:signup/announce_time
execute if score #sec rims_signup matches 40 run function rims:signup/announce_time
execute if score #sec rims_signup matches 30 run function rims:signup/announce_time
execute if score #sec rims_signup matches 20 run function rims:signup/announce_time
execute if score #sec rims_signup matches 10 run function rims:signup/announce_time
execute if score #sec rims_signup matches 5 run function rims:signup/announce_time
execute if score #sec rims_signup matches 4 run function rims:signup/announce_time
execute if score #sec rims_signup matches 3 run function rims:signup/announce_time
execute if score #sec rims_signup matches 2 run function rims:signup/announce_time
execute if score #sec rims_signup matches 1 run function rims:signup/announce_time
