# 由管理员 fbo:stop 在报名阶段调用：立刻取消倒计时，不发车；已报名候场名单保留。
execute unless score #state fbo_state matches 2 run return 0
schedule clear fbo:lobby/signup_tick
scoreboard players set #signup fbo_tmp 0
scoreboard players set #state fbo_state 0
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"管理员已取消本次报名，未发车；候场名单保留。","color":"red"}]
