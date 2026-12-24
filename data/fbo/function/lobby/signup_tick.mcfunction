# 由 schedule 每 20 tick 调一次：只处理报名状态；剩余秒数减 1，必要时播报，到 0 时检查并发车。
execute unless score #state fbo_state matches 2 run return 0
execute unless score #signup fbo_tmp matches 1.. run return 0
scoreboard players remove #signup fbo_tmp 1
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
execute if score #signup fbo_tmp matches 1.. run schedule function fbo:lobby/signup_tick 20t
execute if score #signup fbo_tmp matches ..0 run function fbo:lobby/signup_finish
