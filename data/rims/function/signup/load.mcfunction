# ============================================================
# 通用报名/候场模块（rims:signup）
#   与 FBO 一致：候场 → 管理员开启报名倒计时 → 整秒播报 → 结束时校验人数 → 发车
#   玩家身上只有 rims_signup_pending 与 rims_signup_game（所属玩法编号），
#   各玩法只在入场时把本玩法的候场玩家转成自己的参赛身份。
# ============================================================
scoreboard objectives add rims_signup dummy "RIMS Signup"
scoreboard objectives add rims_signup_game dummy "RIMS Signup Game"
# 参数与临时值（每次调用方通过 <game>:signup/limits 写入 #game/#min/#max）
scoreboard players set #20 rims_signup 20
execute unless score #game rims_signup matches 0.. run scoreboard players set #game rims_signup 0
execute unless score #min rims_signup matches 0.. run scoreboard players set #min rims_signup 0
execute unless score #max rims_signup matches 0.. run scoreboard players set #max rims_signup 0
execute unless score #pending rims_signup matches 0.. run scoreboard players set #pending rims_signup 0
execute unless score #last_sec rims_signup matches 0.. run scoreboard players set #last_sec rims_signup 0
execute unless score #abort_silent rims_signup matches 0.. run scoreboard players set #abort_silent rims_signup 0
