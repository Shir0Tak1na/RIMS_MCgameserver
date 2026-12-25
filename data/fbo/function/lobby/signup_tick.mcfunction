# 由 fbo:plan/countdown_tick 在显示秒数变化时调用：更新秒数快照并播报。倒计时与入场由 rims:plan 负责。
execute unless score #state fbo_state matches 2 run return 0
scoreboard players operation #last_signup fbo_tmp = #signup fbo_tmp
execute if score #signup fbo_tmp matches 50 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 40 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 30 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 20 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 10 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 5 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 4 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 3 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 2 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 1 run function fbo:lobby/signup_announce
