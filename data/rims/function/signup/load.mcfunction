# ============================================================
# 通用报名/候场模块（rims:signup）
#   PUBB / 战桥 / 色盲派对 / 天弃之子 / FBO 五个小游戏共用的唯一报名/候场流程：
#   候场报名 → 开启报名倒计时 → 整秒播报 → 结束时校验人数 → 入场发车；天坑不在此列（随时直接进入）。
#   玩家身上只有 rims_signup_pending 与 rims_signup_game（1=PUBB 2=战桥 3=色盲派对 4=天弃之子 5=FBO），
#   各玩法在入场时只把本玩法 pending(game) 的候场玩家转成自己的参赛身份，不各自另设报名名单。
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
# 迁移清理：旧版天坑（game=6）可能留下通用 pending 标记；新流程不再产生，加载时摘掉。
execute as @a[tag=rims_signup_pending] unless score @s rims_signup_game matches 1..5 run function rims:signup/consume
